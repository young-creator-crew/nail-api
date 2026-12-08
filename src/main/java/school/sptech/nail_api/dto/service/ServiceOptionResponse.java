package school.sptech.nail_api.dto.service;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

/** Modalidade disponível para o serviço. */
@Schema(description = "Modalidade disponível para o serviço.")
public final class ServiceOptionResponse {
    private final Long idNailServiceOption;
    private final String optionType;
    private final BigDecimal price;
    private final int durationMinutes;

    public ServiceOptionResponse(
            Long idNailServiceOption,
            String optionType,
            BigDecimal price,
            int durationMinutes) {
        this.idNailServiceOption = idNailServiceOption;
        this.optionType = optionType;
        this.price = price;
        this.durationMinutes = durationMinutes;
    }

    public Long getIdNailServiceOption() {
        return idNailServiceOption;
    }

    public String getOptionType() {
        return optionType;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }
}
