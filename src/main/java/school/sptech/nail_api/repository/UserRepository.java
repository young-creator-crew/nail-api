package school.sptech.nail_api.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import school.sptech.nail_api.entity.UserAccount;
import java.util.Optional;

/** Localiza contas e verifica exclusividade de e-mail e telefone. */
public interface UserRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);
    boolean existsByEmailAndIdNot(String email, Long id);
    boolean existsByPhoneAndIdNot(String phone, Long id);

    /** Serializa edições e desativação da mesma conta durante a transação. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select user from UserAccount user where user.id = :id")
    Optional<UserAccount> lockById(Long id);
}
