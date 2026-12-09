package school.sptech.nail_api.config;

import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;

import school.sptech.nail_api.dto.user.RegisterRequest;
import school.sptech.nail_api.entity.*;
import school.sptech.nail_api.repository.UserRepository;
import school.sptech.nail_api.service.UserService;

import java.util.Locale;

/** Provisiona um administrador inicial a partir dos dados configurados no ambiente. */
@Configuration
public class AdminBootstrap {
    /** Cria o administrador na inicialização e preserva contas já cadastradas. */
    @Bean
    ApplicationRunner provisionAdmin(UserRepository userRepository, PasswordEncoder passwordEncoder, Validator validator,
                                    @Value("${nail.admin.email}") String email,
                                    @Value("${nail.admin.name}") String name,
                                    @Value("${nail.admin.password}") String password,
                                    @Value("${nail.admin.phone:}") String phone) {
        return args -> {
            if (email.isBlank()) {
                return;
            }
            String normalizedEmail = email.strip().toLowerCase(Locale.ROOT);
            String normalizedPhone = null;
            if (!phone.isBlank()) {
                try {
                    normalizedPhone = UserService.normalizePhone(phone);
                } catch (RuntimeException error) {
                    throw new IllegalStateException("Invalid administrator bootstrap configuration.", error);
                }
            }
            String phoneForValidation = normalizedPhone == null ? "+5511999999999" : normalizedPhone;
            if (!validator.validate(new RegisterRequest(name, normalizedEmail, password, phoneForValidation)).isEmpty()) {
                throw new IllegalStateException("Invalid administrator bootstrap configuration.");
            }
            var existing = userRepository.findByEmail(normalizedEmail);
            if (existing.isPresent()) {
                if (existing.get().getRole() != UserRole.ADMIN) {
                    throw new IllegalStateException("Administrator bootstrap email already belongs to a client.");
                }
                return;
            }
            userRepository.save(new UserAccount(null, name.strip(), normalizedEmail, normalizedPhone,
                    passwordEncoder.encode(password), UserRole.ADMIN, true));
        };
    }
}
