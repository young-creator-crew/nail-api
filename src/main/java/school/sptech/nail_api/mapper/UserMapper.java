package school.sptech.nail_api.mapper;

import school.sptech.nail_api.dto.user.*;
import school.sptech.nail_api.entity.UserAccount;
import school.sptech.nail_api.entity.UserRole;

/** Monta a representação pública dos dados cadastrais. */
public final class UserMapper {
    private UserMapper() {}

    /** Converte o tipo de usuário para o valor adotado pelo frontend. */
    public static UserResponse toResponse(UserAccount user) {
        String userType = user.getRole() == UserRole.ADMIN ? "ADMIN" : "CLIENTE";
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getPhone(), userType);
    }

}
