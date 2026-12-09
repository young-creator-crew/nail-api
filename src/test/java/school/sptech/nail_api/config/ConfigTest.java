package school.sptech.nail_api.config;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;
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
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final AdminBootstrap bootstrap = new AdminBootstrap();
    private final DefaultApplicationArguments arguments = new DefaultApplicationArguments();

    @Test
    void createsAClockAndPasswordEncoder() {
        var config = new ApplicationConfig();
        assertThat(config.studioClock("America/Sao_Paulo").getZone())
                .isEqualTo(ZoneId.of("America/Sao_Paulo"));
        var encoded = config.passwordEncoder().encode("Senha123!");
        assertThat(config.passwordEncoder().matches("Senha123!", encoded)).isTrue();
    }

    @Test
    void normalizesCorsOriginsAndAllowsTheApplicationHeaders() {
        var registry = new InspectableCorsRegistry();
        new CorsConfig(" http://localhost:5173, , http://127.0.0.1:5173 ").addCorsMappings(registry);
        var cors = registry.configuration();
        assertThat(cors.getAllowedOrigins()).containsExactly("http://localhost:5173", "http://127.0.0.1:5173");
        assertThat(cors.getAllowedMethods()).contains("PATCH", "DELETE");
        assertThat(cors.getAllowedHeaders()).contains("Content-Type", "Accept", "X-User-Id");
    }

    @Test
    void createsTheConfiguredAdminOnceOrSkipsWhenEmailIsEmpty() throws Exception {
        when(encoder.encode("Admin123!")).thenReturn("encoded-admin-pass");
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            bootstrap.provisionAdmin(repository, encoder, validator, " ", "Admin", "Admin123!", "").run(arguments);
            verifyNoInteractions(repository);

            var runner = bootstrap.provisionAdmin(repository, encoder, validator,
                    " ADMIN@EXAMPLE.TEST ", " Admin ", "Admin123!", "55 (11) 99999-0000");
            runner.run(arguments);
            var captor = ArgumentCaptor.forClass(UserAccount.class);
            verify(repository).save(captor.capture());
            assertThat(captor.getValue().getEmail()).isEqualTo("admin@example.test");
            assertThat(captor.getValue().getName()).isEqualTo("Admin");
            assertThat(captor.getValue().getPhone()).isEqualTo("+5511999990000");
            assertThat(captor.getValue().getPasswordHash()).isEqualTo("encoded-admin-pass");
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
            assertThatThrownBy(() -> bootstrap.provisionAdmin(repository, encoder, validator, "invalid", "Admin", "Admin123!", "").run(arguments))
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("Invalid administrator");
            assertThatThrownBy(() -> bootstrap.provisionAdmin(repository, encoder, validator, "admin@example.test", "Admin", "short", "").run(arguments))
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("Invalid administrator");
            assertThatThrownBy(() -> bootstrap.provisionAdmin(repository, encoder, validator, "admin@example.test", "Admin", "Admin123!", "bad").run(arguments))
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("Invalid administrator");
            assertThatThrownBy(() -> bootstrap.provisionAdmin(repository, encoder, validator, "user1@example.test", "Admin", "Admin123!", "").run(arguments))
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("belongs to a client");
            verify(repository, never()).save(any());
        }
    }

    /** Expõe a configuração construída para inspeção durante os testes. */
    private static final class InspectableCorsRegistry extends CorsRegistry {
        org.springframework.web.cors.CorsConfiguration configuration() { return getCorsConfigurations().get("/**"); }
    }
}
