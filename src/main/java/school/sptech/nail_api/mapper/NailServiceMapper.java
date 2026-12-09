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

    /** Monta a lista de opções e devolve a URL pública da imagem salva no bucket. */
    public static ServiceResponse toResponse(NailService service) {
        var options = service.getOptions().stream()
                .map(option -> new ServiceOptionResponse(option.getId(), option.getType(),
                        option.getPrice(), option.getDurationMinutes()))
                .toList();
        return new ServiceResponse(service.getId(), service.getName(), service.getDescription(),
                service.getPhotoUrl(), service.isActive(), options, List.of());
    }

    /** Monta a resposta da rota de imagem com a URL pública armazenada no banco. */
    public static ServicePhotoResponse toPhotoResponse(NailService service) {
        return new ServicePhotoResponse(service.getPhotoUrl());
    }
}
