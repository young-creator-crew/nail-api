package school.sptech.nail_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import school.sptech.nail_api.entity.Revenue;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Consulta receitas pela data de conclusão e identifica a receita de um agendamento. */
public interface RevenueRepository extends JpaRepository<Revenue, Long> {
    List<Revenue> findByCompletedAtGreaterThanEqualAndCompletedAtLessThanOrderByCompletedAtDescIdDesc(
            LocalDateTime start, LocalDateTime end);

    Optional<Revenue> findByAppointmentId(Long appointmentId);
}
