package school.sptech.nail_api.dto.service;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Preço e duração de uma opção do serviço. */
@Schema(description = "Preço e duração de uma opção do serviço.")
public final class ServiceOptionRequest {
    @Schema(description = "Identificador existente em uma edição.") @Positive
    private final Long idNailServiceOption;
    @Schema(description = "Modalidade opcional. O padrão de uma nova opção é aplicação.", allowableValues = {"APLICACAO", "MANUTENCAO"}) @Pattern(regexp = "APLICACAO|MANUTENCAO")
    private final String optionType;
    @Schema(description = "Preço em reais.", example = "150.00") @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2)
    private final BigDecimal price;
    @Schema(description = "Duração em minutos.") @NotNull @Min(1) @Max(1440)
    private final Integer durationMinutes;

    @JsonCreator
    public ServiceOptionRequest(
            @JsonProperty("idNailServiceOption") Long idNailServiceOption,
            @JsonProperty("optionType") String optionType,
            @JsonProperty("price") BigDecimal price,
            @JsonProperty("durationMinutes") Integer durationMinutes) {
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

    public Integer getDurationMinutes() {
        return durationMinutes;
    }
}
