package school.sptech.nail_api.exception.catalog;

import org.springframework.http.HttpStatus;
import school.sptech.nail_api.exception.ApiException;

/** A imagem enviada não pôde ser lida ou está em formato inválido. */
public final class InvalidCatalogPhotoException extends ApiException {
    public InvalidCatalogPhotoException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
