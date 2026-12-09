package school.sptech.nail_api.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import school.sptech.nail_api.dto.auth.LoginRequest;
import school.sptech.nail_api.dto.user.RegisterRequest;
import school.sptech.nail_api.dto.user.UserResponse;
import school.sptech.nail_api.mapper.UserMapper;

/** Valida cadastro e login diretamente contra os dados persistidos no banco. */
@Service
public class AuthService {
    private final UserService userService;

    public AuthService(UserService userService) {
        this.userService = userService;
    }

    /** Cadastra um novo cliente com e-mail, senha e telefone e retorna os dados para a sessão do frontend. */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        return UserMapper.toResponse(userService.registerAccount(request));
    }

    /** Valida e-mail e senha de uma conta ativa no banco e retorna os dados públicos do usuário. */
    @Transactional(readOnly = true)
    public UserResponse login(LoginRequest request) {
        return UserMapper.toResponse(userService.authenticate(request.getEmail(), request.getPassword()));
    }
}
