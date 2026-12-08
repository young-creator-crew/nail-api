package school.sptech.nail_api.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import school.sptech.nail_api.dto.user.*;
import school.sptech.nail_api.entity.*;
import school.sptech.nail_api.exception.ApiException;
import school.sptech.nail_api.exception.user.UserAlreadyExistsException;
import school.sptech.nail_api.exception.user.UserNotFoundException;
import school.sptech.nail_api.repository.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static school.sptech.nail_api.support.TestEntities.account;

/** Exercita cadastro, normalização e regras de perfil sem consultar o banco. */
class UserServiceTest {
    private final UserRepository repository = mock(UserRepository.class);
    private final UserService service = new UserService(repository);

    @Test
    void registersOnlyClientsAndNormalizesContacts() {
        when(repository.save(any(UserAccount.class))).thenAnswer(call -> call.getArgument(0));
        var user = service.register(new RegisterRequest(" Maria ", "MARIA@EXAMPLE.TEST", "55 (11) 99999-0000"));
        assertThat(user.getName()).isEqualTo("Maria");
        assertThat(user.getEmail()).isEqualTo("maria@example.test");
        assertThat(user.getPhone()).isEqualTo("+5511999990000");
        assertThat(user.getUserType()).isEqualTo("CLIENTE");
    }

    @Test
    void rejectsDuplicateAndInvalidContactsDuringRegistration() {
        when(repository.existsByEmail("used@example.test")).thenReturn(true);
        when(repository.existsByPhone("+5511999990000")).thenReturn(true);
        assertThatThrownBy(() -> service.register(new RegisterRequest("Maria", "used@example.test", null)))
                .isInstanceOf(UserAlreadyExistsException.class).hasMessage("Email is already registered.");
        assertThatThrownBy(() -> service.register(new RegisterRequest("Maria", "new@example.test", "+5511999990000")))
                .isInstanceOf(UserAlreadyExistsException.class).hasMessage("Phone is already registered.");
        assertThatThrownBy(() -> service.register(new RegisterRequest("Maria", "new@example.test", "abc")))
                .isInstanceOf(ApiException.class).hasMessageStartingWith("Invalid phone");
        verify(repository, never()).save(any());
    }

    @Test
    void readsUpdatesAndDeactivatesTheRequestedProfile() {
        var user = account(1, UserRole.CLIENT);
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(repository.lockById(1L)).thenReturn(Optional.of(user));
        assertThat(service.profile(1L).getId()).isEqualTo(1L);
        var updated = service.update(1L, new ProfileUpdateRequest(" Maria ", "NEW@EXAMPLE.TEST", "+5511999990000"));
        assertThat(updated.getName()).isEqualTo("Maria");
        assertThat(updated.getEmail()).isEqualTo("new@example.test");
        assertThat(updated.getPhone()).isEqualTo("+5511999990000");
        assertThat(service.update(1L, new ProfileUpdateRequest(null, null, null)).getPhone()).isEqualTo(updated.getPhone());
        assertThat(service.update(1L, new ProfileUpdateRequest(null, null, "")).getPhone()).isNull();
        service.deactivate(1L);
        assertThat(user.isActive()).isFalse();
        assertThatThrownBy(() -> service.profile(1L)).isInstanceOf(UserNotFoundException.class);
        assertThatThrownBy(() -> service.deactivate(1L)).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void disallowsBlankOrDuplicateProfileChanges() {
        var user = account(1, UserRole.CLIENT);
        when(repository.lockById(1L)).thenReturn(Optional.of(user));
        when(repository.existsByEmailAndIdNot("used@example.test", 1L)).thenReturn(true);
        when(repository.existsByPhoneAndIdNot("+5511999990000", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, new ProfileUpdateRequest(" ", null, null)))
                .isInstanceOf(ApiException.class).hasMessageContaining("cannot be blank");
        assertThatThrownBy(() -> service.update(1L, new ProfileUpdateRequest(null, " ", null)))
                .isInstanceOf(ApiException.class).hasMessageContaining("cannot be blank");
        assertThatThrownBy(() -> service.update(1L, new ProfileUpdateRequest(null, "used@example.test", null)))
                .isInstanceOf(UserAlreadyExistsException.class).hasMessage("Email is already registered.");
        assertThatThrownBy(() -> service.update(1L, new ProfileUpdateRequest(null, null, "+5511999990000")))
                .isInstanceOf(UserAlreadyExistsException.class).hasMessage("Phone is already registered.");
        assertThat(user.getEmail()).isEqualTo("user1@example.test");
    }

    @Test
    void distinguishesActiveAdministratorsFromClientsAndMissingAccounts() {
        var administrator = account(2, UserRole.ADMIN);
        when(repository.findById(1L)).thenReturn(Optional.of(account(1, UserRole.CLIENT)));
        when(repository.findById(2L)).thenReturn(Optional.of(administrator));

        assertThat(service.isAdministrator(null)).isFalse();
        assertThat(service.isAdministrator(1L)).isFalse();
        assertThat(service.isAdministrator(2L)).isTrue();
        assertThat(service.isAdministrator(3L)).isFalse();
        assertThat(service.requireAdministrator(2L)).isSameAs(administrator);
        assertThatThrownBy(() -> service.requireAdministrator(1L)).isInstanceOfSatisfying(ApiException.class,
                error -> assertThat(error.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        assertThatThrownBy(() -> service.requireActive(3L)).isInstanceOfSatisfying(ApiException.class,
                error -> assertThat(error.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
