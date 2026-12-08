package school.sptech.nail_api.dto.service;

import org.springframework.core.io.ByteArrayResource;

/** Transporta a foto como recurso binário para o Spring MVC escrever diretamente na resposta. */
public final class ServicePhotoResponse extends ByteArrayResource {
    /** Tipo MIME detectado no momento em que a foto foi enviada. */
    private final String contentType;

    public ServicePhotoResponse(String contentType, byte[] content) {
        super(content);
        this.contentType = contentType;
    }

    /** Informa ao navegador qual formato de imagem deve ser exibido. */
    public String getContentType() { return contentType; }
}
