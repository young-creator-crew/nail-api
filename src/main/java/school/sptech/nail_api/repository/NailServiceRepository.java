package school.sptech.nail_api.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import school.sptech.nail_api.entity.NailService;
import java.util.List;
import java.util.Optional;

/** Separa consultas do catálogo público e administrativo. */
public interface NailServiceRepository extends JpaRepository<NailService, Long> {
    @EntityGraph(attributePaths = "options")
    List<NailService> findAllByActiveTrueOrderById();

    @EntityGraph(attributePaths = "options")
    List<NailService> findAllByOrderById();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select service from NailService service where service.id = :id")
    Optional<NailService> lockById(Long id);
}
