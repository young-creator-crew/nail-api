package school.sptech.nail_api.storage;

import com.oracle.cloud.spring.storage.Storage;
import com.oracle.cloud.spring.storage.StorageObjectMetadata;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import school.sptech.nail_api.exception.ApiException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.UUID;

/** Armazena e remove imagens dos serviços em um bucket do OCI Object Storage. */
@Component
public class OciServicePhotoStorage implements ServicePhotoStorage {
    private final Storage storage;
    private final String bucketName;
    private final String region;
    private final String configuredNamespace;
    private final String publicBaseUrl;

    public OciServicePhotoStorage(
            Storage storage,
            @Value("${nail.oci.bucket-name:}") String bucketName,
            @Value("${spring.cloud.oci.region.static:}") String region,
            @Value("${nail.oci.namespace:}") String configuredNamespace,
            @Value("${nail.oci.public-base-url:}") String publicBaseUrl) {
        this.storage = storage;
        this.bucketName = bucketName == null ? "" : bucketName.strip();
        this.region = region == null ? "" : region.strip();
        this.configuredNamespace = configuredNamespace == null ? "" : configuredNamespace.strip();
        this.publicBaseUrl = publicBaseUrl == null ? "" : publicBaseUrl.strip().replaceFirst("/+$", "");
    }

    @Override
    public StoredPhoto upload(Long serviceId, byte[] content, String contentType) {
        if (bucketName.isBlank()) {
            throw new IllegalStateException("OCI Object Storage bucket name is not configured.");
        }
        String objectKey = "services/" + serviceId + "/" + UUID.randomUUID() + extensionFor(contentType);
        StorageObjectMetadata metadata = StorageObjectMetadata.builder()
                .contentType(contentType)
                .contentLength((long) content.length)
                .build();
        try {
            storage.upload(bucketName, objectKey, new ByteArrayInputStream(content), metadata);
            return new StoredPhoto(objectKey, buildPublicUrl(objectKey));
        } catch (IOException | RuntimeException error) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Unable to store service image in OCI Object Storage.");
        }
    }

    @Override
    public void delete(String objectKey) {
        if (objectKey == null || objectKey.isBlank() || bucketName.isBlank()) {
            return;
        }
        storage.deleteObject(bucketName, objectKey);
    }

    private String buildPublicUrl(String objectKey) {
        if (!publicBaseUrl.isBlank()) {
            return publicBaseUrl + "/" + objectKey;
        }
        String namespace = configuredNamespace.isBlank() ? storage.getNamespaceName() : configuredNamespace;
        if (namespace == null || namespace.isBlank() || region.isBlank()) {
            throw new IllegalStateException("OCI region and namespace or public base URL must be configured.");
        }
        return "https://objectstorage." + region + ".oraclecloud.com/n/" + namespace + "/b/" + bucketName + "/o/" + objectKey;
    }

    private String extensionFor(String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> "";
        };
    }
}
