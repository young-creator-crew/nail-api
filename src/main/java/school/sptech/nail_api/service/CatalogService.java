package school.sptech.nail_api.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import school.sptech.nail_api.dto.service.*;
import school.sptech.nail_api.entity.*;
import school.sptech.nail_api.exception.ApiException;
import school.sptech.nail_api.mapper.NailServiceMapper;
import school.sptech.nail_api.repository.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Gerencia o catálogo, as modalidades oferecidas e as imagens enviadas. */
@Service
public class CatalogService {
    /** Dá acesso aos registros e mantém o bloqueio durante alterações. */
    private final NailServiceRepository services;
    /** Lê ou grava a imagem separadamente do catálogo. */
    private final ServicePhotoRepository photos;
    private final NailServiceMapper mapper;
    /** Consulta o tipo de perfil informado para as operações administrativas. */
    private final UserService users;

    public CatalogService(NailServiceRepository services, ServicePhotoRepository photos, NailServiceMapper mapper,
                          UserService users) {
        this.services = services;
        this.photos = photos;
        this.mapper = mapper;
        this.users = users;
    }

    /** Lista apenas os serviços disponíveis para novas reservas. */
    @Transactional(readOnly = true)
    public List<ServiceResponse> listActive() {
        return services.findAllByActiveTrueOrderById().stream().map(mapper::toResponse).toList();
    }

    /** Lista todos os serviços para o perfil administrativo informado. */
    @Transactional(readOnly = true)
    public List<ServiceResponse> listAll(Long userId) {
        users.requireAdministrator(userId);
        return services.findAllByOrderById().stream().map(mapper::toResponse).toList();
    }

    /** Inclui serviços inativos somente quando o perfil informado é administrativo. */
    @Transactional(readOnly = true)
    public ServiceResponse get(Long id, Long userId) {
        return mapper.toResponse(findVisible(id, users.isAdministrator(userId)));
    }

    /** Converte o registro JPA da imagem em um DTO antes de sair do serviço. */
    @Transactional(readOnly = true)
    public ServicePhotoResponse getPhoto(Long id, Long userId) {
        findVisible(id, users.isAdministrator(userId));
        return photos.findById(id).map(mapper::toPhotoResponse)
                .orElseThrow(() -> ApiException.notFound("Service photo not found."));
    }

    /** Cadastra o serviço e a imagem opcional na mesma transação. */
    @Transactional
    public ServiceResponse create(Long userId, ServiceRequest request, MultipartFile file) {
        users.requireAdministrator(userId);
        return save(new NailService(), request, file);
    }

    /** Bloqueia o registro enquanto aplica as alterações de catálogo. */
    @Transactional
    public ServiceResponse update(Long userId, Long id, ServiceRequest request, MultipartFile file) {
        users.requireAdministrator(userId);
        return save(lockService(id), request, file);
    }

    /** Retira o serviço do catálogo público e mantém o histórico de reservas. */
    @Transactional
    public void deactivate(Long userId, Long id) {
        users.requireAdministrator(userId);
        lockService(id).deactivate();
    }

    /** Grava o serviço para obter o ID usado na associação com a foto. */
    private ServiceResponse save(NailService service, ServiceRequest request, MultipartFile file) {
        mapper.updateDetails(service, request);
        updateOptions(service, request.getOptions());
        services.saveAndFlush(service);
        if (file != null) {
            savePhoto(service, file);
        }
        return mapper.toResponse(service);
    }

    /** Preserva o ID das opções existentes e substitui a ordem pelo formulário recebido. */
    private void updateOptions(NailService service, List<ServiceOptionRequest> requests) {
        Map<Long, ServiceOption> existing = new HashMap<>();
        service.getOptions().forEach(option -> existing.put(option.getId(), option));
        List<ServiceOption> updated = new ArrayList<>();
        for (ServiceOptionRequest request : requests) {
            var option = request.getIdNailServiceOption() == null
                    ? new ServiceOption(service) : existing.remove(request.getIdNailServiceOption());
            if (option == null) {
                throw ApiException.badRequest("An option ID is duplicated or does not belong to this service.");
            }
            mapper.updateOption(option, request);
            option.setDisplayOrder(updated.size());
            updated.add(option);
        }
        service.replaceOptions(updated);
    }

    /** Verifica o formato a partir do conteúdo e grava a foto separadamente. */
    private void savePhoto(NailService service, MultipartFile file) {
        try {
            byte[] content = file.getBytes();
            String contentType = detectImageType(content);
            if (!contentType.equals(file.getContentType())) {
                throw ApiException.badRequest("The uploaded file does not match its declared image type.");
            }
            ServicePhoto photo = photos.findById(service.getId()).orElseGet(() -> new ServicePhoto(service));
            photo.update(contentType, content);
            photos.save(photo);
            service.markPhotoPresent();
        } catch (IOException error) {
            throw ApiException.badRequest("Unable to read the uploaded image.");
        }
    }

    // Reconhece as assinaturas dos formatos aceitos antes de publicar o arquivo.
    private String detectImageType(byte[] content) {
        if (content.length >= 3 && content[0] == (byte) 0xff
                && content[1] == (byte) 0xd8 && content[2] == (byte) 0xff) {
            return "image/jpeg";
        }
        byte[] png = {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a};
        if (content.length >= png.length && Arrays.equals(content, 0, png.length, png, 0, png.length)) {
            return "image/png";
        }
        if (content.length >= 12 && "RIFF".equals(new String(content, 0, 4, StandardCharsets.US_ASCII))
                && "WEBP".equals(new String(content, 8, 4, StandardCharsets.US_ASCII))) {
            return "image/webp";
        }
        throw ApiException.badRequest("Upload a JPEG, PNG or WebP image.");
    }

    private NailService findVisible(Long id, boolean includeInactive) {
        return services.findById(id).filter(service -> includeInactive || service.isActive())
                .orElseThrow(() -> ApiException.notFound("Service not found."));
    }

    private NailService lockService(Long id) {
        return services.lockById(id).orElseThrow(() -> ApiException.notFound("Service not found."));
    }
}
