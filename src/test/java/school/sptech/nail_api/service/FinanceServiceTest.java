package school.sptech.nail_api.service;

import org.junit.jupiter.api.Test;
import school.sptech.nail_api.entity.*;
import school.sptech.nail_api.exception.ApiException;
import school.sptech.nail_api.repository.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static school.sptech.nail_api.support.TestEntities.*;

/** Confere períodos, totais e agregações financeiras com relógio fixo. */
class FinanceServiceTest {
    private final RevenueRepository revenues = mock(RevenueRepository.class);
    private final AppointmentRepository appointments = mock(AppointmentRepository.class);
    private final UserService users = mock(UserService.class);
    private final FinanceService finance = new FinanceService(revenues, appointments, users, CLOCK);
    private final Appointment appointment = appointment(1, account(1, UserRole.CLIENT), service(2, 60), NOW);
    private final Revenue revenue = new Revenue(null, appointment, appointment.getServiceName(), NOW, new BigDecimal("91.37"));

    @Test
    void listsUsingAnExclusiveEndDateAndMapsTheRevenue() {
        when(revenues.findByCompletedAtGreaterThanEqualAndCompletedAtLessThanOrderByCompletedAtDescIdDesc(
                LocalDate.of(2030, 5, 1).atStartOfDay(), LocalDate.of(2030, 6, 1).atStartOfDay()))
                .thenReturn(List.of(revenue));
        var item = finance.list(9L, 5, 2030).getFirst();
        verify(users).requireAdministrator(9L);
        assertThat(item.getAppointmentId()).isEqualTo(1L);
        assertThat(item.getServiceName()).isEqualTo("Manicure");
        assertThat(item.getCompletedAt()).isEqualTo(NOW);
        assertThat(item.getFinalValue()).isEqualByComparingTo("91.37");
    }

    @Test
    void summarizesUsingTheCurrentMonthAndKeepsMonetaryPrecision() {
        when(revenues.findByCompletedAtGreaterThanEqualAndCompletedAtLessThanOrderByCompletedAtDescIdDesc(
                LocalDate.of(2030, 5, 1).atStartOfDay(), LocalDate.of(2030, 6, 1).atStartOfDay()))
                .thenReturn(List.of(revenue, new Revenue(null, appointment, appointment.getServiceName(), NOW, new BigDecimal("0.01"))));
        var summary = finance.summary(9L, null, null);
        assertThat(summary.getMonth()).isEqualTo(5);
        assertThat(summary.getYear()).isEqualTo(2030);
        assertThat(summary.getCompletedAppointments()).isEqualTo(2);
        assertThat(summary.getTotalRevenue()).isEqualByComparingTo("91.38");
        assertThat(finance.summary(9L, 6, 2030).getTotalRevenue()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void aggregatesDashboardKpisAndDailyEntriesIncludingCancelledCounts() {
        when(users.requireAdministrator(9L)).thenReturn(account(9, UserRole.ADMIN));
        var start = TODAY.minusDays(1).atStartOfDay();
        var end = TODAY.plusDays(1).atStartOfDay();

        var secondCreated = appointment(2, account(1, UserRole.CLIENT), service(2, 60), NOW);
        var cancelledAppointment = appointment(3, account(1, UserRole.CLIENT), service(2, 60), NOW);
        cancelledAppointment.setStatus(AppointmentStatus.CANCELLED);
        cancelledAppointment.setCancelledAt(NOW);

        when(appointments.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end))
                .thenReturn(List.of(appointment, secondCreated, cancelledAppointment));
        when(appointments.findByCancelledAtGreaterThanEqualAndCancelledAtLessThan(start, end))
                .thenReturn(List.of(cancelledAppointment));
        when(appointments.countByCancelledAtGreaterThanEqualAndCancelledAtLessThan(start.minusDays(2), start))
                .thenReturn(2L);
        when(revenues.findByCompletedAtGreaterThanEqualAndCompletedAtLessThanOrderByCompletedAtDescIdDesc(start, end))
                .thenReturn(List.of(revenue));

        var dashboard = finance.dashboard(9L, TODAY.minusDays(1), TODAY);
        assertThat(dashboard.getAdminName()).isEqualTo("User 9");
        assertThat(dashboard.getStartDate()).isEqualTo(TODAY.minusDays(1));
        assertThat(dashboard.getEndDate()).isEqualTo(TODAY);
        assertThat(dashboard.getKpis().getTotalAppointments()).isEqualTo(3);
        assertThat(dashboard.getKpis().getCompletedAppointments()).isEqualTo(1);
        assertThat(dashboard.getKpis().getCompletedRevenue()).isEqualByComparingTo("91.37");
        assertThat(dashboard.getKpis().getCancelledAppointments()).isEqualTo(1);
        assertThat(dashboard.getKpis().getPreviousCancelledAppointments()).isEqualTo(2);
        assertThat(dashboard.getKpis().getCancellationRate()).isEqualByComparingTo("33.33");
        assertThat(dashboard.getKpis().getAverageTicket()).isEqualByComparingTo("91.37");

        assertThat(dashboard.getAppointmentsByDay()).hasSize(2);
        assertThat(dashboard.getAppointmentsByDay().getFirst().getCompleted()).isZero();
        assertThat(dashboard.getAppointmentsByDay().getFirst().getCancelled()).isZero();
        assertThat(dashboard.getAppointmentsByDay().getLast().getDate()).isEqualTo(TODAY);
        assertThat(dashboard.getAppointmentsByDay().getLast().getCreated()).isEqualTo(3);
        assertThat(dashboard.getAppointmentsByDay().getLast().getCompleted()).isEqualTo(1);
        assertThat(dashboard.getAppointmentsByDay().getLast().getCancelled()).isEqualTo(1);

        var emptyDashboard = finance.dashboard(9L, null, null);
        assertThat(emptyDashboard.getKpis().getCompletedRevenue()).isEqualByComparingTo("0.00");
        assertThat(emptyDashboard.getKpis().getCancellationRate()).isEqualByComparingTo("0.00");
        assertThat(emptyDashboard.getKpis().getAverageTicket()).isEqualByComparingTo("0.00");
    }

    @Test
    void capsCancellationRateAt100WhenCancelledExceedsCreatedInPeriod() {
        when(users.requireAdministrator(9L)).thenReturn(account(9, UserRole.ADMIN));
        var start = TODAY.atStartOfDay();
        var end = TODAY.plusDays(1).atStartOfDay();
        var cancelledAppointment = appointment(3, account(1, UserRole.CLIENT), service(2, 60), NOW);
        cancelledAppointment.setCancelledAt(NOW);
        when(appointments.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end)).thenReturn(List.of());
        when(appointments.findByCancelledAtGreaterThanEqualAndCancelledAtLessThan(start, end))
                .thenReturn(List.of(cancelledAppointment));

        var dashboard = finance.dashboard(9L, TODAY, TODAY);
        assertThat(dashboard.getKpis().getCancellationRate()).isEqualByComparingTo("100.00");
    }

    @Test
    void rejectsReversedAndExcessivePeriods() {
        when(users.requireAdministrator(9L)).thenReturn(account(9, UserRole.ADMIN));
        assertThatThrownBy(() -> finance.dashboard(9L, TODAY.plusDays(1), TODAY)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> finance.dashboard(9L, TODAY.minusDays(366), TODAY)).isInstanceOf(ApiException.class);
    }
}
