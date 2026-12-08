package school.sptech.nail_api.dto.service;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import java.util.List;

/** Dados para criar ou editar um serviço do catálogo. */
@Schema(description = "Dados para criar ou editar um serviço do catálogo.")
public final class ServiceRequest {
    @Schema(description = "Nome do serviço.") @NotBlank @Size(max = 100)
    private final String serviceName;
    @Schema(description = "Descrição para o catálogo.") @NotBlank @Size(max = 500)
    private final String serviceDescription;
    @Schema(description = "Opções do serviço, em ordem de apresentação.") @NotEmpty @Size(max = 20)
    private final List<@NotNull @Valid ServiceOptionRequest> options;
    @Schema(description = "Campo de compatibilidade com o formulário. Recebe uma lista vazia.") @Size(max = 0)
    private final List<Object> addons;

    @JsonCreator
    public ServiceRequest(
            @JsonProperty("serviceName") String serviceName,
            @JsonProperty("serviceDescription") String serviceDescription,
            @JsonProperty("options") List<ServiceOptionRequest> options,
            @JsonProperty("addons") List<Object> addons) {
        this.serviceName = serviceName;
        this.serviceDescription = serviceDescription;
        this.options = options;
        this.addons = addons;
    }

    public String getServiceName() {
        return serviceName;
    }

    public String getServiceDescription() {
        return serviceDescription;
    }

    public List<ServiceOptionRequest> getOptions() {
        return options;
    }

    public List<Object> getAddons() {
        return addons;
    }
}
