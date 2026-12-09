package school.sptech.nail_api.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import school.sptech.nail_api.dto.finance.*;
import school.sptech.nail_api.entity.*;
import school.sptech.nail_api.exception.ApiException;
import school.sptech.nail_api.mapper.RevenueMapper;
import school.sptech.nail_api.repository.*;

import java.math.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

/** Consulta as receitas por período e calcula os indicadores administrativos. */
@Service
@Transactional(readOnly = true)
public class FinanceService {
    private static final BigDecimal HUNDRED = new BigDecimal("100.00");

    /** Fonte dos valores finais registrados na conclusão. */
    private final RevenueRepository revenueRepository;
    /** Fonte dos eventos de criação e cancelamento exibidos no painel. */
    private final AppointmentRepository appointmentRepository;
    private final UserService userService;
    /** Define o mês padrão e o último dia das consultas sem filtro. */
    private final Clock clock;

    public FinanceService(RevenueRepository revenueRepository, AppointmentRepository appointmentRepository,
                          UserService userService, Clock clock) {
        this.revenueRepository = revenueRepository;
        this.appointmentRepository = appointmentRepository;
        this.userService = userService;
        this.clock = clock;
    }

    /** Lista as receitas pelo mês da conclusão, em ordem decrescente. */
    public List<RevenueResponse> list(Long userId, Integer month, Integer year) {
        userService.requireAdministrator(userId);
        YearMonth period = resolveMonth(month, year);
        return findRevenue(period.atDay(1), period.plusMonths(1).atDay(1)).stream().map(RevenueMapper::toResponse).toList();
    }

    /** Soma os valores finais do mês e conta os registros usados no cálculo. */
    public FinanceSummaryResponse summary(Long userId, Integer month, Integer year) {
        userService.requireAdministrator(userId);
        YearMonth period = resolveMonth(month, year);
        List<Revenue> records = findRevenue(period.atDay(1), period.plusMonths(1).atDay(1));
        return new FinanceSummaryResponse(period.getMonthValue(), period.getYear(), total(records), records.size());
    }

    /** Agrupa os eventos por dia e calcula os indicadores do intervalo informado. */
    public DashboardResponse dashboard(Long userId, LocalDate requestedStart, LocalDate requestedEnd) {
        String adminName = userService.requireAdministrator(userId).getName();
        LocalDate end = requestedEnd == null ? LocalDate.now(clock) : requestedEnd;
        LocalDate start = requestedStart == null ? end.minusDays(30) : requestedStart;
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        if (days < 1 || days > 366 || start.getYear() < 1001 || end.getYear() > 9998) {
            throw ApiException.badRequest("Dashboard dates must define a valid period of at most 366 days.");
        }
        LocalDate exclusiveEnd = end.plusDays(1);
        List<Revenue> records = findRevenue(start, exclusiveEnd);
        List<Appointment> createdRecords = appointmentRepository
                .findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start.atStartOfDay(), exclusiveEnd.atStartOfDay());
        List<Appointment> cancelledRecords = appointmentRepository
                .findByCancelledAtGreaterThanEqualAndCancelledAtLessThan(start.atStartOfDay(), exclusiveEnd.atStartOfDay());

        var createdByDay = createdRecords.stream()
                .collect(Collectors.groupingBy(item -> item.getCreatedAt().toLocalDate(), Collectors.counting()));
        var completedByDay = records.stream()
                .collect(Collectors.groupingBy(item -> item.getCompletedAt().toLocalDate(), Collectors.counting()));
        var cancelledByDay = cancelledRecords.stream()
                .collect(Collectors.groupingBy(item -> item.getCancelledAt().toLocalDate(), Collectors.counting()));

        var daily = start.datesUntil(exclusiveEnd).map(day -> new DashboardResponse.DailyEntry(
                day,
                createdByDay.getOrDefault(day, 0L),
                completedByDay.getOrDefault(day, 0L),
                cancelledByDay.getOrDefault(day, 0L)
        )).toList();

        long totalCreated = createdRecords.size();
        long cancelled = cancelledRecords.size();
        long previousCancelled = appointmentRepository.countByCancelledAtGreaterThanEqualAndCancelledAtLessThan(
                start.minusDays(days).atStartOfDay(), start.atStartOfDay());
        BigDecimal completedRevenue = total(records);
        BigDecimal average = records.isEmpty() ? BigDecimal.ZERO.setScale(2)
                : completedRevenue.divide(BigDecimal.valueOf(records.size()), 2, RoundingMode.HALF_UP);
        BigDecimal cancellationRate = computeCancellationRate(cancelled, totalCreated);

        var kpis = new DashboardResponse.Kpis(
                totalCreated,
                records.size(),
                completedRevenue,
                cancelled,
                previousCancelled,
                cancellationRate,
                average);
        return new DashboardResponse(adminName, start, end, kpis, daily);
    }

    /** Calcula o percentual de cancelamento no período limitado ao intervalo 0.00..100.00. */
    private BigDecimal computeCancellationRate(long cancelled, long totalCreated) {
        if (cancelled == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        if (totalCreated == 0 || cancelled >= totalCreated) {
            return HUNDRED;
        }
        return BigDecimal.valueOf(cancelled)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalCreated), 2, RoundingMode.HALF_UP);
    }

    /** Preenche o mês e o ano omitidos usando o relógio do estúdio. */
    private YearMonth resolveMonth(Integer month, Integer year) {
        YearMonth now = YearMonth.now(clock);
        return YearMonth.of(year == null ? now.getYear() : year, month == null ? now.getMonthValue() : month);
    }

    private List<Revenue> findRevenue(LocalDate start, LocalDate exclusiveEnd) {
        return revenueRepository.findByCompletedAtGreaterThanEqualAndCompletedAtLessThanOrderByCompletedAtDescIdDesc(
                start.atStartOfDay(), exclusiveEnd.atStartOfDay());
    }

    /** Soma os valores finais registrados mantendo a precisão monetária. */
    private BigDecimal total(List<Revenue> records) {
        return records.stream().map(Revenue::getFinalValue).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
