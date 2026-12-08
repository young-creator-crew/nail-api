package school.sptech.nail_api.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import school.sptech.nail_api.entity.ScheduleLock;
import java.util.Optional;

/** Serializa alterações de agenda entre instâncias da API pelo bloqueio da mesma linha. */
public interface ScheduleLockRepository extends JpaRepository<ScheduleLock, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select item from ScheduleLock item where item.id = 1")
    Optional<ScheduleLock> lockCalendar();
}
