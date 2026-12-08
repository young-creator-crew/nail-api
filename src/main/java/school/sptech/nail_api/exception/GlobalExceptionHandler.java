package school.sptech.nail_api.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import school.sptech.nail_api.dto.error.ErrorResponse;

import java.util.List;

/** Converte falhas de negócio e validação para o formato adotado pela API. */
@RestControllerAdvice
public class GlobalExceptionHandler {
    /** Aplica o status das exceções de negócio, inclusive as especializadas. */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleBusinessError(ApiException error) {
        return response(error.getStatus(), error.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleInvalidBody(MethodArgumentNotValidException error) {
        var details = error.getBindingResult().getFieldErrors().stream()
                .map(field -> field.getField() + ": " + field.getDefaultMessage())
                .toList();
        return ResponseEntity.badRequest().body(new ErrorResponse("Validation failed.", details));
    }

    @ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            ServletRequestBindingException.class, MissingServletRequestPartException.class,
            HandlerMethodValidationException.class })
    public ResponseEntity<ErrorResponse> handleMalformedRequest(Exception error) {
        return response(HttpStatus.BAD_REQUEST, "Invalid or missing request data.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleConflict(DataIntegrityViolationException error) {
        return response(HttpStatus.CONFLICT, "The submitted data conflicts with an existing record.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleLargeFile(MaxUploadSizeExceededException error) {
        return response(HttpStatus.CONTENT_TOO_LARGE, "The uploaded file exceeds the size limit.");
    }

    private ResponseEntity<ErrorResponse> response(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(message, List.of()));
    }
}
