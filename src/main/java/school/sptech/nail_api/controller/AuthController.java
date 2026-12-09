package school.sptech.nail_api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import school.sptech.nail_api.dto.auth.LoginRequest;
import school.sptech.nail_api.dto.user.RegisterRequest;
import school.sptech.nail_api.dto.user.UserResponse;
import school.sptech.nail_api.service.AuthService;

/** Disponibiliza cadastro público e login simples validados no banco de dados. */
@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticação", description = "Cadastro e login validados no banco de dados para sessão no frontend.")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Cadastrar cliente")
    @ApiResponse(responseCode = "201", description = "Cliente cadastrado com sucesso.")
    @ApiResponse(responseCode = "409", description = "E-mail ou telefone já cadastrado.")
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @Operation(summary = "Autenticar usuário")
    @ApiResponse(responseCode = "200", description = "Credenciais válidas; retorna os dados da conta para a sessão.")
    @ApiResponse(responseCode = "401", description = "Credenciais inválidas ou conta inativa.")
    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
