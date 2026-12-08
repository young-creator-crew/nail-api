package school.sptech.nail_api.dto.appointment;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.math.BigDecimal;
import school.sptech.nail_api.entity.AppointmentStatus;

/** Dados da reserva no formato usado pelas agendas do frontend. */
@Schema(description = "Dados da reserva no formato usado pelas agendas do frontend.")
public final class AppointmentResponse {
    private final Long id;
    private final Long userId;
    private final String clientName;
    private final Long serviceId;
    private final String service;
    private final LocalDate date;
    @Schema(description = "Horário inicial no formato de 24 horas.", example = "11:00")
    private final String time;
    @Schema(description = "Preço contratado na reserva.")
    private final BigDecimal price;
    @Schema(description = "Rótulo exibido na agenda.")
    private final String status;
    @Schema(description = "Código do estado para integrações.")
    private final AppointmentStatus statusCode;

    public AppointmentResponse(
            Long id,
            Long userId,
            String clientName,
            Long serviceId,
            String service,
            LocalDate date,
            String time,
            BigDecimal price,
            String status,
            AppointmentStatus statusCode) {
        this.id = id;
        this.userId = userId;
        this.clientName = clientName;
        this.serviceId = serviceId;
        this.service = service;
        this.date = date;
        this.time = time;
        this.price = price;
        this.status = status;
        this.statusCode = statusCode;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getClientName() {
        return clientName;
    }

    public Long getServiceId() {
        return serviceId;
    }

    public String getService() {
        return service;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getTime() {
        return time;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public String getStatus() {
        return status;
    }

    public AppointmentStatus getStatusCode() {
        return statusCode;
    }
}
