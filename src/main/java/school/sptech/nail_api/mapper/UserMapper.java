package school.sptech.nail_api.mapper;

import school.sptech.nail_api.dto.user.*;
import school.sptech.nail_api.entity.UserAccount;
import school.sptech.nail_api.entity.UserRole;
import org.springframework.stereotype.Component;

/** Monta a representação pública dos dados cadastrais. */
@Component
public class UserMapper {
    /** Converte o tipo de usuário para o valor adotado pelo frontend. */
    public UserResponse toResponse(UserAccount user) {
        String userType = user.getRole() == UserRole.ADMIN ? "ADMIN" : "CLIENTE";
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getPhone(), userType);
    }

}
