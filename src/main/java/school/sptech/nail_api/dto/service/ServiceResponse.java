package school.sptech.nail_api.dto.service;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** Serviço do catálogo no formato consumido pelo frontend. */
@Schema(description = "Serviço do catálogo no formato consumido pelo frontend.")
public final class ServiceResponse {
    private final Long idNailService;
    private final String serviceName;
    private final String serviceDescription;
    @Schema(description = "Endereço público da foto, quando cadastrada.")
    private final String photoUrl;
    @Schema(description = "Indica se o serviço aceita novos agendamentos.")
    private final boolean active;
    private final List<ServiceOptionResponse> options;
    @Schema(description = "Lista vazia reservada pelo contrato do catálogo.")
    private final List<Object> addons;

    public ServiceResponse(
            Long idNailService,
            String serviceName,
            String serviceDescription,
            String photoUrl,
            boolean active,
            List<ServiceOptionResponse> options,
            List<Object> addons) {
        this.idNailService = idNailService;
        this.serviceName = serviceName;
        this.serviceDescription = serviceDescription;
        this.photoUrl = photoUrl;
        this.active = active;
        this.options = options;
        this.addons = addons;
    }

    public Long getIdNailService() {
        return idNailService;
    }

    public String getServiceName() {
        return serviceName;
    }

    public String getServiceDescription() {
        return serviceDescription;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public boolean isActive() {
        return active;
    }

    public List<ServiceOptionResponse> getOptions() {
        return options;
    }

    public List<Object> getAddons() {
        return addons;
    }
}
