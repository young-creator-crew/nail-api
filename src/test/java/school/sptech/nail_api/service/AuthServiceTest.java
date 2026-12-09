package school.sptech.nail_api.service;

import org.junit.jupiter.api.Test;
import school.sptech.nail_api.dto.auth.LoginRequest;
import school.sptech.nail_api.dto.user.RegisterRequest;
import school.sptech.nail_api.entity.UserRole;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static school.sptech.nail_api.support.TestEntities.account;

/** Verifica o fluxo simples de cadastro e login retornando os dados públicos da conta. */
class AuthServiceTest {
    private final UserService userService = mock(UserService.class);
    private final AuthService authService = new AuthService(userService);

    @Test
    void registersAndLogsInReturningUserProfileData() {
        var client = account(1, UserRole.CLIENT);
        var admin = account(9, UserRole.ADMIN);
        var registerRequest = new RegisterRequest("Maria", "maria@example.test", "Senha123!", "+5511999990000");
        var loginRequest = new LoginRequest("admin@example.test", "Admin123!");
        when(userService.registerAccount(registerRequest)).thenReturn(client);
        when(userService.authenticate("admin@example.test", "Admin123!")).thenReturn(admin);

        var registered = authService.register(registerRequest);
        assertThat(registered.getId()).isEqualTo(1L);
        assertThat(registered.getName()).isEqualTo(client.getName());
        assertThat(registered.getEmail()).isEqualTo(client.getEmail());
        assertThat(registered.getPhone()).isEqualTo(client.getPhone());
        assertThat(registered.getUserType()).isEqualTo("CLIENTE");

        var loggedIn = authService.login(loginRequest);
        assertThat(loggedIn.getId()).isEqualTo(9L);
        assertThat(loggedIn.getUserType()).isEqualTo("ADMIN");
    }
}
