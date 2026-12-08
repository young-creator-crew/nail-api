package school.sptech.nail_api.config;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import school.sptech.nail_api.entity.*;
import school.sptech.nail_api.repository.UserRepository;

import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static school.sptech.nail_api.support.TestEntities.account;

/** Verifica o relógio, as origens aceitas e o provisionamento administrativo. */
class ConfigTest {
    private final UserRepository repository = mock(UserRepository.class);
    private final AdminBootstrap bootstrap = new AdminBootstrap();
    private final DefaultApplicationArguments arguments = new DefaultApplicationArguments();

    @Test
    void createsAClockForTheConfiguredZone() {
        assertThat(new ApplicationConfig().studioClock("America/Sao_Paulo").getZone())
                .isEqualTo(ZoneId.of("America/Sao_Paulo"));
    }

    @Test
    void normalizesCorsOriginsAndAllowsTheApplicationHeaders() {
        var registry = new InspectableCorsRegistry();
        new CorsConfig(" http://localhost:5173, , http://127.0.0.1:5173 ").addCorsMappings(registry);
        var cors = registry.configuration();
        assertThat(cors.getAllowedOrigins()).containsExactly("http://localhost:5173", "http://127.0.0.1:5173");
        assertThat(cors.getAllowedMethods()).contains("PATCH", "DELETE");
        assertThat(cors.getAllowedHeaders()).contains("Content-Type", "X-User-Id");
    }

    @Test
    void createsTheConfiguredAdminOnceOrSkipsWhenEmailIsEmpty() throws Exception {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            bootstrap.provisionAdmin(repository, validator, " ", "Admin").run(arguments);
            verifyNoInteractions(repository);
            var runner = bootstrap.provisionAdmin(repository, validator, " ADMIN@EXAMPLE.TEST ", " Admin ");
            runner.run(arguments);
            var captor = ArgumentCaptor.forClass(UserAccount.class);
            verify(repository).save(captor.capture());
            assertThat(captor.getValue().getEmail()).isEqualTo("admin@example.test");
            assertThat(captor.getValue().getName()).isEqualTo("Admin");
            assertThat(captor.getValue().getRole()).isEqualTo(UserRole.ADMIN);

            when(repository.findByEmail("admin@example.test")).thenReturn(Optional.of(captor.getValue()));
            runner.run(arguments);
            verify(repository, times(1)).save(any(UserAccount.class));
        }
    }

    @Test
    void rejectsInvalidAdminConfigurationAndNeverPromotesAnExistingClient() {
        when(repository.findByEmail("user1@example.test")).thenReturn(Optional.of(account(1, UserRole.CLIENT)));
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertThatThrownBy(() -> bootstrap.provisionAdmin(repository, validator, "invalid", "Admin").run(arguments))
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("Invalid administrator");
            assertThatThrownBy(() -> bootstrap.provisionAdmin(repository, validator, "user1@example.test", "Admin").run(arguments))
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("belongs to a client");
            verify(repository, never()).save(any());
        }
    }

    /** Expõe a configuração construída para inspeção durante os testes. */
    private static final class InspectableCorsRegistry extends CorsRegistry {
        org.springframework.web.cors.CorsConfiguration configuration() { return getCorsConfigurations().get("/**"); }
    }
}
