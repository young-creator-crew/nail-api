package school.sptech.nail_api.exception.user;

import org.springframework.http.HttpStatus;
import school.sptech.nail_api.exception.ApiException;

/** O e-mail ou telefone já pertence a outro cadastro. */
public final class UserAlreadyExistsException extends ApiException {
    public UserAlreadyExistsException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
