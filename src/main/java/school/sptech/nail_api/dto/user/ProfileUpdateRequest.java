package school.sptech.nail_api.dto.user;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

/** Campos opcionais para atualizar os dados da própria conta. */
@Schema(description = "Campos opcionais para atualizar os dados da própria conta.")
public final class ProfileUpdateRequest {
    @Schema(description = "Novo nome.") @Size(max = 100)
    private final String name;
    @Schema(description = "Novo e-mail.") @Email @Size(max = 255)
    private final String email;
    @Schema(description = "Novo telefone. Envie uma cadeia vazia para removê-lo.") @Size(max = 20)
    private final String phone;

    @JsonCreator
    public ProfileUpdateRequest(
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
