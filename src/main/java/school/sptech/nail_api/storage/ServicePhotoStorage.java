package school.sptech.nail_api.storage;

/** Contrato para armazenar e remover imagens do catálogo em object storage. */
public interface ServicePhotoStorage {
    StoredPhoto upload(Long serviceId, byte[] content, String contentType);

    void delete(String objectKey);
}
