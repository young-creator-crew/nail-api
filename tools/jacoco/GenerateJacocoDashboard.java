import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Gera um dashboard HTML interativo e autocontido a partir do relatório XML do JaCoCo.
 * Executado diretamente via Java 21 (single-file source program) sem dependências externas.
 */
public class GenerateJacocoDashboard {

    private static final String DATA_PLACEHOLDER = "/*__JACOCO_DATA__*/";
    private static final DateTimeFormatter GENERATED_AT_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    enum CounterType {
        INSTRUCTION, BRANCH, LINE, COMPLEXITY, METHOD, CLASS
    }

    record Counter(int missed, int covered) {
        int total() {
            return missed + covered;
        }
    }

    record MethodMetric(
            String name,
            String signature,
            int line,
            Map<CounterType, Counter> counters) {
    }

    record ClassMetric(
            String packageName,
            String name,
            String displayName,
            String sourceFile,
            String classReportUrl,
            String sourceReportUrl,
            Map<CounterType, Counter> counters,
            List<MethodMetric> methods) {
    }

    record PackageMetric(
            String name,
            String shortName,
            String reportUrl,
            Map<CounterType, Counter> counters,
            List<ClassMetric> classes) {
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 3) {
            System.err.println("Uso: java GenerateJacocoDashboard.java <jacoco.xml> <template.html> <output.html> [minLineCoveragePercent] [projectName]");
            System.exit(1);
        }

        Path xmlPath = Path.of(args[0]);
        Path templatePath = Path.of(args[1]);
        Path outputPath = Path.of(args[2]);
        double minLineCoverage = args.length >= 4 ? Double.parseDouble(args[3]) : 80.0;
        String fallbackProjectName = args.length >= 5 && !args[4].isBlank() ? args[4].strip() : "Projeto";

        if (!Files.exists(xmlPath)) {
            System.out.println("[JaCoCo Dashboard] Arquivo XML não encontrado em " + xmlPath + ". Geração ignorada.");
            return;
        }

        Document document = parseXml(xmlPath);
        Element reportElement = document.getDocumentElement();
        String reportName = reportElement.getAttribute("name");
        if (reportName == null || reportName.isBlank()) {
            reportName = fallbackProjectName;
        }

        Map<CounterType, Counter> summaryCounters = readDirectCounters(reportElement);
        List<PackageMetric> packages = readPackages(reportElement);
        int sessionCount = countDirectChildren(reportElement, "sessioninfo");

        String jsonPayload = buildJson(
                reportName,
                minLineCoverage,
                GENERATED_AT_FORMAT.format(Instant.now()),
                sessionCount,
                summaryCounters,
                packages);

        String template = Files.readString(templatePath, StandardCharsets.UTF_8);
        if (!template.contains(DATA_PLACEHOLDER)) {
            throw new IllegalStateException("Placeholder " + DATA_PLACEHOLDER + " não encontrado em " + templatePath);
        }

