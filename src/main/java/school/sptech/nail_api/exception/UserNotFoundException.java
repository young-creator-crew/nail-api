package school.sptech.nail_api.exception;

import org.springframework.http.HttpStatus;

/** A conta indicada não existe ou está desativada. */
public final class UserNotFoundException extends ApiException {
    public UserNotFoundException() {
        super(HttpStatus.NOT_FOUND, "Active user not found.");
    }
}
