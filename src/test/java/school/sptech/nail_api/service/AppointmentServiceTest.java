package school.sptech.nail_api.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import school.sptech.nail_api.dto.appointment.*;
import school.sptech.nail_api.entity.*;
import school.sptech.nail_api.exception.ApiException;
import school.sptech.nail_api.exception.appointment.AppointmentConflictException;
import school.sptech.nail_api.exception.appointment.AppointmentNotFoundException;
import school.sptech.nail_api.exception.catalog.CatalogServiceNotFoundException;
import school.sptech.nail_api.repository.*;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static school.sptech.nail_api.entity.AppointmentStatus.*;
import static school.sptech.nail_api.support.TestEntities.*;

/** Verifica a agenda com repositórios simulados e horários fixos. */
class AppointmentServiceTest {
    private final AppointmentRepository reservations = mock(AppointmentRepository.class);
    private final ScheduleLockRepository calendar = mock(ScheduleLockRepository.class);
    private final NailServiceRepository catalog = mock(NailServiceRepository.class);
    private final UserService users = mock(UserService.class);
    private final RevenueRepository revenues = mock(RevenueRepository.class);
    private final AppointmentService agenda = new AppointmentService(
            reservations, calendar, catalog, users, revenues, CLOCK);

    private final UserAccount client = account(1, UserRole.CLIENT);
    private final NailService manicure = service(2, 60);
    private final Appointment future = appointment(3, client, manicure, NOW.plusHours(1));
    private final Appointment past = appointment(4, client, manicure, NOW.minusHours(1));
    private final LocalTime firstSlot = LocalTime.of(8, 0);

    @BeforeEach
    void prepareRepositories() {
        when(calendar.lockCalendar()).thenReturn(Optional.of(new ScheduleLock(1)));
        when(catalog.lockById(2L)).thenReturn(Optional.of(manicure));
        when(catalog.findById(2L)).thenReturn(Optional.of(manicure));
        when(users.lockActiveUser(1L)).thenReturn(client);
        when(reservations.findById(3L)).thenReturn(Optional.of(future));
        when(reservations.findById(4L)).thenReturn(Optional.of(past));
    }

