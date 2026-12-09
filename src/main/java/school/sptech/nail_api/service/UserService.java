package school.sptech.nail_api.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import school.sptech.nail_api.dto.user.*;
import school.sptech.nail_api.entity.*;
import school.sptech.nail_api.exception.ApiException;
import school.sptech.nail_api.exception.user.InvalidCredentialsException;
import school.sptech.nail_api.exception.user.UserAlreadyExistsException;
import school.sptech.nail_api.exception.user.UserNotFoundException;
import school.sptech.nail_api.mapper.UserMapper;
import school.sptech.nail_api.repository.AppointmentRepository;
import school.sptech.nail_api.repository.ScheduleLockRepository;
import school.sptech.nail_api.repository.UserRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import static school.sptech.nail_api.entity.AppointmentStatus.*;

/**
 * Mantém os dados cadastrais, credenciais e regras de perfil do usuário.
 */
@Service
public class UserService {
    /** Padrão canônico ITU-T E.164 adotado pela API (+ seguido de 8 a 15 dígitos, iniciando em 1-9). */
    public static final String E164_PHONE_REGEX = "^\\+[1-9][0-9]{7,14}$";

    private static final Set<AppointmentStatus> OPEN_STATUSES = Set.of(SCHEDULED, CONFIRMED);

    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;
    private final ScheduleLockRepository scheduleLockRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UserService(
            UserRepository userRepository,
            AppointmentRepository appointmentRepository,
            ScheduleLockRepository scheduleLockRepository,
            PasswordEncoder passwordEncoder,
            Clock clock) {
        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.scheduleLockRepository = scheduleLockRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /**
     * Normaliza os contatos, gera o hash da senha e cria um cliente ativo.
     */
    @Transactional
    public UserAccount registerAccount(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        String phone = normalizePhone(request.getPhone());
        if (phone == null) {
            throw ApiException.badRequest("Phone number is required.");
        }
        if (userRepository.existsByEmail(email)) {
            throw new UserAlreadyExistsException("Email is already registered.");
        }
        if (userRepository.existsByPhone(phone)) {
            throw new UserAlreadyExistsException("Phone is already registered.");
        }
        String passwordHash = passwordEncoder.encode(request.getPassword());
        var user = new UserAccount(null, request.getName().strip(), email, phone, passwordHash, UserRole.CLIENT, true);
        return userRepository.save(user);
    }

    /** Valida e-mail, senha e status ativo da conta no banco para login. */
    @Transactional(readOnly = true)
    public UserAccount authenticate(String rawEmail, String rawPassword) {
        String email = normalizeEmail(rawEmail);
        UserAccount user = userRepository.findByEmail(email)
                .filter(UserAccount::isActive)
                .orElseThrow(InvalidCredentialsException::new);
        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        return user;
    }

    /** Lê os dados da conta ativa indicada na requisição. */
    @Transactional(readOnly = true)
    public UserResponse profile(Long userId) {
        return UserMapper.toResponse(requireActive(userId));
    }

    /**
     * Aplica apenas os campos enviados e revalida a exclusividade dos contatos
     * alterados.
     */
    @Transactional
    public UserResponse update(Long userId, ProfileUpdateRequest request) {
        UserAccount user = lockActiveUser(userId);
        String name = request.getName() == null ? user.getName() : request.getName().strip();
        String email = request.getEmail() == null ? user.getEmail() : normalizeEmail(request.getEmail());
        if (request.getPhone() != null && request.getPhone().isBlank()) {
            throw ApiException.badRequest("Phone number cannot be blank.");
        }
        String phone = request.getPhone() == null ? user.getPhone() : normalizePhone(request.getPhone());

        if (name.isBlank() || email.isBlank()) {
            throw ApiException.badRequest("Name and email cannot be blank.");
        }
        if (!email.equals(user.getEmail()) && userRepository.existsByEmailAndIdNot(email, user.getId())) {
            throw new UserAlreadyExistsException("Email is already registered.");
        }
        if (phone != null && !Objects.equals(phone, user.getPhone())
                && userRepository.existsByPhoneAndIdNot(phone, user.getId())) {
            throw new UserAlreadyExistsException("Phone is already registered.");
        }
        user.setName(name);
        user.setEmail(email);
        user.setPhone(phone);
        return UserMapper.toResponse(user);
    }

    /**
     * Aplica a desativação lógica e cancela todos os agendamentos futuros abertos da conta,
     * liberando os horários na agenda.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deactivate(Long userId) {
        scheduleLockRepository.lockCalendar()
                .orElseThrow(() -> new IllegalStateException("Calendar lock is not initialized."));
        UserAccount user = lockActiveUser(userId);
        LocalDateTime now = LocalDateTime.now(clock);
        var futureAppointments = appointmentRepository.findUpcoming(userId, now, OPEN_STATUSES);
        for (Appointment appointment : futureAppointments) {
            appointment.setStatus(CANCELLED);
            appointment.setCancelledAt(now);
        }
        user.setActive(false);
    }

    /** Carrega a conta indicada e aplica a mesma resposta para contas inexistentes ou desativadas. */
    UserAccount requireActive(Long userId) {
        return userRepository.findById(userId).filter(UserAccount::isActive)
                .orElseThrow(UserNotFoundException::new);
    }

    /**
     * Verifica se o identificador opcional corresponde a um administrador ativo.
     */
    boolean isAdministrator(Long userId) {
        return userId != null && userRepository.findById(userId).filter(UserAccount::isActive)
                .map(user -> user.getRole() == UserRole.ADMIN).orElse(false);
    }

    /** Aplica a regra de perfil administrativo ao registro indicado no pedido. */
    UserAccount requireAdministrator(Long userId) {
        UserAccount user = requireActive(userId);
        if (user.getRole() != UserRole.ADMIN) {
            throw ApiException.forbidden("Administrator role is required.");
        }
        return user;
    }

    /**
     * Bloqueia a conta para evitar que duas operações de escrita se sobreponham.
     */
    UserAccount lockActiveUser(Long userId) {
        return userRepository.lockById(userId).filter(UserAccount::isActive)
                .orElseThrow(UserNotFoundException::new);
    }

    /** Compara e-mails sem distinguir letras maiúsculas de minúsculas. */
    private String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    /**
     * Aceita caracteres de formatação e normaliza o telefone para o padrão canônico ITU-T E.164
     * (+ seguido de 8 a 15 dígitos, iniciando por 1-9).
     */
    public static String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String digits = phone.replaceAll("[().\\s-]", "");
        String canonical = "+" + digits.replaceFirst("^\\+", "");
        if (!canonical.matches(E164_PHONE_REGEX)) {
            throw ApiException.badRequest("Invalid phone number. Use international E.164 format (+ followed by 8 to 15 digits).");
        }
        return canonical;
    }
}
