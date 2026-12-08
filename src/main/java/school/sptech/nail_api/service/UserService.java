package school.sptech.nail_api.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import school.sptech.nail_api.dto.user.*;
import school.sptech.nail_api.entity.*;
import school.sptech.nail_api.exception.ApiException;
import school.sptech.nail_api.mapper.UserMapper;
import school.sptech.nail_api.repository.UserRepository;

import java.util.Locale;
import java.util.Objects;

/** Mantém os dados cadastrais e verifica o tipo de perfil nas regras de negócio. */
@Service
public class UserService {
    /** Repositório que verifica unicidade e permite bloquear contas durante edições. */
    private final UserRepository users;

    /** Conversor para o formato usado pelas rotas de usuário. */
    private final UserMapper mapper;

    public UserService(UserRepository users, UserMapper mapper) {
        this.users = users;
        this.mapper = mapper;
    }

    /** Normaliza os contatos e atribui o perfil de cliente a cada cadastro público. */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        String phone = normalizePhone(request.getPhone());
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("Email is already registered.");
        }
        if (phone != null && users.existsByPhone(phone)) {
            throw ApiException.conflict("Phone is already registered.");
        }
        var user = new UserAccount(request.getName().strip(), email, phone, UserRole.CLIENT);
        return mapper.toResponse(users.save(user));
    }

    /** Lê os dados da conta ativa indicada na requisição. */
    @Transactional(readOnly = true)
    public UserResponse profile(Long userId) {
        return mapper.toResponse(requireActive(userId));
    }

    /** Aplica apenas os campos enviados e revalida a exclusividade dos contatos alterados. */
    @Transactional
    public UserResponse update(Long userId, ProfileUpdateRequest request) {
        UserAccount user = lockActiveUser(userId);
        String name = request.getName() == null ? user.getName() : request.getName().strip();
        String email = request.getEmail() == null ? user.getEmail() : normalizeEmail(request.getEmail());
        String phone = request.getPhone() == null ? user.getPhone() : normalizePhone(request.getPhone());

        if (name.isBlank() || email.isBlank()) {
            throw ApiException.badRequest("Name and email cannot be blank.");
        }
        if (!email.equals(user.getEmail()) && users.existsByEmailAndIdNot(email, user.getId())) {
            throw ApiException.conflict("Email is already registered.");
        }
        if (phone != null && !Objects.equals(phone, user.getPhone()) && users.existsByPhoneAndIdNot(phone, user.getId())) {
            throw ApiException.conflict("Phone is already registered.");
        }
        user.updateProfile(name, email, phone);
        return mapper.toResponse(user);
    }

    /** Aplica a desativação lógica sem remover os agendamentos existentes. */
    @Transactional
    public void deactivate(Long userId) {
        lockActiveUser(userId).deactivate();
    }

    /** Obtém o registro ativo pelo identificador informado para a operação. */
    UserAccount requireActive(Long userId) {
        return users.findById(userId).filter(UserAccount::isActive)
                .orElseThrow(() -> ApiException.notFound("Active user not found."));
    }

    /** Verifica se o identificador opcional corresponde a um administrador ativo. */
    boolean isAdministrator(Long userId) {
        return userId != null && users.findById(userId).filter(UserAccount::isActive)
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

    /** Bloqueia a conta para evitar que duas operações de escrita se sobreponham. */
    UserAccount lockActiveUser(Long userId) {
        return users.lockById(userId).filter(UserAccount::isActive)
                .orElseThrow(() -> ApiException.notFound("Active user not found."));
    }

    /** Compara e-mails sem distinguir letras maiúsculas de minúsculas. */
    private String normalizeEmail(String email) { return email.strip().toLowerCase(Locale.ROOT); }

    /** Aceita caracteres de formatação e guarda o telefone sempre com código do país. */
    private String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String normalized = phone.replaceAll("[().\\s-]", "");
        if (!normalized.matches("\\+?[1-9][0-9]{7,14}")) {
            throw ApiException.badRequest("Invalid phone number. Use the country code and number.");
        }
        return "+" + normalized.replaceFirst("^\\+", "");
    }
}