    @Test
    void distinguishesPersonalAndGlobalViews() {
        when(users.requireActive(1L)).thenReturn(client);
        when(users.requireActive(9L)).thenReturn(account(9, UserRole.ADMIN));
        when(reservations.findUpcoming(1L, NOW, Set.of(SCHEDULED, CONFIRMED))).thenReturn(List.of(future));
        when(reservations.findHistory(null, NOW, Set.of(SCHEDULED, CONFIRMED))).thenReturn(List.of(past));

        var personal = agenda.list(1L, 1L, "upcoming").getFirst();
        assertThat(personal.getId()).isEqualTo(3L);
        assertThat(personal.getUserId()).isEqualTo(1L);
        assertThat(personal.getClientName()).isEqualTo(client.getName());
        assertThat(personal.getService()).isEqualTo("Manicure");
        assertThat(personal.getDate()).isEqualTo(TODAY);
        assertThat(personal.getTime()).isEqualTo("08:00");
        assertThat(agenda.list(9L, null, "history")).extracting(AppointmentResponse::getId).containsExactly(4L);
        assertThatThrownBy(() -> agenda.list(null, null, "upcoming")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> agenda.list(1L, 9L, "upcoming"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        assertThatThrownBy(() -> agenda.list(1L, 1L, "invalid")).isInstanceOf(ApiException.class);
    }

    @Test
    void availabilityOmitsPastDaysOverlappingSlotsAndSupportsExcludingSelf() {
        when(reservations.findByStatusInAndStartAtLessThanAndEndAtGreaterThan(anySet(), any(), any()))
                .thenReturn(List.of(future));

        assertThat(agenda.availability(2L, 20L, TODAY, null).getTimes()).containsExactly("11:00", "14:00", "17:00");
        assertThat(agenda.availability(2L, 20L, TODAY, 3L).getTimes()).containsExactly("08:00", "11:00", "14:00", "17:00");
        assertThat(agenda.availability(2L, null, TODAY.minusDays(2), null).getTimes()).isEmpty();
        assertThat(agenda.availability(2L, null, TODAY.plusDays(6), null).getTimes()).isEmpty();
        assertThatThrownBy(() -> agenda.availability(2L, 999L, TODAY, null)).isInstanceOf(ApiException.class)
                .hasMessage("Service option not found.");
        manicure.setActive(false);
        assertThatThrownBy(() -> agenda.availability(2L, null, TODAY, null)).isInstanceOf(CatalogServiceNotFoundException.class)
                .hasMessage("Active service not found.");
    }

    @Test
    void createsAfterAcquiringTheCalendarLockAndKeepsContractedPrice() {
        when(reservations.save(any(Appointment.class))).thenAnswer(call -> call.getArgument(0));
        var result = agenda.create(1L, new AppointmentRequest(null, 2L, 20L, TODAY, firstSlot));

        assertThat(result.getStatusCode()).isEqualTo(SCHEDULED);
        assertThat(result.getStatus()).isEqualTo("Agendado");
        assertThat(result.getServiceId()).isEqualTo(2L);
        assertThat(result.getPrice()).isEqualTo(PRICE);
        var order = inOrder(calendar, catalog, reservations);
        order.verify(calendar).lockCalendar();
        order.verify(catalog).lockById(2L);
        order.verify(reservations).save(any(Appointment.class));
    }

    @Test
    void rejectsOverlappingMismatchedUserAndInvalidReservations() {
        when(reservations.findByStatusInAndStartAtLessThanAndEndAtGreaterThan(anySet(), any(), any()))
                .thenReturn(List.of(future));
        assertThatThrownBy(() -> agenda.create(null, new AppointmentRequest(null, 2L, null, TODAY, firstSlot)))
                .isInstanceOfSatisfying(ApiException.class, error -> assertThat(error.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThatThrownBy(() -> agenda.create(1L, new AppointmentRequest(2L, 2L, null, TODAY, firstSlot)))
                .isInstanceOfSatisfying(ApiException.class, error -> assertThat(error.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        assertThatThrownBy(() -> agenda.create(1L, new AppointmentRequest(1L, 2L, null, TODAY, firstSlot)))
                .isInstanceOfSatisfying(AppointmentConflictException.class, error -> assertThat(error.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        assertThatThrownBy(() -> agenda.create(1L, new AppointmentRequest(1L, 2L, null, TODAY, LocalTime.NOON)))
                .isInstanceOf(ApiException.class).hasMessageContaining("Monday through Saturday");
        assertThatThrownBy(() -> agenda.create(1L, new AppointmentRequest(1L, 2L, null, TODAY.minusDays(2), firstSlot)))
                .isInstanceOf(ApiException.class).hasMessageContaining("in the future");
        assertThatThrownBy(() -> agenda.create(1L, new AppointmentRequest(1L, 999L, null, TODAY, firstSlot)))
                .isInstanceOf(CatalogServiceNotFoundException.class).hasMessage("Active service not found.");
        verify(reservations, never()).save(any());
    }

    @Test
    void reschedulesOnlyToAvailableSlotsKeepingOriginalPriceOrUsingNewOption() {
        var otherBooking = appointment(99, account(5, UserRole.CLIENT), manicure, TODAY.atTime(14, 0));
        when(reservations.findByStatusInAndStartAtLessThanAndEndAtGreaterThan(anySet(), any(), any()))
                .thenReturn(List.of(future, otherBooking));

        assertThatThrownBy(() -> agenda.reschedule(1L, 3L, new RescheduleRequest(null, null, TODAY, LocalTime.of(10, 30))))
                .isInstanceOf(ApiException.class).hasMessageContaining("Monday through Saturday");
        assertThatThrownBy(() -> agenda.reschedule(1L, 3L, new RescheduleRequest(null, null, TODAY, LocalTime.of(14, 0))))
                .isInstanceOf(AppointmentConflictException.class);

        when(reservations.findByStatusInAndStartAtLessThanAndEndAtGreaterThan(anySet(), any(), any()))
                .thenReturn(List.of(future));
        var unchanged = agenda.reschedule(1L, 3L, new RescheduleRequest(null, null, TODAY, firstSlot));
        assertThat(unchanged.getPrice()).isEqualTo(PRICE);

        var other = service(6, 90);
        other.getOptions().getFirst().setType("MANUTENCAO");
        other.getOptions().getFirst().setPrice(new BigDecimal("80.00"));
        when(catalog.lockById(6L)).thenReturn(Optional.of(other));

        var changed = agenda.reschedule(1L, 3L, new RescheduleRequest(6L, 60L, TODAY, LocalTime.of(11, 0)));
        assertThat(changed.getServiceId()).isEqualTo(6L);
        assertThat(changed.getTime()).isEqualTo("11:00");
        assertThat(changed.getPrice()).isEqualByComparingTo("80.00");
        assertThat(future.getEndAt()).isEqualTo(TODAY.atTime(12, 30));
    }

    @Test
    void cancelsIdempotentlyAndRejectsChangesToPastOrUnownedReservations() {
        assertThat(agenda.cancel(1L, 3L).getStatusCode()).isEqualTo(CANCELLED);
        assertThat(agenda.cancel(1L, 3L).getStatusCode()).isEqualTo(CANCELLED);
        assertThatThrownBy(() -> agenda.reschedule(1L, 3L, new RescheduleRequest(null, null, TODAY, firstSlot)))
                .isInstanceOf(ApiException.class).hasMessageContaining("open future");
        assertThatThrownBy(() -> agenda.cancel(1L, 4L))
                .isInstanceOf(ApiException.class).hasMessageContaining("open future");
        assertThatThrownBy(() -> agenda.cancel(2L, 3L))
                .isInstanceOf(AppointmentNotFoundException.class).hasMessage("Appointment not found.");
        assertThatThrownBy(() -> agenda.cancel(1L, 999L))
                .isInstanceOf(AppointmentNotFoundException.class).hasMessage("Appointment not found.");
        verifyNoInteractions(revenues);
    }

    @Test
    void createsRevenueOnceAndRejectsChangingTheFinancialValue() {
        var finalValue = new BigDecimal("91.37");
        var request = new AppointmentStatusRequest(COMPLETED, finalValue);
        var response = agenda.changeStatus(9L, 4L, request);

        assertThat(response.getStatusCode()).isEqualTo(COMPLETED);
        var captured = org.mockito.ArgumentCaptor.forClass(Revenue.class);
        verify(revenues).save(captured.capture());
        Revenue recorded = captured.getValue();
        assertThat(recorded.getAppointment()).isSameAs(past);
        assertThat(recorded.getFinalValue()).isEqualTo(finalValue);
        assertThat(recorded.getCompletedAt()).isEqualTo(NOW);

        when(revenues.findByAppointmentId(4L)).thenReturn(Optional.of(recorded));
        assertThat(agenda.changeStatus(9L, 4L, request).getStatusCode()).isEqualTo(COMPLETED);
        assertThatThrownBy(() -> agenda.changeStatus(9L, 4L, new AppointmentStatusRequest(COMPLETED, PRICE)))
                .isInstanceOf(ApiException.class).hasMessage("An existing revenue cannot be changed.");
        assertThatThrownBy(() -> agenda.changeStatus(9L, 4L, new AppointmentStatusRequest(CANCELLED, null)))
                .isInstanceOf(ApiException.class).hasMessage("A closed appointment cannot change status.");
        verify(revenues, times(1)).save(any(Revenue.class));
    }

    @Test
    void validatesAdministrativeTransitionsAndDoesNotGenerateRevenueForAbsence() {
        assertThatThrownBy(() -> agenda.changeStatus(9L, 4L, new AppointmentStatusRequest(COMPLETED, null)))
                .isInstanceOf(ApiException.class).hasMessageContaining("Final value is required");
        assertThatThrownBy(() -> agenda.changeStatus(9L, 4L, new AppointmentStatusRequest(NO_SHOW, PRICE)))
                .isInstanceOf(ApiException.class).hasMessageContaining("only accepted when completing");
        assertThatThrownBy(() -> agenda.changeStatus(9L, 3L, new AppointmentStatusRequest(NO_SHOW, null)))
                .isInstanceOf(ApiException.class).hasMessage("The appointment has not started yet.");
        assertThat(agenda.changeStatus(9L, 3L, new AppointmentStatusRequest(CONFIRMED, null)).getStatusCode())
                .isEqualTo(CONFIRMED);
        assertThat(agenda.changeStatus(9L, 3L, new AppointmentStatusRequest(CONFIRMED, null)).getStatusCode())
                .isEqualTo(CONFIRMED);
        assertThat(agenda.changeStatus(9L, 4L, new AppointmentStatusRequest(NO_SHOW, null)).getStatusCode())
                .isEqualTo(NO_SHOW);
        verifyNoInteractions(revenues);
    }

    @Test
    void failsWhenCalendarOrCompletedRevenueIsMissing() {
        past.setStatus(COMPLETED);
        assertThatThrownBy(() -> agenda.changeStatus(9L, 4L, new AppointmentStatusRequest(COMPLETED, PRICE)))
                .isInstanceOf(IllegalStateException.class).hasMessage("Completed appointment has no revenue.");
        when(calendar.lockCalendar()).thenReturn(Optional.empty());
        assertThatThrownBy(() -> agenda.cancel(1L, 3L))
                .isInstanceOf(IllegalStateException.class).hasMessage("Calendar lock is not initialized.");
    }
}
