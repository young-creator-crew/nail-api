package school.sptech.nail_api.exception;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import school.sptech.nail_api.dto.user.RegisterRequest;
import school.sptech.nail_api.exception.user.InvalidCredentialsException;
import school.sptech.nail_api.exception.user.UserAlreadyExistsException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** Assegura os códigos HTTP e a representação pública dos erros. */
class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void returnsBusinessStatusAndMessage() {
        var response = handler.handleBusinessError(new UserAlreadyExistsException("The record already exists."));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getMessage()).isEqualTo("The record already exists.");
        assertThat(response.getBody().getDetails()).isEmpty();

        var unauthorized = handler.handleBusinessError(new InvalidCredentialsException());
        assertThat(unauthorized.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(unauthorized.getBody().getMessage()).isEqualTo("Invalid email or password.");
    }

    @Test
    void showsTheRejectedFieldWithoutIncludingTheInputValue() {
        var validation = new BeanPropertyBindingResult(new RegisterRequest("", null, null, null), "request");
        validation.addError(new FieldError("request", "name", "must not be blank"));
        var error = new MethodArgumentNotValidException(mock(MethodParameter.class), validation);
        var response = handler.handleInvalidBody(error);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getMessage()).isEqualTo("Validation failed.");
        assertThat(response.getBody().getDetails()).containsExactly("name: must not be blank");
    }

    @Test
    void mapsMalformedRequestsUploadLimitsAndPersistenceConflicts() {
        var missing = handler.handleMalformedRequest(new ServletRequestBindingException("missing header"));
        assertThat(missing.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(missing.getBody().getMessage()).isEqualTo("Invalid or missing request data.");
        var conflict = handler.handleConflict(new DataIntegrityViolationException("internal details"));
        assertThat(conflict.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(conflict.getBody().getMessage()).doesNotContain("internal details");
        var largeFile = handler.handleLargeFile(new MaxUploadSizeExceededException(500));
        assertThat(largeFile.getStatusCode()).isEqualTo(HttpStatus.CONTENT_TOO_LARGE);
        assertThat(largeFile.getBody().getMessage()).contains("size limit");
    }
}
