package school.sptech.nail_api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import school.sptech.nail_api.dto.user.*;
import school.sptech.nail_api.service.UserService;

/** Disponibiliza consulta, edição e desativação do perfil da conta indicada. */
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Usuários", description = "Consulta, edição e desativação de perfis.")
public class UserController {
    /** Serviço responsável pela validação de dados e persistência das contas. */
    private final UserService userService;

    public UserController(UserService userService) { this.userService = userService; }

    /** Consulta a conta indicada no cabeçalho X-User-Id. */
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

    /** Desativa a conta, cancela agendamentos futuros abertos e confirma sem corpo de resposta. */
    @Operation(summary = "Desativar conta",
            description = "Desativa logicamente a conta indicada e cancela todos os agendamentos futuros abertos.")
    @ApiResponse(responseCode = "204", description = "Conta desativada.")
    @DeleteMapping("/me")
    public ResponseEntity<Void> deactivate(
            @Parameter(description = "Identificador da conta desativada.") @RequestHeader("X-User-Id") @Positive Long userId) {
        userService.deactivate(userId);
        return ResponseEntity.noContent().build();
    }
}
