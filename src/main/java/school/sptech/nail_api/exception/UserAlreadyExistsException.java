package school.sptech.nail_api.exception;

import org.springframework.http.HttpStatus;

/** O e-mail ou telefone já pertence a outro cadastro. */
public final class UserAlreadyExistsException extends ApiException {
    public UserAlreadyExistsException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
