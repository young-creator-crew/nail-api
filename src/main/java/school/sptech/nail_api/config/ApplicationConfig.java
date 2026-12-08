package school.sptech.nail_api.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;

import java.time.Clock;
import java.time.ZoneId;

/** Configura serviços compartilhados e identifica a API na documentação Swagger. */
@Configuration
@OpenAPIDefinition(info = @Info(title = "Nail Design Studio", version = "1.0",
        description = "API de contas, catálogo, agendamentos e receitas do estúdio."))
public class ApplicationConfig {
    /** Aplica o mesmo fuso às datas da agenda e aos períodos do financeiro. */
    @Bean
    Clock studioClock(@Value("${nail.time-zone}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }

}
