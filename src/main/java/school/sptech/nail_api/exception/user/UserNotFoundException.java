package school.sptech.nail_api.exception.user;

import org.springframework.http.HttpStatus;
import school.sptech.nail_api.exception.ApiException;

/** A conta indicada não existe ou está desativada. */
public final class UserNotFoundException extends ApiException {
    public UserNotFoundException() {
        super(HttpStatus.NOT_FOUND, "Active user not found.");
    }
}
