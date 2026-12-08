package school.sptech.nail_api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import school.sptech.nail_api.dto.finance.DashboardResponse;
import school.sptech.nail_api.service.FinanceService;

import java.time.LocalDate;

/** Fornece os indicadores do painel administrativo no formato consumido pelo frontend. */
@RestController
@RequestMapping("/dashboard")
@Tag(name = "Painel", description = "Indicadores de reservas e atendimentos para administradores.")
public class DashboardController {
    /** Agrega os indicadores administrativos exibidos no painel. */
    private final FinanceService financeService;

    public DashboardController(FinanceService financeService) { this.financeService = financeService; }

    /** Recebe o período e devolve a série diária com os indicadores do painel. */
    @Operation(summary = "Consultar o resumo do painel",
            description = "As datas delimitam um intervalo inclusivo de até 366 dias.")
    @ApiResponse(responseCode = "403", description = "Perfil administrativo obrigatório.")
    @GetMapping("/summary")
    public ResponseEntity<DashboardResponse> get(@RequestHeader("X-User-Id") @Positive Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(financeService.dashboard(userId, startDate, endDate));
    }
}
