package school.sptech.nail_api;

import com.oracle.cloud.spring.storage.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.*;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.*;
import org.springframework.http.*;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.*;

import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Verifica os contratos HTTP, autenticação simples no banco, OCI Object Storage e transações. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(NailApiApplicationIT.TestInfrastructure.class)
class NailApiApplicationIT {
    private static final Instant BEFORE_BOOKING = Instant.parse("2030-05-06T10:00:00Z");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired AtomicReference<Instant> currentTime;
    @Autowired Storage ociStorage;

    @BeforeEach
    void resetTestState() {
        currentTime.set(BEFORE_BOOKING);
    }

    /** Confirma cadastro com senha/telefone obrigatórios, login simples no banco e desativação cancelando reservas. */
    @Test
    void registersLogsInUpdatesProfileAndDeactivatesCancellingFutureAppointments() throws Exception {
        String email = uniqueEmail();
        String phone = uniquePhone();
        String body = json.writeValueAsString(Map.of("name", "Maria", "email", email.toUpperCase(Locale.ROOT),
                "password", "Senha123!", "phone", phone, "userType", "ADMIN"));

        var result = mvc.perform(json(post("/auth/register"), body)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.userType").value("CLIENTE"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.phone").value(phone))
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE)).andReturn();
        long clientId = read(result).get("id").asLong();

        mvc.perform(get("/api/v1/users/me")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/users/me").header("X-User-Id", clientId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.phone").value(phone));
        mvc.perform(get("/catalog/admin").header("X-User-Id", clientId)).andExpect(status().isForbidden());
        mvc.perform(json(post("/auth/register"), body)).andExpect(status().isConflict());

        String duplicatePhone = json.writeValueAsString(Map.of("name", "Outra", "email", uniqueEmail(),
                "password", "Senha123!", "phone", phone.replace("+55119", "55 (11) 9")));
        mvc.perform(json(post("/auth/register"), duplicatePhone)).andExpect(status().isConflict());

        String missingPhone = json.writeValueAsString(Map.of("name", "Sem Fone", "email", uniqueEmail(),
                "password", "Senha123!"));
        mvc.perform(json(post("/auth/register"), missingPhone)).andExpect(status().isBadRequest());

        mvc.perform(json(post("/auth/login"), json.writeValueAsString(Map.of("email", email, "password", "Senha123!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(clientId))
                .andExpect(jsonPath("$.name").value("Maria"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.phone").value(phone))
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
        mvc.perform(json(post("/auth/login"), json.writeValueAsString(Map.of("email", email, "password", "wrongpass"))))
                .andExpect(status().isUnauthorized());

        long adminId = loginAdmin();
        long serviceId = createService(adminId);
        createAppointment(clientId, serviceId, "2030-05-09", "08:00");
        mvc.perform(get("/appointments/availability").param("date", "2030-05-09").param("serviceId", String.valueOf(serviceId)))
                .andExpect(status().isOk()).andExpect(content().json("[\"11:00\",\"14:00\",\"17:00\"]"));

        String newEmail = uniqueEmail();
        var update = Map.of("name", "Maria Silva", "email", newEmail);
        mvc.perform(json(patch("/api/v1/users/me"), json.writeValueAsString(update)).header("X-User-Id", clientId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Maria Silva"))
                .andExpect(jsonPath("$.email").value(newEmail));

        mvc.perform(delete("/api/v1/users/me").header("X-User-Id", clientId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/users/me").header("X-User-Id", clientId)).andExpect(status().isNotFound());
        mvc.perform(json(post("/auth/login"), json.writeValueAsString(Map.of("email", newEmail, "password", "Senha123!"))))
                .andExpect(status().isUnauthorized());

        // O horário reservado pela conta desativada volta a ficar disponível na agenda.
        mvc.perform(get("/appointments/availability").param("date", "2030-05-09").param("serviceId", String.valueOf(serviceId)))
                .andExpect(status().isOk()).andExpect(content().json("[\"08:00\",\"11:00\",\"14:00\",\"17:00\"]"));
    }

    /** Verifica rotas equivalentes do catálogo, upload no OCI Object Storage e retorno da URL pública. */
    @Test
    void managesCatalogOciPhotoUrlAndDeactivation() throws Exception {
        long adminId = loginAdmin();
        byte[] png = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+j3ioAAAAASUVORK5CYII=");
        var photo = new MockMultipartFile("foto", "photo.png", "image/png", png);
        var record = mvc.perform(multipart("/catalog").file(servicePart(null)).file(photo).header("X-User-Id", adminId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.options[0].optionType").value("APLICACAO"))
                .andExpect(jsonPath("$.photoUrl").value(org.hamcrest.Matchers.startsWith(
                        "https://objectstorage.sa-saopaulo-1.oraclecloud.com/n/testns/b/nail-test-bucket/o/services/")))
                .andReturn();
        long id = read(record).get("idNailService").asLong();
        long option = read(record).get("options").get(0).get("idNailServiceOption").asLong();
        String expectedUrl = read(record).get("photoUrl").asString();

        mvc.perform(get("/services/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.photoUrl").value(expectedUrl));
        mvc.perform(get("/catalog/{id}/photo", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.photoUrl").value(expectedUrl));
        mvc.perform(multipart(HttpMethod.PUT, "/catalog/{id}", id).file(servicePart(option)).header("X-User-Id", adminId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.options[0].idNailServiceOption").value(option))
                .andExpect(jsonPath("$.options[0].price").value(180.25))
                .andExpect(jsonPath("$.photoUrl").value(expectedUrl));

        mvc.perform(patch("/catalog/{id}/deactivate", id).header("X-User-Id", adminId)).andExpect(status().isNoContent());
        mvc.perform(get("/catalog/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(get("/catalog/{id}/photo", id)).andExpect(status().isNotFound());
        mvc.perform(get("/catalog/{id}", id).header("X-User-Id", adminId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.photoUrl").value(expectedUrl));
        mvc.perform(get("/catalog/{id}/photo", id).header("X-User-Id", adminId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.photoUrl").value(expectedUrl));
    }

    @Test
    void createsExactlyOneRevenueAndReturnsFrontendCompatibleDashboard() throws Exception {
        long adminId = loginAdmin();
        long clientId = registerClient();
        long anotherClientId = registerClient();
        long service = createService(adminId);

        long completed = createAppointment(clientId, service, "2030-05-07", "08:00");
        long cancelled = createAppointment(clientId, service, "2030-05-07", "11:00");
        long absent = createAppointment(clientId, service, "2030-05-07", "14:00");

        mvc.perform(patch("/appointments/{id}/cancel", completed).header("X-User-Id", anotherClientId))
                .andExpect(status().isNotFound());
        mvc.perform(patch("/appointments/{id}/cancel", cancelled).header("X-User-Id", clientId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("Cancelado"));

        // Remarcação rejeita horários fora da grade ou ocupados e aceita horários livres.
        mvc.perform(json(patch("/appointments/{id}/reschedule", absent), """
                {"date":"2030-05-07","time":"15:30"}
                """).header("X-User-Id", clientId)).andExpect(status().isBadRequest());
        mvc.perform(json(patch("/appointments/{id}/reschedule", absent), """
                {"date":"2030-05-07","time":"08:00"}
                """).header("X-User-Id", clientId)).andExpect(status().isConflict());
        mvc.perform(json(patch("/appointments/{id}/reschedule", absent), """
                {"date":"2030-05-07","time":"17:00"}
                """).header("X-User-Id", clientId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.time").value("17:00"));

        mvc.perform(json(patch("/appointments/{id}/status", completed), """
                {"status":"COMPLETED","finalValue":91.37}
                """).header("X-User-Id", adminId)).andExpect(status().isConflict());

        currentTime.set(Instant.parse("2030-05-08T01:00:00Z"));
        var completedRequest = """
                {"status":"COMPLETED","finalValue":91.37}
                """;
        mvc.perform(json(patch("/appointments/{id}/status", completed), "{\"status\":\"COMPLETED\"}").header("X-User-Id", adminId))
                .andExpect(status().isBadRequest());
        mvc.perform(json(patch("/appointments/{id}/status", completed), completedRequest).header("X-User-Id", clientId))
                .andExpect(status().isForbidden());
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(json(patch("/appointments/{id}/status", completed), completedRequest).header("X-User-Id", adminId))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.statusCode").value("COMPLETED"));
        }
        mvc.perform(json(patch("/appointments/{id}/status", completed), "{\"status\":\"COMPLETED\",\"finalValue\":5.00}").header("X-User-Id", adminId))
                .andExpect(status().isConflict());
        mvc.perform(json(patch("/appointments/{id}/status", absent), "{\"status\":\"NO_SHOW\"}").header("X-User-Id", adminId))
                .andExpect(status().isOk());

        mvc.perform(get("/appointments").param("view", "history").param("userId", Long.toString(clientId)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3));
        mvc.perform(get("/appointments").param("view", "history").header("X-User-Id", anotherClientId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/finance/revenues").header("X-User-Id", clientId))
                .andExpect(status().isForbidden());
        mvc.perform(get("/finance/revenues").param("month", "5").param("year", "2030").header("X-User-Id", adminId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].appointmentId").value(completed)).andExpect(jsonPath("$[0].finalValue").value(91.37));
        mvc.perform(get("/finance/summary").header("X-User-Id", adminId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalRevenue").value(91.37))
                .andExpect(jsonPath("$.completedAppointments").value(1));
        mvc.perform(get("/finance/summary").param("month", "6").header("X-User-Id", adminId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.completedAppointments").value(0));

        mvc.perform(get("/dashboard/summary").param("startDate", "2030-05-06").param("endDate", "2030-05-07").header("X-User-Id", adminId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adminName").value("Test Admin"))
                .andExpect(jsonPath("$.startDate").value("2030-05-06"))
                .andExpect(jsonPath("$.endDate").value("2030-05-07"))
                .andExpect(jsonPath("$.kpis.completedRevenue").value(91.37))
                .andExpect(jsonPath("$.kpis.completedAppointments").value(1))
                .andExpect(jsonPath("$.kpis.cancellationRate").isNumber())
                .andExpect(jsonPath("$.kpis.averageTicket").value(91.37))
                .andExpect(jsonPath("$.appointmentsByDay.length()").value(2))
                .andExpect(jsonPath("$.appointmentsByDay[0].cancelled").isNumber())
                .andExpect(jsonPath("$.appointmentsByDay[1].completed").value(1));
    }

    @Test
    void concurrentlyRejectsAnOverlappingAppointment() throws Exception {
        long adminId = loginAdmin();
        long service = createService(adminId);
        long first = registerClient();
        long second = registerClient();
        mvc.perform(get("/appointments/availability").param("date", "2030-05-08").param("serviceId", String.valueOf(service)))
                .andExpect(status().isOk()).andExpect(content().json("[\"08:00\",\"11:00\",\"14:00\",\"17:00\"]"));
        try (var executor = Executors.newFixedThreadPool(2)) {
            CountDownLatch go = new CountDownLatch(1);
            var requests = List.of(first, second).stream().map(userId -> executor.submit(() -> {
                go.await();
                return mvc.perform(booking(userId, service, "2030-05-08", "08:00")).andReturn().getResponse().getStatus();
            })).toList();
            go.countDown();
            assertThat(List.of(requests.get(0).get(10, TimeUnit.SECONDS), requests.get(1).get(10, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201, 409);
        }
    }

    @Test
    void exposesOpenApiWithoutJwtAndAllowsTheConfiguredOrigin() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/auth/login']").exists())
                .andExpect(jsonPath("$.paths['/auth/register']").exists())
                .andExpect(jsonPath("$.paths['/finance/revenues']").exists())
                .andExpect(jsonPath("$.components.securitySchemes").doesNotExist())
                .andExpect(jsonPath("$.paths['/appointments/{id}/status']").exists())
                .andExpect(jsonPath("$.paths['/catalog'].post.requestBody.content['multipart/form-data'].schema.properties.service").exists())
                .andExpect(jsonPath("$.paths['/catalog'].post.requestBody.content['multipart/form-data'].encoding.service.contentType")
                        .value("application/json"));
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(options("/api/v1/users/me").header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PATCH")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "X-User-Id"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
        mvc.perform(post("/auth/register").header(HttpHeaders.ORIGIN, "https://untrusted.example"))
                .andExpect(status().isForbidden());
    }

    private String uniqueEmail() { return UUID.randomUUID() + "@example.test"; }

    private String uniquePhone() {
        long suffix = Math.floorMod(UUID.randomUUID().getLeastSignificantBits(), 100_000_000L);
        return "+55119" + String.format("%08d", suffix);
    }

    private long registerClient() throws Exception {
        String body = json.writeValueAsString(Map.of("name", "Client", "email", uniqueEmail(),
                "password", "Senha123!", "phone", uniquePhone()));
        return read(mvc.perform(json(post("/auth/register"), body)).andExpect(status().isCreated()).andReturn())
                .get("id").asLong();
    }

    private long loginAdmin() throws Exception {
        String body = json.writeValueAsString(Map.of("email", "admin@example.test", "password", "Admin123!"));
        return read(mvc.perform(json(post("/auth/login"), body)).andExpect(status().isOk()).andReturn())
                .get("id").asLong();
    }

    private long createService(long adminId) throws Exception {
        return read(mvc.perform(multipart("/catalog").file(servicePart(null)).header("X-User-Id", adminId))
                .andExpect(status().isCreated()).andReturn()).get("idNailService").asLong();
    }

    private MockMultipartFile servicePart(Long optionId) {
        var option = new HashMap<String, Object>(Map.of("price", 150.00, "durationMinutes", 60));
        if (optionId != null) {
            option.put("idNailServiceOption", optionId);
            option.put("price", 180.25);
        }
        String body = json.writeValueAsString(Map.of("serviceName", "Manicure", "serviceDescription", "Descrição",
                "options", List.of(option), "addons", List.of()));
        return new MockMultipartFile("service", "service.json", "application/json", body.getBytes(StandardCharsets.UTF_8));
    }

    private long createAppointment(long userId, long service, String date, String time) throws Exception {
        return read(mvc.perform(booking(userId, service, date, time)).andExpect(status().isCreated()).andReturn())
                .get("id").asLong();
    }

    private MockHttpServletRequestBuilder booking(long userId, long service, String date, String time) {
        String body = json.writeValueAsString(Map.of("userId", userId, "serviceId", service, "date", date, "time", time));
        return json(post("/appointments"), body);
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private JsonNode read(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsByteArray());
    }

    /** Fornece relógio controlável e cliente OCI simulado para a suíte de integração offline. */
    @TestConfiguration
    static class TestInfrastructure {
        @Bean
        AtomicReference<Instant> testTime() { return new AtomicReference<>(BEFORE_BOOKING); }

        @Bean @Primary
        Clock testClock(AtomicReference<Instant> time) {
            return new Clock() {
                @Override public ZoneId getZone() { return ZoneId.of("America/Sao_Paulo"); }
                @Override public Clock withZone(ZoneId zone) { return Clock.fixed(instant(), zone); }
                @Override public Instant instant() { return time.get(); }
            };
        }

        @Bean
        Storage testOciStorage() throws Exception {
            Storage storage = Mockito.mock(Storage.class);
            when(storage.getNamespaceName()).thenReturn("testns");
            when(storage.upload(anyString(), anyString(), any(), any())).thenReturn(null);
            return storage;
        }
    }
}
