package school.sptech.nail_api.dto.user;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import school.sptech.nail_api.service.UserService;

/** Dados obrigatórios para cadastrar uma conta de cliente. */
@Schema(description = "Dados obrigatórios para cadastrar uma conta de cliente.")
public final class RegisterRequest {
    @Schema(description = "Nome completo.", example = "Maria Silva") @NotBlank @Size(max = 100)
    private final String name;
    @Schema(description = "E-mail de contato.") @NotBlank @Email @Size(max = 255)
    private final String email;
    @Schema(description = "Senha de acesso (mínimo de 8 caracteres).", example = "Senha123!") @NotBlank @Size(min = 8, max = 128)
    private final String password;
    @Schema(description = "Telefone obrigatório no padrão ITU-T E.164 (+ seguido de 8 a 15 dígitos).",
            example = "+5511999999999", pattern = UserService.E164_PHONE_REGEX) @NotBlank @Size(max = 20)
    private final String phone;

    @JsonCreator
    public RegisterRequest(
            @JsonProperty("name") String name,
            @JsonProperty("email") String email,
            @JsonProperty("password") String password,
            @JsonProperty("phone") String phone) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.phone = phone;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public String getPhone() {
        return phone;
    }
}
