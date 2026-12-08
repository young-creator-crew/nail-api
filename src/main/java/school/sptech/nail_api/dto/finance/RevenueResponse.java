package school.sptech.nail_api.dto.finance;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Receita criada pela conclusão de um atendimento. */
@Schema(description = "Receita criada pela conclusão de um atendimento.")
public final class RevenueResponse {
    private final Long id;
    private final Long appointmentId;
    private final String serviceName;
    private final LocalDateTime completedAt;
    private final BigDecimal finalValue;

    public RevenueResponse(
            Long id,
            Long appointmentId,
            String serviceName,
            LocalDateTime completedAt,
            BigDecimal finalValue) {
        this.id = id;
        this.appointmentId = appointmentId;
        this.serviceName = serviceName;
        this.completedAt = completedAt;
        this.finalValue = finalValue;
    }

    public Long getId() {
        return id;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public BigDecimal getFinalValue() {
        return finalValue;
    }
}
