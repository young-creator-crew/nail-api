package school.sptech.nail_api.dto.user;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

/** Dados para cadastrar uma conta de cliente. */
@Schema(description = "Dados para cadastrar uma conta de cliente.")
public final class RegisterRequest {
    @Schema(description = "Nome completo.", example = "Maria Silva") @NotBlank @Size(max = 100)
    private final String name;
    @Schema(description = "E-mail de contato.") @NotBlank @Email @Size(max = 255)
    private final String email;
    @Schema(description = "Telefone opcional com código do país.", example = "+5511999999999") @Size(max = 20)
    private final String phone;

    @JsonCreator
    public RegisterRequest(
            @JsonProperty("name") String name,
            @JsonProperty("email") String email,
            @JsonProperty("phone") String phone) {
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }
}
