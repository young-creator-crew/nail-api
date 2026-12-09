package school.sptech.nail_api.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import school.sptech.nail_api.dto.user.*;
import school.sptech.nail_api.entity.*;
import school.sptech.nail_api.exception.ApiException;
import school.sptech.nail_api.exception.user.InvalidCredentialsException;
import school.sptech.nail_api.exception.user.UserAlreadyExistsException;
import school.sptech.nail_api.exception.user.UserNotFoundException;
import school.sptech.nail_api.repository.AppointmentRepository;
import school.sptech.nail_api.repository.ScheduleLockRepository;
import school.sptech.nail_api.repository.UserRepository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static school.sptech.nail_api.entity.AppointmentStatus.*;
import static school.sptech.nail_api.support.TestEntities.*;

/** Exercita cadastro com senha/telefone, autenticação, normalização e desativação com cancelamento. */
class UserServiceTest {
    private final UserRepository repository = mock(UserRepository.class);
    private final AppointmentRepository appointments = mock(AppointmentRepository.class);
    private final ScheduleLockRepository scheduleLock = mock(ScheduleLockRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final UserService service = new UserService(repository, appointments, scheduleLock, passwordEncoder, CLOCK);

    @Test
    void registersOnlyClientsWithEncodedPasswordAndNormalizedContacts() {
        when(passwordEncoder.encode("Senha123!")).thenReturn("bcrypt-hash");
        when(repository.save(any(UserAccount.class))).thenAnswer(call -> call.getArgument(0));

        var user = service.registerAccount(new RegisterRequest(" Maria ", "MARIA@EXAMPLE.TEST", "Senha123!", "55 (11) 99999-0000"));
        assertThat(user.getName()).isEqualTo("Maria");
        assertThat(user.getEmail()).isEqualTo("maria@example.test");
        assertThat(user.getPhone()).isEqualTo("+5511999990000");
        assertThat(user.getPasswordHash()).isEqualTo("bcrypt-hash");
        assertThat(user.getRole()).isEqualTo(UserRole.CLIENT);

        // Limites exatos do padrão E.164 (8 a 15 dígitos iniciando por 1-9).
        assertThat(UserService.normalizePhone("+12345678")).isEqualTo("+12345678");
        assertThat(UserService.normalizePhone("+123456789012345")).isEqualTo("+123456789012345");
        assertThatThrownBy(() -> UserService.normalizePhone("+1234567")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> UserService.normalizePhone("+1234567890123456")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> UserService.normalizePhone("+0123456789")).isInstanceOf(ApiException.class);
    }

    @Test
    void rejectsMissingDuplicateAndInvalidContactsDuringRegistration() {
        when(repository.existsByEmail("used@example.test")).thenReturn(true);
        when(repository.existsByPhone("+5511999990000")).thenReturn(true);

        assertThatThrownBy(() -> service.registerAccount(new RegisterRequest("Maria", "new@example.test", "Senha123!", " ")))
                .isInstanceOf(ApiException.class).hasMessage("Phone number is required.");
        assertThatThrownBy(() -> service.registerAccount(new RegisterRequest("Maria", "used@example.test", "Senha123!", "+5511988887777")))
                .isInstanceOf(UserAlreadyExistsException.class).hasMessage("Email is already registered.");
        assertThatThrownBy(() -> service.registerAccount(new RegisterRequest("Maria", "new@example.test", "Senha123!", "+5511999990000")))
                .isInstanceOf(UserAlreadyExistsException.class).hasMessage("Phone is already registered.");
        assertThatThrownBy(() -> service.registerAccount(new RegisterRequest("Maria", "new@example.test", "Senha123!", "abc")))
                .isInstanceOf(ApiException.class).hasMessageStartingWith("Invalid phone");
        verify(repository, never()).save(any());
    }

    @Test
    void authenticatesActiveUsersAndRejectsInvalidOrInactiveCredentials() {
        var user = account(1, UserRole.CLIENT);
        when(repository.findByEmail("user1@example.test")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Senha123!", user.getPasswordHash())).thenReturn(true);

        assertThat(service.authenticate(" USER1@EXAMPLE.TEST ", "Senha123!")).isSameAs(user);
        assertThatThrownBy(() -> service.authenticate("user1@example.test", "wrong"))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThatThrownBy(() -> service.authenticate("missing@example.test", "Senha123!"))
                .isInstanceOf(InvalidCredentialsException.class);

        user.setActive(false);
        assertThatThrownBy(() -> service.authenticate("user1@example.test", "Senha123!"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void readsUpdatesAndDeactivatesCancellingAllFutureOpenAppointments() {
        var user = account(1, UserRole.CLIENT);
        var futureFirst = appointment(10, user, service(2, 60), NOW.plusHours(2));
        var futureSecond = appointment(11, user, service(2, 60), NOW.plusDays(1));
        futureSecond.setStatus(CONFIRMED);

        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(repository.lockById(1L)).thenReturn(Optional.of(user));
        when(scheduleLock.lockCalendar()).thenReturn(Optional.of(new ScheduleLock(1)));
        when(appointments.findUpcoming(1L, NOW, Set.of(SCHEDULED, CONFIRMED)))
                .thenReturn(List.of(futureFirst, futureSecond));

        assertThat(service.profile(1L).getId()).isEqualTo(1L);
        var updated = service.update(1L, new ProfileUpdateRequest(" Maria ", "NEW@EXAMPLE.TEST", "+5511999990000"));
        assertThat(updated.getName()).isEqualTo("Maria");
        assertThat(updated.getEmail()).isEqualTo("new@example.test");
        assertThat(updated.getPhone()).isEqualTo("+5511999990000");
        assertThat(service.update(1L, new ProfileUpdateRequest(null, null, null)).getPhone()).isEqualTo(updated.getPhone());

        service.deactivate(1L);
        assertThat(user.isActive()).isFalse();
        assertThat(futureFirst.getStatus()).isEqualTo(CANCELLED);
        assertThat(futureFirst.getCancelledAt()).isEqualTo(NOW);
        assertThat(futureSecond.getStatus()).isEqualTo(CANCELLED);
        assertThat(futureSecond.getCancelledAt()).isEqualTo(NOW);
        verify(scheduleLock).lockCalendar();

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
        assertThatThrownBy(() -> service.update(1L, new ProfileUpdateRequest(null, null, "")))
                .isInstanceOf(ApiException.class).hasMessage("Phone number cannot be blank.");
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
