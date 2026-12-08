package school.sptech.nail_api.mapper;

import school.sptech.nail_api.dto.service.*;
import school.sptech.nail_api.entity.*;

import java.util.List;

/** Converte os campos do catálogo entre a API e as entidades persistidas. */
public final class NailServiceMapper {
    private NailServiceMapper() {}

    public static void updateDetails(NailService service, ServiceRequest request) {
        service.setName(request.getServiceName().strip());
        service.setDescription(request.getServiceDescription().strip());
    }

    public static void updateOption(ServiceOption option, ServiceOptionRequest request) {
        String type = request.getOptionType() == null ? option.getType() : request.getOptionType();
        option.setType(type == null ? "APLICACAO" : type);
        option.setPrice(request.getPrice());
        option.setDurationMinutes(request.getDurationMinutes());
    }

    /** Monta a lista de opções e gera a URL pública quando há foto. */
    public static ServiceResponse toResponse(NailService service, String publicUrl) {
        var options = service.getOptions().stream()
                .map(option -> new ServiceOptionResponse(option.getId(), option.getType(),
                        option.getPrice(), option.getDurationMinutes()))
                .toList();
        String photoUrl = service.getHasPhoto() ? publicUrl + "/catalog/" + service.getId() + "/photo" : null;
        return new ServiceResponse(service.getId(), service.getName(), service.getDescription(),
                photoUrl, service.isActive(), options, List.of());
    }

    /** Monta a representação binária utilizada pela rota de imagem. */
    public static ServicePhotoResponse toPhotoResponse(ServicePhoto photo) {
        return new ServicePhotoResponse(photo.getContentType(), photo.getContent());
    }
}
