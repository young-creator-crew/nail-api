package school.sptech.nail_api.repository;

import org.springframework.data.jpa.repository.*;
import school.sptech.nail_api.entity.Appointment;
import school.sptech.nail_api.entity.AppointmentStatus;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/** Consulta a agenda, os intervalos ocupados e os eventos administrativos. */
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByStatusInAndStartAtLessThanAndEndAtGreaterThan(
            Collection<AppointmentStatus> statuses, LocalDateTime end, LocalDateTime start);

    @EntityGraph(attributePaths = {"client", "service"})
    @Query("""
            select a from Appointment a
            where (:userId is null or a.client.id = :userId)
                and a.status in :statuses and a.startAt > :now
            order by a.startAt, a.id
            """)
    List<Appointment> findUpcoming(Long userId, LocalDateTime now, Collection<AppointmentStatus> statuses);

    @EntityGraph(attributePaths = {"client", "service"})
    @Query("""
            select a from Appointment a
            where (:userId is null or a.client.id = :userId)
                and (a.startAt <= :now or a.status not in :statuses)
            order by a.startAt desc, a.id desc
            """)
    List<Appointment> findHistory(Long userId, LocalDateTime now, Collection<AppointmentStatus> statuses);

    List<Appointment> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(LocalDateTime start, LocalDateTime end);

    List<Appointment> findByCancelledAtGreaterThanEqualAndCancelledAtLessThan(LocalDateTime start, LocalDateTime end);

    long countByCancelledAtGreaterThanEqualAndCancelledAtLessThan(LocalDateTime start, LocalDateTime end);
}
