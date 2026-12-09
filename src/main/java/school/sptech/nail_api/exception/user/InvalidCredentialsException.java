package school.sptech.nail_api.exception.user;

import org.springframework.http.HttpStatus;
import school.sptech.nail_api.exception.ApiException;

/** Credenciais inválidas ou conta indisponível para autenticação. */
public final class InvalidCredentialsException extends ApiException {
    public InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
    }
}
