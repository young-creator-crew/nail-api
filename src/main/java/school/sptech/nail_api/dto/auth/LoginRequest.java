package school.sptech.nail_api.dto.auth;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

/** Credenciais utilizadas para autenticar uma conta existente. */
@Schema(description = "Credenciais utilizadas para autenticar uma conta existente.")
public final class LoginRequest {
    @Schema(description = "E-mail cadastrado.", example = "maria@email.com") @NotBlank @Email @Size(max = 255)
    private final String email;
    @Schema(description = "Senha da conta.") @NotBlank @Size(max = 128)
    private final String password;

    @JsonCreator
    public LoginRequest(
            @JsonProperty("email") String email,
            @JsonProperty("password") String password) {
        this.email = email;
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }
}
