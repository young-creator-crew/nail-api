package school.sptech.nail_api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

/** Permite chamadas do frontend a partir das origens configuradas. */
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    /** Lista de origens obtida do ambiente. Cada valor contém protocolo, host e porta. */
    private final String[] origins;

    public CorsConfig(@Value("${nail.cors.origins}") String origins) {
        this.origins = Arrays.stream(origins.split(",")).map(String::strip)
                .filter(origin -> !origin.isEmpty()).toArray(String[]::new);
    }

    /** Registra no Spring MVC os métodos e cabeçalhos aceitos pelo backend. */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins(origins)
                .allowedMethods("GET", "HEAD", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("Content-Type", "Accept", "X-User-Id");
    }
}
