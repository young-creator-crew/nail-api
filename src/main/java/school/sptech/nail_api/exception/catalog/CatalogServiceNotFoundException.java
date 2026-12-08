package school.sptech.nail_api.exception.catalog;

import org.springframework.http.HttpStatus;
import school.sptech.nail_api.exception.ApiException;

/** O serviço solicitado não existe ou está indisponível. */
public final class CatalogServiceNotFoundException extends ApiException {
    public CatalogServiceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
