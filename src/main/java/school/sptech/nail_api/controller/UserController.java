package school.sptech.nail_api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import school.sptech.nail_api.dto.user.*;
import school.sptech.nail_api.service.UserService;

/** Disponibiliza cadastro e manutenção dos dados de usuário. */
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Usuários", description = "Cadastro, consulta, edição e desativação de perfis.")
public class UserController {
    /** Serviço responsável pela validação de dados e persistência das contas. */
    private final UserService userService;

    public UserController(UserService userService) { this.userService = userService; }

    /** Retorna os dados da nova conta de cliente com status de criação. */
    @Operation(summary = "Cadastrar cliente")
    @ApiResponse(responseCode = "201", description = "Cliente cadastrado.")
    @ApiResponse(responseCode = "409", description = "E-mail ou telefone já cadastrado.")
    @PostMapping
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.register(request));
    }

    /** Consulta a conta indicada no cabeçalho, mantendo o caminho do perfil. */
    @Operation(summary = "Consultar perfil")
    @GetMapping("/me")
    public ResponseEntity<UserResponse> get(
            @Parameter(description = "Identificador da conta consultada.") @RequestHeader("X-User-Id") @Positive Long userId) {
        return ResponseEntity.ok(userService.profile(userId));
    }

    /** Devolve a representação do perfil com as mudanças aplicadas. */
    @Operation(summary = "Alterar dados do perfil")
    @ApiResponse(responseCode = "200", description = "Perfil atualizado.")
    @ApiResponse(responseCode = "409", description = "E-mail ou telefone já cadastrado.")
    @PatchMapping("/me")
    public ResponseEntity<UserResponse> update(
            @Parameter(description = "Identificador da conta editada.") @RequestHeader("X-User-Id") @Positive Long userId,
            @Valid @RequestBody ProfileUpdateRequest request) {
        return ResponseEntity.ok(userService.update(userId, request));
    }

    /** Desativa a conta e confirma a operação sem corpo de resposta. */
    @Operation(summary = "Desativar conta")
    @ApiResponse(responseCode = "204", description = "Conta desativada.")
    @DeleteMapping("/me")
    public ResponseEntity<Void> deactivate(
            @Parameter(description = "Identificador da conta desativada.") @RequestHeader("X-User-Id") @Positive Long userId) {
        userService.deactivate(userId);
        return ResponseEntity.noContent().build();
    }
}
