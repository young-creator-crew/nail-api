package school.sptech.nail_api.exception;

import org.springframework.http.HttpStatus;

/** O serviço solicitado não existe ou está indisponível. */
public final class CatalogServiceNotFoundException extends ApiException {
    public CatalogServiceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
