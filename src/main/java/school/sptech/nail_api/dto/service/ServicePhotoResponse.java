package school.sptech.nail_api.dto.service;

import io.swagger.v3.oas.annotations.media.Schema;

/** Retorna a URL pública da imagem do serviço armazenada no bucket OCI Object Storage. */
@Schema(description = "URL pública da imagem do serviço armazenada no bucket OCI Object Storage.")
public final class ServicePhotoResponse {
    @Schema(description = "URL pública da imagem para renderização no frontend.")
    private final String photoUrl;

    public ServicePhotoResponse(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }
}
