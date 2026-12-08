package school.sptech.nail_api.dto.appointment;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalTime;

/** Nova data e horário, com troca de serviço opcional. */
@Schema(description = "Nova data e horário, com troca de serviço opcional.")
public final class RescheduleRequest {
    @Positive
    private final Long serviceId;
    @Positive
    private final Long optionId;
    @NotNull
    private final LocalDate date;
    @NotNull
    private final LocalTime time;

    @JsonCreator
    public RescheduleRequest(
            @JsonProperty("serviceId") Long serviceId,
            @JsonProperty("optionId") Long optionId,
            @JsonProperty("date") LocalDate date,
            @JsonProperty("time") LocalTime time) {
        this.serviceId = serviceId;
        this.optionId = optionId;
        this.date = date;
        this.time = time;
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
