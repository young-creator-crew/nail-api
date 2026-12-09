package school.sptech.nail_api.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import school.sptech.nail_api.service.UserService;

/** Dados públicos da própria conta. */
@Schema(description = "Dados públicos da própria conta.")
public final class UserResponse {
    @Schema(description = "Identificador do usuário.")
    private final Long id;
    @Schema(description = "Nome do usuário.")
    private final String name;
    @Schema(description = "E-mail de contato.")
    private final String email;
    @Schema(description = "Telefone de contato no padrão ITU-T E.164.", example = "+5511999999999",
            pattern = UserService.E164_PHONE_REGEX)
    private final String phone;
    @Schema(description = "Perfil da conta.", allowableValues = {"ADMIN", "CLIENTE"})
    private final String userType;

    public UserResponse(Long id, String name, String email, String phone, String userType) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.userType = userType;
    }

    public Long getId() {
        return id;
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

    public String getUserType() {
        return userType;
    }
}
