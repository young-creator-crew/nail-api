package school.sptech.nail_api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import school.sptech.nail_api.dto.appointment.*;
import school.sptech.nail_api.service.AppointmentService;

import java.time.LocalDate;
import java.util.List;

/** Recebe consultas e alterações de reservas no formato das telas de agenda. */
@RestController
@RequestMapping("/appointments")
@Tag(name = "Agendamentos", description = "Disponibilidade, reservas e administração de atendimentos.")
public class AppointmentController {
    /** Aplica as regras de intervalo, propriedade e mudança de estado das reservas. */
    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) { this.appointmentService = appointmentService; }

    /** Separa a agenda individual da consulta global pelo perfil indicado. */
    @Operation(summary = "Listar reservas e histórico",
            description = "Para a consulta global, informe o ID administrativo em X-User-Id e omita userId.")
    @GetMapping
    public ResponseEntity<List<AppointmentResponse>> list(
            @Parameter(description = "Identificador do perfil que solicita a consulta.")
            @RequestHeader(value = "X-User-Id", required = false) @Positive Long requestedBy,
            @Parameter(description = "Identificador da conta para consultar a agenda individual.")
            @RequestParam(required = false) @Positive Long userId,
            @Parameter(description = "Próximos atendimentos ou histórico.",
                    schema = @Schema(allowableValues = {"upcoming", "history"}))
            @RequestParam(defaultValue = "upcoming") @Pattern(regexp = "upcoming|history") String view) {
        return ResponseEntity.ok(appointmentService.list(requestedBy, userId, view));
    }

    /** Retorna a lista de inícios disponíveis para a duração do serviço escolhido. */
    @Operation(summary = "Consultar horários disponíveis",
            description = "Retorna os horários livres em formato HH:mm. Informe excludeAppointmentId ao remarcar.")
    @GetMapping("/availability")
    public ResponseEntity<AvailabilityResponse> availability(
            @RequestParam @Positive Long serviceId,
            @RequestParam(required = false) @Positive Long optionId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @Parameter(description = "Reserva opcional a desconsiderar no cálculo de sobreposição (remarcação).")
            @RequestParam(required = false) @Positive Long excludeAppointmentId) {
        return ResponseEntity.ok(appointmentService.availability(serviceId, optionId, date, excludeAppointmentId));
    }

    /** Associa a reserva à conta informada e devolve o resultado com status 201. */
    @Operation(summary = "Criar uma reserva para a conta informada")
    @ApiResponse(responseCode = "201", description = "Reserva efetuada.")
    @ApiResponse(responseCode = "409", description = "Horário sobreposto a outra reserva.")
    @PostMapping
    public ResponseEntity<AppointmentResponse> create(
            @RequestHeader(value = "X-User-Id", required = false) @Positive Long requestedBy,
            @Valid @RequestBody AppointmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.create(requestedBy, request));
    }

    /** Altera o intervalo de uma reserva vinculada à conta informada somente para horários disponíveis. */
    @Operation(summary = "Remarcar uma reserva da conta informada")
    @ApiResponse(responseCode = "409", description = "Reserva indisponível para alteração ou intervalo ocupado.")
    @PatchMapping("/{id}/reschedule")
    public ResponseEntity<AppointmentResponse> reschedule(
            @RequestHeader("X-User-Id") @Positive Long userId,
            @PathVariable @Positive Long id,
            @Valid @RequestBody RescheduleRequest request) {
        return ResponseEntity.ok(appointmentService.reschedule(userId, id, request));
    }

    /** Retorna o agendamento com o estado de cancelamento aplicado. */
    @Operation(summary = "Cancelar uma reserva da conta informada")
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<AppointmentResponse> cancel(
            @RequestHeader("X-User-Id") @Positive Long userId,
            @PathVariable @Positive Long id) {
        return ResponseEntity.ok(appointmentService.cancel(userId, id));
    }

    /** Encaminha a mudança de estado, incluindo o valor final quando aplicável. */
    @Operation(summary = "Alterar estado de atendimento como administrador",
            description = "A conclusão exige valor final e cria uma única receita. O atendimento deve ter começado.")
    @ApiResponse(responseCode = "403", description = "Perfil administrativo obrigatório.")
    @ApiResponse(responseCode = "409", description = "Alteração incompatível com o estado ou horário atual.")
    @PatchMapping("/{id}/status")
    public ResponseEntity<AppointmentResponse> changeStatus(
            @RequestHeader("X-User-Id") @Positive Long userId,
            @PathVariable @Positive Long id,
            @Valid @RequestBody AppointmentStatusRequest request) {
        return ResponseEntity.ok(appointmentService.changeStatus(userId, id, request));
    }
}