        String rendered = template.replace(DATA_PLACEHOLDER, jsonPayload);
        if (outputPath.getParent() != null) {
            Files.createDirectories(outputPath.getParent());
        }
        Files.writeString(outputPath, rendered, StandardCharsets.UTF_8);
        System.out.println("[JaCoCo Dashboard] Dashboard gerada com sucesso em: " + outputPath.toAbsolutePath());
    }

    private static Document parseXml(Path xmlPath) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setValidating(false);
        factory.setNamespaceAware(false);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", false);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);

        DocumentBuilder builder = factory.newDocumentBuilder();
        builder.setEntityResolver((publicId, systemId) -> new InputSource(new StringReader("")));
        return builder.parse(xmlPath.toFile());
    }

    private static List<PackageMetric> readPackages(Element reportElement) {
        List<PackageMetric> packages = new ArrayList<>();
        NodeList children = reportElement.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (!(node instanceof Element pkgEl) || !"package".equals(pkgEl.getTagName())) {
                continue;
            }
            Map<CounterType, Counter> pkgCounters = readDirectCounters(pkgEl);
            if (pkgCounters.isEmpty()) {
                continue;
            }
            String rawPkg = pkgEl.getAttribute("name");
            String pkgName = rawPkg.isEmpty() ? "(default)" : rawPkg.replace('/', '.');
            String pkgDir = rawPkg.isEmpty() ? "default" : pkgName;

            List<ClassMetric> classes = readClasses(pkgEl, pkgName, pkgDir);
            if (classes.isEmpty()) {
                continue;
            }
            classes.sort(Comparator.comparing(ClassMetric::displayName));
            packages.add(new PackageMetric(
                    pkgName,
                    shortenPackage(pkgName),
                    pkgDir + "/index.html",
                    pkgCounters,
                    classes));
        }
        packages.sort(Comparator.comparing(PackageMetric::name));
        return packages;
    }

    private static List<ClassMetric> readClasses(Element pkgEl, String pkgName, String pkgDir) {
        List<ClassMetric> classes = new ArrayList<>();
        NodeList children = pkgEl.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (!(node instanceof Element clsEl) || !"class".equals(clsEl.getTagName())) {
                continue;
            }
            Map<CounterType, Counter> clsCounters = readDirectCounters(clsEl);
            if (clsCounters.isEmpty()) {
                continue;
            }
            String rawName = clsEl.getAttribute("name");
            int slash = rawName.lastIndexOf('/');
            String simpleName = slash >= 0 ? rawName.substring(slash + 1) : rawName;
            String displayName = simpleName.replace('$', '.');
            String sourceFile = clsEl.getAttribute("sourcefilename");
            String classReportUrl = pkgDir + "/" + simpleName + ".html";
            String sourceReportUrl = (sourceFile == null || sourceFile.isBlank())
                    ? classReportUrl
                    : pkgDir + "/" + sourceFile + ".html";

            List<MethodMetric> methods = readMethods(clsEl, displayName);
            classes.add(new ClassMetric(
                    pkgName,
                    simpleName,
                    displayName,
                    sourceFile == null ? "" : sourceFile,
                    classReportUrl,
                    sourceReportUrl,
                    clsCounters,
                    methods));
        }
        return classes;
    }

    private static List<MethodMetric> readMethods(Element clsEl, String classDisplayName) {
        List<MethodMetric> methods = new ArrayList<>();
        NodeList children = clsEl.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (!(node instanceof Element mEl) || !"method".equals(mEl.getTagName())) {
                continue;
            }
            Map<CounterType, Counter> counters = readDirectCounters(mEl);
            if (counters.isEmpty()) {
                continue;
            }
            String rawName = mEl.getAttribute("name");
            String desc = mEl.getAttribute("desc");
            int line = parseInt(mEl.getAttribute("line"), 0);
            String readableName = formatMethodName(rawName, classDisplayName);
            String signature = readableName + formatParams(desc);
            methods.add(new MethodMetric(readableName, signature, line, counters));
        }
        methods.sort(Comparator.comparingInt(MethodMetric::line).thenComparing(MethodMetric::name));
        return methods;
    }

    private static Map<CounterType, Counter> readDirectCounters(Element parent) {
        Map<CounterType, Counter> map = new EnumMap<>(CounterType.class);
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (!(node instanceof Element el) || !"counter".equals(el.getTagName())) {
                continue;
            }
            try {
                CounterType type = CounterType.valueOf(el.getAttribute("type"));
                int missed = parseInt(el.getAttribute("missed"), 0);
                int covered = parseInt(el.getAttribute("covered"), 0);
                map.put(type, new Counter(missed, covered));
            } catch (IllegalArgumentException ignored) {
                // Ignora tipos de contador desconhecidos em versões futuras do JaCoCo.
            }
        }
        return map;
    }

    private static int countDirectChildren(Element parent, String tagName) {
        int count = 0;
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node instanceof Element el && tagName.equals(el.getTagName())) {
                count++;
            }
        }
        return count;
    }

    private static String shortenPackage(String pkgName) {
        String[] parts = pkgName.split("\\.");
        if (parts.length <= 2) {
            return pkgName;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                sb.append('.');
            }
            if (i < parts.length - 2 && !parts[i].isEmpty()) {
                sb.append(parts[i].charAt(0));
            } else {
                sb.append(parts[i]);
            }
        }
        return sb.toString();
    }

    private static String formatMethodName(String rawName, String classDisplayName) {
        if ("<init>".equals(rawName)) {
            int lastDot = classDisplayName.lastIndexOf('.');
            return lastDot >= 0 ? classDisplayName.substring(lastDot + 1) : classDisplayName;
        }
        if ("<clinit>".equals(rawName)) {
            return "static {...}";
        }
        return rawName;
    }

    private static String formatParams(String desc) {
        if (desc == null || !desc.startsWith("(")) {
            return "()";
        }
        int end = desc.indexOf(')');
        if (end < 0) {
            return "()";
        }
        String params = desc.substring(1, end);
        List<String> types = new ArrayList<>();
        int i = 0;
        while (i < params.length()) {
            int arrayDepth = 0;
            while (i < params.length() && params.charAt(i) == '[') {
                arrayDepth++;
                i++;
            }
            if (i >= params.length()) {
                break;
            }
            char c = params.charAt(i++);
            String typeName;
            if (c == 'L') {
                int semi = params.indexOf(';', i);
                if (semi < 0) {
                    break;
                }
                String full = params.substring(i, semi);
                int slash = full.lastIndexOf('/');
                typeName = (slash >= 0 ? full.substring(slash + 1) : full).replace('$', '.');
                i = semi + 1;
            } else {
                typeName = switch (c) {
                    case 'B' -> "byte";
                    case 'C' -> "char";
                    case 'D' -> "double";
                    case 'F' -> "float";
                    case 'I' -> "int";
                    case 'J' -> "long";
                    case 'S' -> "short";
                    case 'Z' -> "boolean";
                    case 'V' -> "void";
                    default -> String.valueOf(c);
                };
            }
            if (arrayDepth > 0) {
                typeName += "[]".repeat(arrayDepth);
            }
            types.add(typeName);
        }
        return "(" + String.join(", ", types) + ")";
    }

    private static int parseInt(String value, int fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.strip());
        } catch (NumberFormatException error) {
            return fallback;
        }
    }

    private static String buildJson(
            String reportName,
            double minLineCoverage,
            String generatedAt,
            int sessionCount,
            Map<CounterType, Counter> summaryCounters,
            List<PackageMetric> packages) {

        StringBuilder sb = new StringBuilder(32768);
        sb.append('{');
        sb.append("\"projectName\":").append(jsonString(reportName)).append(',');
        sb.append("\"generatedAt\":").append(jsonString(generatedAt)).append(',');
        sb.append("\"minLineCoverage\":").append(String.format(Locale.US, "%.2f", minLineCoverage)).append(',');
        sb.append("\"sessionCount\":").append(sessionCount).append(',');
        sb.append("\"summary\":");
        appendCountersJson(sb, summaryCounters);
        sb.append(",\"packages\":[");

        for (int p = 0; p < packages.size(); p++) {
            if (p > 0) sb.append(',');
            PackageMetric pkg = packages.get(p);
            sb.append('{');
            sb.append("\"name\":").append(jsonString(pkg.name())).append(',');
            sb.append("\"shortName\":").append(jsonString(pkg.shortName())).append(',');
            sb.append("\"reportUrl\":").append(jsonString(pkg.reportUrl())).append(',');
            sb.append("\"counters\":");
            appendCountersJson(sb, pkg.counters());
            sb.append(",\"classes\":[");

            List<ClassMetric> classes = pkg.classes();
            for (int c = 0; c < classes.size(); c++) {
                if (c > 0) sb.append(',');
                ClassMetric cls = classes.get(c);
                sb.append('{');
                sb.append("\"packageName\":").append(jsonString(cls.packageName())).append(',');
                sb.append("\"name\":").append(jsonString(cls.name())).append(',');
                sb.append("\"displayName\":").append(jsonString(cls.displayName())).append(',');
                sb.append("\"sourceFile\":").append(jsonString(cls.sourceFile())).append(',');
                sb.append("\"classReportUrl\":").append(jsonString(cls.classReportUrl())).append(',');
                sb.append("\"sourceReportUrl\":").append(jsonString(cls.sourceReportUrl())).append(',');
                sb.append("\"counters\":");
                appendCountersJson(sb, cls.counters());
                sb.append(",\"methods\":[");

                List<MethodMetric> methods = cls.methods();
                for (int m = 0; m < methods.size(); m++) {
                    if (m > 0) sb.append(',');
                    MethodMetric method = methods.get(m);
                    sb.append('{');
                    sb.append("\"name\":").append(jsonString(method.name())).append(',');
                    sb.append("\"signature\":").append(jsonString(method.signature())).append(',');
                    sb.append("\"line\":").append(method.line()).append(',');
                    sb.append("\"counters\":");
                    appendCountersJson(sb, method.counters());
                    sb.append('}');
                }
                sb.append("]}");
            }
            sb.append("]}");
        }
        sb.append("]}");
        return sb.toString();
    }

    private static void appendCountersJson(StringBuilder sb, Map<CounterType, Counter> counters) {
        sb.append('{');
        CounterType[] types = CounterType.values();
        for (int i = 0; i < types.length; i++) {
            if (i > 0) sb.append(',');
            CounterType type = types[i];
            Counter c = counters.getOrDefault(type, new Counter(0, 0));
            sb.append('"').append(type.name().toLowerCase(Locale.ROOT)).append("\":{\"missed\":")
                    .append(c.missed()).append(",\"covered\":").append(c.covered())
                    .append(",\"total\":").append(c.total()).append('}');
        }
        sb.append('}');
    }

    private static String jsonString(String value) {
        if (value == null) {
            return "\"\"";
        }
        StringBuilder sb = new StringBuilder(value.length() + 2);
        sb.append('"');
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '<' -> sb.append("\\u003c");
                case '>' -> sb.append("\\u003e");
                case '&' -> sb.append("\\u0026");
                default -> {
                    if (ch < 0x20) {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }
}
