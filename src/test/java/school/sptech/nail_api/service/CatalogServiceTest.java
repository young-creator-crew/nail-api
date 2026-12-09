package school.sptech.nail_api.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import school.sptech.nail_api.dto.service.*;
import school.sptech.nail_api.entity.*;
import school.sptech.nail_api.exception.ApiException;
import school.sptech.nail_api.exception.catalog.CatalogServiceNotFoundException;
import school.sptech.nail_api.exception.catalog.InvalidCatalogPhotoException;
import school.sptech.nail_api.repository.NailServiceRepository;
import school.sptech.nail_api.storage.ServicePhotoStorage;
import school.sptech.nail_api.storage.StoredPhoto;

import java.io.IOException;
import java.util.*;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static school.sptech.nail_api.support.TestEntities.*;

/** Exercita as modalidades, as regras de visibilidade e o armazenamento de imagens no OCI. */
class CatalogServiceTest {
    private final NailServiceRepository services = mock(NailServiceRepository.class);
    private final ServicePhotoStorage photoStorage = mock(ServicePhotoStorage.class);
    private final UserService users = mock(UserService.class);
    private final CatalogService catalog = new CatalogService(services, photoStorage, users);
    private final NailService manicure = service(2, 60);

    @Test
    void listsActiveServicesAndIncludesInactiveServicesOnlyForAdministration() {
        var inactive = service(3, 30);
        inactive.setActive(false);
        when(services.findAllByActiveTrueOrderById()).thenReturn(List.of(manicure));
        when(services.findAllByOrderById()).thenReturn(List.of(manicure, inactive));
        when(services.findById(3L)).thenReturn(Optional.of(inactive));
        when(users.isAdministrator(9L)).thenReturn(true);

        assertThat(catalog.listActive()).extracting(ServiceResponse::getIdNailService).containsExactly(2L);
        assertThat(catalog.listAll(9L)).extracting(ServiceResponse::isActive).containsExactly(true, false);
        verify(users).requireAdministrator(9L);
        assertThat(catalog.get(3L, 9L).isActive()).isFalse();
        assertThatThrownBy(() -> catalog.get(3L, null)).isInstanceOf(CatalogServiceNotFoundException.class);
        assertThatThrownBy(() -> catalog.get(999L, 9L)).isInstanceOf(CatalogServiceNotFoundException.class);
    }

    @Test
    void createsUpdatesAndDeactivatesWhileKeepingAnExistingOption() {
        when(services.saveAndFlush(any(NailService.class))).thenAnswer(call -> {
            NailService saved = call.getArgument(0);
            if (saved.getId() == null) {
                saved.setId(4L);
            }
            return saved;
        });
        var created = catalog.create(9L, request(null, null), null);
        assertThat(created.getServiceName()).isEqualTo("Pedicure");
        assertThat(created.getServiceDescription()).isEqualTo("Detalhes");
        assertThat(created.getOptions().getFirst().getOptionType()).isEqualTo("APLICACAO");
        assertThat(created.getAddons()).isEmpty();

        when(services.lockById(2L)).thenReturn(Optional.of(manicure));
        var updated = catalog.update(9L, 2L, request(20L, "MANUTENCAO"), null);
        var updatedOption = updated.getOptions().getFirst();
        assertThat(updatedOption.getIdNailServiceOption()).isEqualTo(20L);
        assertThat(updatedOption.getOptionType()).isEqualTo("MANUTENCAO");
        assertThat(updatedOption.getPrice()).isEqualTo(PRICE);
        assertThat(updatedOption.getDurationMinutes()).isEqualTo(80);
        assertThat(catalog.update(9L, 2L, request(20L, null), null).getOptions().getFirst().getOptionType())
                .isEqualTo("MANUTENCAO");
        catalog.deactivate(9L, 2L);
        assertThat(manicure.isActive()).isFalse();
        assertThatThrownBy(() -> catalog.deactivate(9L, 999L)).isInstanceOf(CatalogServiceNotFoundException.class);
        assertThatThrownBy(() -> catalog.update(9L, 2L, request(900L, null), null)).isInstanceOf(ApiException.class)
                .hasMessageContaining("option ID");
    }

    @ParameterizedTest
    @MethodSource("imageFormats")
    void uploadsToOciBucketReturnsPublicUrlAndDeletesPreviousObjectOnReplace(String mimeType, byte[] bytes) {
        when(services.lockById(2L)).thenReturn(Optional.of(manicure));
        when(services.findById(2L)).thenReturn(Optional.of(manicure));
        String firstUrl = "https://objectstorage.sa-saopaulo-1.oraclecloud.com/n/ns/b/bucket/o/services/2/first.img";
        String secondUrl = "https://objectstorage.sa-saopaulo-1.oraclecloud.com/n/ns/b/bucket/o/services/2/second.img";
        when(photoStorage.upload(eq(2L), eq(bytes), eq(mimeType)))
                .thenReturn(new StoredPhoto("services/2/first.img", firstUrl))
                .thenReturn(new StoredPhoto("services/2/second.img", secondUrl));

        var output = catalog.update(9L, 2L, request(20L, null),
                new MockMultipartFile("foto", "example", mimeType, bytes));
        assertThat(output.getPhotoUrl()).isEqualTo(firstUrl);
        assertThat(catalog.getPhoto(2L, null).getPhotoUrl()).isEqualTo(firstUrl);

        var replaced = catalog.update(9L, 2L, request(20L, null),
                new MockMultipartFile("foto", "new", mimeType, bytes));
        assertThat(replaced.getPhotoUrl()).isEqualTo(secondUrl);
        verify(photoStorage).delete("services/2/first.img");
    }

    @Test
    void rejectsMissingImagesDeclaredTypeMismatchAndReadFailures() throws IOException {
        when(services.findById(2L)).thenReturn(Optional.of(manicure));
        when(services.lockById(2L)).thenReturn(Optional.of(manicure));
        assertThatThrownBy(() -> catalog.getPhoto(2L, null)).isInstanceOf(ApiException.class).hasMessage("Service photo not found.");
        assertThatThrownBy(() -> catalog.update(9L, 2L, request(20L, null),
                new MockMultipartFile("foto", "bad", "image/jpeg", new byte[]{1, 2})))
                .isInstanceOf(InvalidCatalogPhotoException.class).hasMessage("Upload a JPEG, PNG or WebP image.");
        assertThatThrownBy(() -> catalog.update(9L, 2L, request(20L, null),
                new MockMultipartFile("foto", "bad", "image/png", new byte[]{(byte) 255, (byte) 216, (byte) 255})))
                .isInstanceOf(InvalidCatalogPhotoException.class).hasMessageContaining("declared image type");
        var unreadable = mock(MultipartFile.class);
        when(unreadable.getBytes()).thenThrow(new IOException("unreadable"));
        assertThatThrownBy(() -> catalog.update(9L, 2L, request(20L, null), unreadable))
                .isInstanceOf(InvalidCatalogPhotoException.class).hasMessage("Unable to read the uploaded image.");
        verify(photoStorage, never()).upload(any(), any(), any());
    }

    private static Stream<Arguments> imageFormats() {
        return Stream.of(
                Arguments.of("image/jpeg", new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff}),
                Arguments.of("image/png", new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a}),
                Arguments.of("image/webp", new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'}));
    }

    private ServiceRequest request(Long optionId, String type) {
        return new ServiceRequest(" Pedicure ", " Detalhes ",
                List.of(new ServiceOptionRequest(optionId, type, PRICE, 80)), List.of());
    }
}
