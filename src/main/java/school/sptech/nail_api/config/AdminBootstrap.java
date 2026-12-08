package school.sptech.nail_api.config;

import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;

import school.sptech.nail_api.dto.user.RegisterRequest;
import school.sptech.nail_api.entity.*;
import school.sptech.nail_api.repository.UserRepository;

import java.util.Locale;

/** Provisiona um administrador inicial a partir dos dados configurados no ambiente. */
@Configuration
public class AdminBootstrap {
    /** Cria o administrador na inicialização e preserva contas já cadastradas. */
    @Bean
    ApplicationRunner provisionAdmin(UserRepository userRepository, Validator validator,
                                    @Value("${nail.admin.email}") String email,
                                    @Value("${nail.admin.name}") String name) {
        return args -> {
            if (email.isBlank()) {
                return;
            }
            String normalizedEmail = email.strip().toLowerCase(Locale.ROOT);
            if (!validator.validate(new RegisterRequest(name, normalizedEmail, null)).isEmpty()) {
                throw new IllegalStateException("Invalid administrator bootstrap configuration.");
            }
            var existing = userRepository.findByEmail(normalizedEmail);
            if (existing.isPresent()) {
                if (existing.get().getRole() != UserRole.ADMIN) {
                    throw new IllegalStateException("Administrator bootstrap email already belongs to a client.");
                }
                return;
            }
            userRepository.save(new UserAccount(null, name.strip(), normalizedEmail, null, UserRole.ADMIN, true));
        };
    }
}
