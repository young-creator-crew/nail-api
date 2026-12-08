package school.sptech.nail_api.dto.appointment;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import school.sptech.nail_api.entity.AppointmentStatus;

/** Alteração administrativa do estado de um atendimento. */
@Schema(description = "Alteração administrativa do estado de um atendimento.")
public final class AppointmentStatusRequest {
    @Schema(description = "Novo estado do atendimento.") @NotNull
    private final AppointmentStatus status;
    @Schema(description = "Valor final em reais, obrigatório ao concluir.", example = "150.00") @PositiveOrZero @Digits(integer = 8, fraction = 2)
    private final BigDecimal finalValue;

    @JsonCreator
    public AppointmentStatusRequest(
            @JsonProperty("status") AppointmentStatus status,
            @JsonProperty("finalValue") BigDecimal finalValue) {
        this.status = status;
        this.finalValue = finalValue;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public BigDecimal getFinalValue() {
        return finalValue;
    }
}
