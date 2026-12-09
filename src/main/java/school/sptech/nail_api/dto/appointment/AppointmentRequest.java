package school.sptech.nail_api.dto.appointment;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalTime;

/** Dados para reservar um horário para a conta autenticada. */
@Schema(description = "Dados para reservar um horário para a conta autenticada.")
public final class AppointmentRequest {
    @Schema(description = "Identificador opcional da conta; quando informado deve corresponder ao usuário autenticado.") @Positive
    private final Long userId;
    @NotNull @Positive
    private final Long serviceId;
    @Positive
    private final Long optionId;
    @Schema(description = "Data da reserva.", example = "2027-01-11") @NotNull
    private final LocalDate date;
    @Schema(description = "Horário local do estúdio.", example = "08:00") @NotNull
    private final LocalTime time;

    @JsonCreator
    public AppointmentRequest(
            @JsonProperty("userId") Long userId,
            @JsonProperty("serviceId") Long serviceId,
            @JsonProperty("optionId") Long optionId,
            @JsonProperty("date") LocalDate date,
            @JsonProperty("time") LocalTime time) {
        this.userId = userId;
        this.serviceId = serviceId;
        this.optionId = optionId;
        this.date = date;
        this.time = time;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getServiceId() {
        return serviceId;
    }

    public Long getOptionId() {
        return optionId;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getTime() {
        return time;
    }
}
