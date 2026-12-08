package school.sptech.nail_api.dto.error;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** Contrato de erro com mensagem geral e detalhes opcionais de validação. */
@Schema(description = "Mensagem de erro retornada pela API.")
public final class ErrorResponse {
    private final String message;
    private final List<String> details;

    public ErrorResponse(String message, List<String> details) {
        this.message = message;
        this.details = details;
    }

    public String getMessage() {
        return message;
    }

    public List<String> getDetails() {
        return details;
    }
}
