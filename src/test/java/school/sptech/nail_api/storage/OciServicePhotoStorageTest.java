package school.sptech.nail_api.storage;

import com.oracle.cloud.spring.storage.Storage;
import com.oracle.cloud.spring.storage.StorageObjectMetadata;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import school.sptech.nail_api.exception.ApiException;

import java.io.IOException;
import java.io.InputStream;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Verifica upload, montagem da URL pública e remoção de objetos no OCI Object Storage. */
class OciServicePhotoStorageTest {
    private final Storage storage = mock(Storage.class);

    @Test
    void uploadsAndBuildsDefaultOciPublicUrl() throws Exception {
        when(storage.getNamespaceName()).thenReturn("myns");
        var adapter = new OciServicePhotoStorage(storage, "nail-bucket", "sa-saopaulo-1", "", "");

        StoredPhoto stored = adapter.upload(5L, new byte[]{1, 2, 3}, "image/png");

        var metadataCaptor = ArgumentCaptor.forClass(StorageObjectMetadata.class);
        verify(storage).upload(eq("nail-bucket"), eq(stored.getObjectKey()), any(InputStream.class), metadataCaptor.capture());
        assertThat(metadataCaptor.getValue().getContentType()).isEqualTo("image/png");
        assertThat(metadataCaptor.getValue().getContentLength()).isEqualTo(3L);
        assertThat(stored.getObjectKey()).startsWith("services/5/").endsWith(".png");
        assertThat(stored.getUrl()).isEqualTo("https://objectstorage.sa-saopaulo-1.oraclecloud.com/n/myns/b/nail-bucket/o/" + stored.getObjectKey());
    }

    @Test
    void usesConfiguredPublicBaseUrlAndSupportsJpegAndWebpAndDelete() throws Exception {
        var adapter = new OciServicePhotoStorage(storage, "nail-bucket", "", "", "https://cdn.example.com/photos/");

        StoredPhoto jpg = adapter.upload(2L, new byte[]{1}, "image/jpeg");
        StoredPhoto webp = adapter.upload(2L, new byte[]{1}, "image/webp");
        assertThat(jpg.getObjectKey()).endsWith(".jpg");
        assertThat(jpg.getUrl()).startsWith("https://cdn.example.com/photos/services/2/");
        assertThat(webp.getObjectKey()).endsWith(".webp");

        adapter.delete(jpg.getObjectKey());
        adapter.delete(" ");
        adapter.delete(null);
        verify(storage, times(1)).deleteObject("nail-bucket", jpg.getObjectKey());
    }

    @Test
    void failsCleanlyWhenConfigurationIsMissingOrOciUploadThrows() throws Exception {
        var missingBucket = new OciServicePhotoStorage(storage, "", "sa-saopaulo-1", "ns", "");
        assertThatThrownBy(() -> missingBucket.upload(1L, new byte[]{1}, "image/png"))
                .isInstanceOf(IllegalStateException.class);
        missingBucket.delete("services/1/a.png");
        verify(storage, never()).deleteObject(any(), any());

        doThrow(new IOException("network error")).when(storage).upload(anyString(), anyString(), any(), any());
        var adapter = new OciServicePhotoStorage(storage, "nail-bucket", "sa-saopaulo-1", "ns", "");
        assertThatThrownBy(() -> adapter.upload(1L, new byte[]{1}, "image/png"))
                .isInstanceOfSatisfying(ApiException.class, error -> assertThat(error.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }
}
