package school.sptech.nail_api.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import school.sptech.nail_api.dto.appointment.*;
import school.sptech.nail_api.entity.*;
import school.sptech.nail_api.exception.ApiException;
import school.sptech.nail_api.mapper.AppointmentMapper;
import school.sptech.nail_api.repository.*;

import java.time.*;
import java.util.*;

import static school.sptech.nail_api.entity.AppointmentStatus.*;

/** Controla reservas, propriedade, disponibilidade e mudanças de estado. */
@Service
public class AppointmentService {
    /** Horários de início oferecidos em cada dia de atendimento. */
    private static final List<LocalTime> START_TIMES = List.of(
            LocalTime.of(8, 0), LocalTime.of(11, 0), LocalTime.of(14, 0), LocalTime.of(17, 0));
    /** Estados que mantêm o horário ocupado e permitem remarcação futura. */
    private static final Set<AppointmentStatus> OPEN_STATUSES = Set.of(SCHEDULED, CONFIRMED);

    private final AppointmentRepository appointments;
    /** Linha única que serializa escritas na agenda entre processos. */
    private final ScheduleLockRepository calendar;
    private final NailServiceRepository services;
    private final UserService users;
    /** Receitas registradas na mesma transação que conclui o atendimento. */
    private final RevenueRepository revenues;
    private final AppointmentMapper mapper;
    /** Relógio usado para separar agenda futura, histórico e conclusão. */
    private final Clock clock;

    public AppointmentService(AppointmentRepository appointments, ScheduleLockRepository calendar,
                              NailServiceRepository services, UserService users, RevenueRepository revenues,
                              AppointmentMapper mapper, Clock clock) {
        this.appointments = appointments;
        this.calendar = calendar;
        this.services = services;
        this.users = users;
        this.revenues = revenues;
        this.mapper = mapper;
        this.clock = clock;
    }

    /** Limita a consulta à conta indicada, exceto na consulta global por administrador. */
    @Transactional(readOnly = true)
    public List<AppointmentResponse> list(Long requestedBy, Long userId, String view) {
        Long actorId = requestedBy == null ? userId : requestedBy;
        if (actorId == null) {
            throw ApiException.badRequest("Provide X-User-Id or userId to list appointments.");
        }
        if (userId != null && !userId.equals(actorId)) {
            throw ApiException.forbidden("The requested user does not match X-User-Id.");
        }
        UserAccount actor = users.requireActive(actorId);
        Long filter = actor.getRole() == UserRole.ADMIN && userId == null ? null : actorId;
        LocalDateTime now = LocalDateTime.now(clock);
        var results = switch (view) {
            case "upcoming" -> appointments.findUpcoming(filter, now, OPEN_STATUSES);
            case "history" -> appointments.findHistory(filter, now, OPEN_STATUSES);
            default -> throw ApiException.badRequest("Invalid appointment view.");
        };
        return results.stream().map(mapper::toResponse).toList();
    }

    /** Oferece somente horários futuros que comportam a duração da opção escolhida. */
    @Transactional(readOnly = true)
    public AvailabilityResponse availability(Long serviceId, Long optionId, LocalDate date) {
        NailService service = services.findById(serviceId).filter(NailService::isActive)
                .orElseThrow(() -> ApiException.notFound("Active service not found."));
        ServiceOption option = selectOption(service, optionId);
        LocalDateTime now = LocalDateTime.now(clock);
        if (date.getDayOfWeek() == DayOfWeek.SUNDAY || date.isBefore(now.toLocalDate())) {
            return new AvailabilityResponse(List.of());
        }
        var busy = appointments.findByStatusInAndStartAtLessThanAndEndAtGreaterThan(OPEN_STATUSES,
                date.atTime(START_TIMES.getLast()).plusMinutes(option.getDurationMinutes()), date.atTime(START_TIMES.getFirst()));

        List<String> times = START_TIMES.stream().filter(time -> {
            LocalDateTime start = date.atTime(time);
            LocalDateTime end = start.plusMinutes(option.getDurationMinutes());
            return start.isAfter(now) && busy.stream().noneMatch(item ->
                    item.getStartAt().isBefore(end) && item.getEndAt().isAfter(start));
        }).map(time -> time.format(AppointmentMapper.TIME_FORMAT)).toList();
        return new AvailabilityResponse(times);
    }

