package school.sptech.nail_api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import school.sptech.nail_api.dto.finance.*;
import school.sptech.nail_api.service.FinanceService;

import java.util.List;

/** Publica receitas e totais mensais somente para administradores. */
@RestController
@RequestMapping("/finance")
@Tag(name = "Financeiro", description = "Consultas sobre receitas geradas na conclusão de atendimentos.")
@ApiResponse(responseCode = "403", description = "Perfil administrativo obrigatório.")
public class FinanceController {
    /** Consulta as receitas e calcula os totais sobre o mesmo período. */
    private final FinanceService financeService;

    public FinanceController(FinanceService financeService) { this.financeService = financeService; }

    /** Devolve cada receita que pertence ao mês selecionado. */
    @Operation(summary = "Listar receitas por mês e ano")
    @GetMapping("/revenues")
    public ResponseEntity<List<RevenueResponse>> list(
            @RequestHeader("X-User-Id") @Positive Long userId,
            @Parameter(description = "Mês de conclusão. O padrão é o mês atual.")
            @RequestParam(required = false) @Min(1) @Max(12) Integer month,
            @Parameter(description = "Ano de conclusão. O padrão é o ano atual.")
            @RequestParam(required = false) @Min(1000) @Max(9998) Integer year) {
        return ResponseEntity.ok(financeService.list(userId, month, year));
    }

    /** Devolve a soma dos valores finais e a quantidade de atendimentos concluídos. */
    @Operation(summary = "Consultar faturamento e quantidade de atendimentos no mês")
    @GetMapping("/summary")
    public ResponseEntity<FinanceSummaryResponse> summary(
            @RequestHeader("X-User-Id") @Positive Long userId,
            @Parameter(description = "Mês de conclusão. O padrão é o mês atual.")
            @RequestParam(required = false) @Min(1) @Max(12) Integer month,
            @Parameter(description = "Ano de conclusão. O padrão é o ano atual.")
            @RequestParam(required = false) @Min(1000) @Max(9998) Integer year) {
        return ResponseEntity.ok(financeService.summary(userId, month, year));
    }
}
