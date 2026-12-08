package school.sptech.nail_api.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import school.sptech.nail_api.dto.service.*;
import school.sptech.nail_api.entity.*;
import school.sptech.nail_api.exception.ApiException;
import school.sptech.nail_api.exception.catalog.CatalogServiceNotFoundException;
import school.sptech.nail_api.exception.catalog.InvalidCatalogPhotoException;
import school.sptech.nail_api.mapper.NailServiceMapper;
import school.sptech.nail_api.repository.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Gerencia o catálogo, as modalidades oferecidas e as imagens enviadas. */
@Service
public class CatalogService {
    /** Dá acesso aos registros e mantém o bloqueio durante alterações. */
    private final NailServiceRepository nailServiceRepository;
    /** Lê ou grava a imagem separadamente do catálogo. */
    private final ServicePhotoRepository servicePhotoRepository;
    /** Consulta o tipo de perfil informado para as operações administrativas. */
    private final UserService userService;
    private final String publicUrl;

    public CatalogService(NailServiceRepository nailServiceRepository, ServicePhotoRepository servicePhotoRepository,
                          UserService userService, @Value("${nail.public-url}") String publicUrl) {
        this.nailServiceRepository = nailServiceRepository;
        this.servicePhotoRepository = servicePhotoRepository;
        this.userService = userService;
        this.publicUrl = publicUrl.replaceFirst("/+$", "");
    }

    /** Lista apenas os serviços disponíveis para novas reservas. */
    @Transactional(readOnly = true)
    public List<ServiceResponse> listActive() {
        return nailServiceRepository.findAllByActiveTrueOrderById().stream()
                .map(service -> NailServiceMapper.toResponse(service, publicUrl)).toList();
    }

    /** Lista todos os serviços para o perfil administrativo informado. */
    @Transactional(readOnly = true)
    public List<ServiceResponse> listAll(Long userId) {
        userService.requireAdministrator(userId);
        return nailServiceRepository.findAllByOrderById().stream().map(service -> NailServiceMapper.toResponse(service, publicUrl)).toList();
    }

    /** Inclui serviços inativos somente quando o perfil informado é administrativo. */
    @Transactional(readOnly = true)
    public ServiceResponse get(Long id, Long userId) {
        return NailServiceMapper.toResponse(findVisible(id, userService.isAdministrator(userId)), publicUrl);
    }

    /** Converte o registro JPA da imagem em um DTO antes de sair do serviço. */
    @Transactional(readOnly = true)
    public ServicePhotoResponse getPhoto(Long id, Long userId) {
        findVisible(id, userService.isAdministrator(userId));
        return servicePhotoRepository.findById(id).map(NailServiceMapper::toPhotoResponse)
                .orElseThrow(() -> ApiException.notFound("Service photo not found."));
    }

    /** Cadastra o serviço e a imagem opcional na mesma transação. */
    @Transactional
    public ServiceResponse create(Long userId, ServiceRequest request, MultipartFile file) {
        userService.requireAdministrator(userId);
        return save(new NailService(), request, file);
    }

    /** Bloqueia o registro enquanto aplica as alterações de catálogo. */
    @Transactional
    public ServiceResponse update(Long userId, Long id, ServiceRequest request, MultipartFile file) {
        userService.requireAdministrator(userId);
        return save(lockService(id), request, file);
    }

    /** Retira o serviço do catálogo público e mantém o histórico de reservas. */
    @Transactional
    public void deactivate(Long userId, Long id) {
        userService.requireAdministrator(userId);
        lockService(id).setActive(false);
    }

    /** Grava o serviço para obter o ID usado na associação com a foto. */
    private ServiceResponse save(NailService service, ServiceRequest request, MultipartFile file) {
        NailServiceMapper.updateDetails(service, request);
        updateOptions(service, request.getOptions());
        nailServiceRepository.saveAndFlush(service);
        if (file != null) {
            savePhoto(service, file);
        }
        return NailServiceMapper.toResponse(service, publicUrl);
    }

    /** Preserva o ID das opções existentes e substitui a ordem pelo formulário recebido. */
    private void updateOptions(NailService service, List<ServiceOptionRequest> requests) {
        Map<Long, ServiceOption> existing = new HashMap<>();
        service.getOptions().forEach(option -> existing.put(option.getId(), option));
        List<ServiceOption> updated = new ArrayList<>();
        for (ServiceOptionRequest request : requests) {
            var option = request.getIdNailServiceOption() == null
                    ? new ServiceOption(null, service, null, null, 0, updated.size()) : existing.remove(request.getIdNailServiceOption());
            if (option == null) {
                throw ApiException.badRequest("An option ID is duplicated or does not belong to this service.");
            }
            NailServiceMapper.updateOption(option, request);
            option.setDisplayOrder(updated.size());
            updated.add(option);
        }
        service.setOptions(updated);
    }

    /** Verifica o formato a partir do conteúdo e grava a foto separadamente. */
    private void savePhoto(NailService service, MultipartFile file) {
        try {
            byte[] content = file.getBytes();
            String contentType = detectImageType(content);
            if (!contentType.equals(file.getContentType())) {
                throw new InvalidCatalogPhotoException("The uploaded file does not match its declared image type.");
            }
            ServicePhoto photo = servicePhotoRepository.findById(service.getId()).orElseGet(() -> new ServicePhoto(null, service, contentType, content));
            photo.setContentType(contentType);
            photo.setContent(content);
            servicePhotoRepository.save(photo);
            service.setHasPhoto(true);
        } catch (IOException error) {
            throw new InvalidCatalogPhotoException("Unable to read the uploaded image.");
        }
    }

    /** Identifica JPEG, PNG ou WebP pela assinatura do arquivo. */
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
        throw new InvalidCatalogPhotoException("Upload a JPEG, PNG or WebP image.");
    }

    /** Oculta serviços desativados nas consultas públicas. */
    private NailService findVisible(Long id, boolean includeInactive) {
        return nailServiceRepository.findById(id).filter(service -> includeInactive || service.isActive())
                .orElseThrow(() -> new CatalogServiceNotFoundException("Service not found."));
    }

    /** Bloqueia o registro do serviço até o fim da transação de edição. */
    private NailService lockService(Long id) {
        return nailServiceRepository.lockById(id).orElseThrow(() -> new CatalogServiceNotFoundException("Service not found."));
    }
}