    /** Bloqueia a agenda antes de verificar sobreposição e gravar a reserva. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AppointmentResponse create(AppointmentRequest request) {
        lockCalendar();
        UserAccount client = users.lockActiveUser(request.getUserId());
        NailService service = lockActiveService(request.getServiceId());
        ServiceOption option = selectOption(service, request.getOptionId());
        var appointment = new Appointment(client, LocalDateTime.now(clock));
        appointment.selectService(service, option);
        reserve(appointment, request.getDate(), request.getTime(), option.getDurationMinutes());
        return mapper.toResponse(appointments.save(appointment));
    }

    /** Recalcula o intervalo e preserva os valores contratados quando só se altera o horário. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AppointmentResponse reschedule(Long userId, Long id, RescheduleRequest request) {
        lockCalendar();
        users.lockActiveUser(userId);
        Appointment appointment = findOwned(userId, id);
        requireFutureOpen(appointment);
        long duration = Duration.between(appointment.getStartAt(), appointment.getEndAt()).toMinutes();
        Long currentService = appointment.getService().getId();
        Long serviceId = request.getServiceId() == null ? currentService : request.getServiceId();
        // Remarcar sem trocar a opção mantém o preço e a duração aceitos na reserva.
        if (!serviceId.equals(currentService) || request.getOptionId() != null) {
            NailService service = lockActiveService(serviceId);
            ServiceOption option = selectOption(service, request.getOptionId());
            appointment.selectService(service, option);
            duration = option.getDurationMinutes();
        }
        reserve(appointment, request.getDate(), request.getTime(), duration);
        return mapper.toResponse(appointment);
    }

    /** Cancela uma reserva futura da conta informada e libera o intervalo. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AppointmentResponse cancel(Long userId, Long id) {
        lockCalendar();
        users.lockActiveUser(userId);
        Appointment appointment = findOwned(userId, id);
        if (appointment.getStatus() != CANCELLED) {
            requireFutureOpen(appointment);
            appointment.changeStatus(CANCELLED, LocalDateTime.now(clock));
        }
        return mapper.toResponse(appointment);
    }

    /** Valida a transição administrativa e gera receita apenas ao concluir. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AppointmentResponse changeStatus(Long userId, Long id, AppointmentStatusRequest request) {
        lockCalendar();
        users.requireAdministrator(userId);
        Appointment appointment = find(id);
        AppointmentStatus current = appointment.getStatus();
        AppointmentStatus target = request.getStatus();
        LocalDateTime now = LocalDateTime.now(clock);
        if (target == COMPLETED && request.getFinalValue() == null) {
            throw ApiException.badRequest("Final value is required to complete an appointment.");
        }
        if (target != COMPLETED && request.getFinalValue() != null) {
            throw ApiException.badRequest("Final value is only accepted when completing an appointment.");
        }
        if (current == target) {
            if (target == COMPLETED) {
                Revenue revenue = revenues.findByAppointmentId(id)
                        .orElseThrow(() -> new IllegalStateException("Completed appointment has no revenue."));
                if (revenue.getFinalValue().compareTo(request.getFinalValue()) != 0) {
                    throw ApiException.conflict("An existing revenue cannot be changed.");
                }
            }
            return mapper.toResponse(appointment);
        }
        if (!OPEN_STATUSES.contains(current)) {
            throw ApiException.conflict("A closed appointment cannot change status.");
        }
        if ((target == COMPLETED || target == NO_SHOW) && appointment.getStartAt().isAfter(now)) {
            throw ApiException.conflict("The appointment has not started yet.");
        }
        if (target == COMPLETED) {
            // O bloqueio e a restrição de unicidade protegem contra conclusões simultâneas.
            revenues.save(new Revenue(appointment, now, request.getFinalValue()));
        }
        appointment.changeStatus(target, now);
        return mapper.toResponse(appointment);
    }

    /** Valida o calendário, os limites do horário e a ocupação do intervalo. */
    private void reserve(Appointment appointment, LocalDate date, LocalTime time, long duration) {
        if (date.getDayOfWeek() == DayOfWeek.SUNDAY || !START_TIMES.contains(time)) {
            throw ApiException.badRequest("Bookings are available Monday through Saturday at 08:00, 11:00, 14:00 or 17:00.");
        }
        LocalDateTime start = date.atTime(time);
        if (!start.isAfter(LocalDateTime.now(clock))) {
            throw ApiException.badRequest("The appointment must be scheduled in the future.");
        }
        LocalDateTime end = start.plusMinutes(duration);
        boolean occupied = appointments.findByStatusInAndStartAtLessThanAndEndAtGreaterThan(OPEN_STATUSES, end, start)
                .stream().anyMatch(item -> !item.getId().equals(appointment.getId()));
        if (occupied) {
            throw ApiException.conflict("This time overlaps an existing appointment.");
        }
        appointment.schedule(start, end);
    }

    private void requireFutureOpen(Appointment appointment) {
        if (!OPEN_STATUSES.contains(appointment.getStatus()) || !appointment.getStartAt().isAfter(LocalDateTime.now(clock))) {
            throw ApiException.conflict("Only an open future appointment can be changed.");
        }
    }

    /** Restringe a operação ao vínculo gravado entre a reserva e a conta indicada. */
    private Appointment findOwned(Long userId, Long id) {
        Appointment appointment = find(id);
        if (!appointment.getClient().getId().equals(userId)) {
            throw ApiException.notFound("Appointment not found.");
        }
        return appointment;
    }

    private Appointment find(Long id) {
        return appointments.findById(id).orElseThrow(() -> ApiException.notFound("Appointment not found."));
    }

    private NailService lockActiveService(Long id) {
        return services.lockById(id).filter(NailService::isActive)
                .orElseThrow(() -> ApiException.notFound("Active service not found."));
    }

    private ServiceOption selectOption(NailService service, Long optionId) {
        return service.getOptions().stream().filter(option -> optionId == null || optionId.equals(option.getId()))
                .findFirst().orElseThrow(() -> ApiException.notFound("Service option not found."));
    }

    private void lockCalendar() {
        calendar.lockCalendar().orElseThrow(() -> new IllegalStateException("Calendar lock is not initialized."));
    }
}
