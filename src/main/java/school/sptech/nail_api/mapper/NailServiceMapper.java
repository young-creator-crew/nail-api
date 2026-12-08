package school.sptech.nail_api.mapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import school.sptech.nail_api.dto.service.*;
import school.sptech.nail_api.entity.*;

import java.util.List;

/** Converte os campos do catálogo entre a API e as entidades persistidas. */
@Component
public class NailServiceMapper {
    /** Origem que o navegador usa para baixar as fotos do catálogo. */
    private final String publicUrl;

    public NailServiceMapper(@Value("${nail.public-url}") String publicUrl) {
        this.publicUrl = publicUrl.replaceFirst("/+$", "");
    }

    public void updateDetails(NailService service, ServiceRequest request) {
        service.updateDetails(request.getServiceName().strip(), request.getServiceDescription().strip());
    }

    public void updateOption(ServiceOption option, ServiceOptionRequest request) {
        String type = request.getOptionType() == null ? option.getType() : request.getOptionType();
        option.update(type == null ? "APLICACAO" : type, request.getPrice(), request.getDurationMinutes());
    }

    /** Monta a lista de opções e gera a URL pública quando há foto. */
    public ServiceResponse toResponse(NailService service) {
        var options = service.getOptions().stream()
                .map(option -> new ServiceOptionResponse(option.getId(), option.getType(),
                        option.getPrice(), option.getDurationMinutes()))
                .toList();
        String photoUrl = service.hasPhoto() ? publicUrl + "/catalog/" + service.getId() + "/photo" : null;
        return new ServiceResponse(service.getId(), service.getName(), service.getDescription(),
                photoUrl, service.isActive(), options, List.of());
    }

    /** Monta a representação binária utilizada pela rota de imagem. */
    public ServicePhotoResponse toPhotoResponse(ServicePhoto photo) {
        return new ServicePhotoResponse(photo.getContentType(), photo.getContent());
    }
}
