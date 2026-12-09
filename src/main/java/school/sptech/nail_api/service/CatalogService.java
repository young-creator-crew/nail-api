package school.sptech.nail_api.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import school.sptech.nail_api.dto.service.*;
import school.sptech.nail_api.entity.*;
import school.sptech.nail_api.exception.ApiException;
import school.sptech.nail_api.exception.catalog.CatalogServiceNotFoundException;
import school.sptech.nail_api.exception.catalog.InvalidCatalogPhotoException;
import school.sptech.nail_api.mapper.NailServiceMapper;
import school.sptech.nail_api.repository.NailServiceRepository;
import school.sptech.nail_api.storage.ServicePhotoStorage;
import school.sptech.nail_api.storage.StoredPhoto;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Gerencia o catálogo, as modalidades oferecidas e o envio de imagens ao bucket OCI. */
@Service
public class CatalogService {
    /** Dá acesso aos registros e mantém o bloqueio durante alterações. */
    private final NailServiceRepository nailServiceRepository;
    /** Integração com o OCI Object Storage para gravar e remover imagens. */
    private final ServicePhotoStorage servicePhotoStorage;
    /** Consulta o tipo de perfil informado para as operações administrativas. */
    private final UserService userService;

    public CatalogService(
            NailServiceRepository nailServiceRepository,
            ServicePhotoStorage servicePhotoStorage,
            UserService userService) {
        this.nailServiceRepository = nailServiceRepository;
        this.servicePhotoStorage = servicePhotoStorage;
        this.userService = userService;
    }

    /** Lista apenas os serviços disponíveis para novas reservas. */
    @Transactional(readOnly = true)
    public List<ServiceResponse> listActive() {
        return nailServiceRepository.findAllByActiveTrueOrderById().stream()
                .map(NailServiceMapper::toResponse).toList();
    }

    /** Lista todos os serviços para o perfil administrativo autenticado. */
    @Transactional(readOnly = true)
    public List<ServiceResponse> listAll(Long userId) {
        userService.requireAdministrator(userId);
        return nailServiceRepository.findAllByOrderById().stream()
                .map(NailServiceMapper::toResponse).toList();
    }

    /** Inclui serviços inativos somente quando o perfil autenticado é administrativo. */
    @Transactional(readOnly = true)
    public ServiceResponse get(Long id, Long userId) {
        return NailServiceMapper.toResponse(findVisible(id, userService.isAdministrator(userId)));
    }

    /** Retorna a URL pública da foto armazenada no bucket para renderização no frontend. */
    @Transactional(readOnly = true)
    public ServicePhotoResponse getPhoto(Long id, Long userId) {
        NailService service = findVisible(id, userService.isAdministrator(userId));
        if (service.getPhotoUrl() == null || service.getPhotoUrl().isBlank()) {
            throw ApiException.notFound("Service photo not found.");
        }
        return NailServiceMapper.toPhotoResponse(service);
    }

    /** Cadastra o serviço e envia a imagem opcional ao bucket OCI. */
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

    /** Grava o serviço para obter o ID usado na chave do objeto no bucket. */
    private ServiceResponse save(NailService service, ServiceRequest request, MultipartFile file) {
        NailServiceMapper.updateDetails(service, request);
        updateOptions(service, request.getOptions());
        nailServiceRepository.saveAndFlush(service);
        if (file != null) {
            savePhoto(service, file);
        }
        return NailServiceMapper.toResponse(service);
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

    /** Verifica a assinatura do arquivo, envia ao bucket OCI e salva chave e URL no banco. */
    private void savePhoto(NailService service, MultipartFile file) {
        byte[] content = readBytes(file);
        String contentType = detectImageType(content);
        if (!contentType.equals(file.getContentType())) {
            throw new InvalidCatalogPhotoException("The uploaded file does not match its declared image type.");
        }
        String previousKey = service.getPhotoObjectKey();
        StoredPhoto stored = servicePhotoStorage.upload(service.getId(), content, contentType);
        service.setPhotoObjectKey(stored.getObjectKey());
        service.setPhotoUrl(stored.getUrl());
        if (previousKey != null && !previousKey.isBlank() && !previousKey.equals(stored.getObjectKey())) {
            try {
                servicePhotoStorage.delete(previousKey);
            } catch (RuntimeException ignored) {
                // Mantém a nova foto salva caso a remoção assíncrona do objeto anterior falhe.
            }
        }
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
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
