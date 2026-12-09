package school.sptech.nail_api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import school.sptech.nail_api.dto.appointment.*;
import school.sptech.nail_api.dto.auth.LoginRequest;
import school.sptech.nail_api.dto.finance.*;
import school.sptech.nail_api.dto.service.*;
import school.sptech.nail_api.dto.user.*;
import school.sptech.nail_api.entity.AppointmentStatus;
import school.sptech.nail_api.service.*;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static school.sptech.nail_api.support.TestEntities.*;

/** Verifica cada método HTTP sem inicializar o Spring ou o banco. */
class ControllersTest {
    @Test
    void authMethodsReturnUserProfileOnRegisterAndLogin() {
        var authService = mock(AuthService.class);
        var controller = new AuthController(authService);
        var register = new RegisterRequest("Maria", "maria@example.test", "Senha123!", "+5511999990000");
        var login = new LoginRequest("maria@example.test", "Senha123!");
        var profile = new UserResponse(2L, "Maria", "maria@example.test", "+5511999990000", "CLIENTE");
        when(authService.register(register)).thenReturn(profile);
        when(authService.login(login)).thenReturn(profile);

        var created = controller.register(register);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody()).isSameAs(profile);
        assertThat(controller.login(login).getBody()).isSameAs(profile);
    }

    @Test
    void userMethodsUseHeaderIdAndReturnTheirResponseDto() {
        var users = mock(UserService.class);
        var controller = new UserController(users);
        var update = new ProfileUpdateRequest("Maria Silva", null, null);
        var profile = new UserResponse(2L, "Maria", "maria@example.test", "+5511999990000", "CLIENTE");
        when(users.profile(2L)).thenReturn(profile);
        when(users.update(2L, update)).thenReturn(profile);

        assertThat(controller.get(2L).getBody()).isSameAs(profile);
        assertThat(controller.update(2L, update).getBody()).isSameAs(profile);
        var removed = controller.deactivate(2L);
        assertThat(removed.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(removed.getBody()).isNull();
        verify(users).deactivate(2L);
    }

    @Test
    void catalogMethodsReturnDtosIncludingThePhotoUrlDto() {
        var catalog = mock(CatalogService.class);
        var controller = new CatalogController(catalog);
        String url = "https://objectstorage.sa-saopaulo-1.oraclecloud.com/n/ns/b/bucket/o/services/2/img.png";
        var service = new ServiceResponse(2L, "Manicure", "Detalhes", url, true, List.of(), List.of());
        var request = new ServiceRequest("Manicure", "Detalhes", List.of(), List.of());
        var file = new MockMultipartFile("foto", new byte[]{1});
        var photo = new ServicePhotoResponse(url);
        when(catalog.listActive()).thenReturn(List.of(service));
        when(catalog.listAll(9L)).thenReturn(List.of(service));
        when(catalog.get(2L, null)).thenReturn(service);
        when(catalog.getPhoto(2L, null)).thenReturn(photo);
        when(catalog.create(9L, request, file)).thenReturn(service);
        when(catalog.update(9L, 2L, request, null)).thenReturn(service);

        assertThat(controller.listActive().getBody()).containsExactly(service);
        assertThat(controller.listAll(9L).getBody()).containsExactly(service);
        assertThat(controller.get(2L, null).getBody()).isSameAs(service);
        assertThat(controller.photo(2L, null).getBody()).isSameAs(photo);
        var created = controller.create(9L, request, file);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody()).isSameAs(service);
        assertThat(controller.update(9L, 2L, request, null).getBody()).isSameAs(service);
        assertThat(controller.deactivate(9L, 2L).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(catalog).deactivate(9L, 2L);
    }

    @Test
    void appointmentMethodsPassValuesAndKeepTheAppointmentContract() {
        var appointments = mock(AppointmentService.class);
        var controller = new AppointmentController(appointments);
        var createdRequest = new AppointmentRequest(2L, 2L, null, TODAY, LocalTime.of(8, 0));
        var reschedule = new RescheduleRequest(null, null, TODAY, LocalTime.of(11, 0));
        var change = new AppointmentStatusRequest(AppointmentStatus.COMPLETED, PRICE);
        var response = new AppointmentResponse(3L, 2L, "Maria", 2L, "Manicure", TODAY, "08:00",
                PRICE, "Agendado", AppointmentStatus.SCHEDULED);
        var free = new AvailabilityResponse(List.of("08:00"));
        when(appointments.list(2L, null, "upcoming")).thenReturn(List.of(response));
        when(appointments.availability(2L, 20L, TODAY, 3L)).thenReturn(free);
        when(appointments.create(2L, createdRequest)).thenReturn(response);
        when(appointments.reschedule(2L, 3L, reschedule)).thenReturn(response);
        when(appointments.cancel(2L, 3L)).thenReturn(response);
        when(appointments.changeStatus(9L, 3L, change)).thenReturn(response);

        assertThat(controller.list(2L, null, "upcoming").getBody()).containsExactly(response);
        assertThat(controller.availability(2L, 20L, TODAY, 3L).getBody()).isSameAs(free);
        var created = controller.create(2L, createdRequest);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody()).isSameAs(response);
        assertThat(controller.reschedule(2L, 3L, reschedule).getBody()).isSameAs(response);
        assertThat(controller.cancel(2L, 3L).getBody()).isSameAs(response);
        assertThat(controller.changeStatus(9L, 3L, change).getBody()).isSameAs(response);
    }

    @Test
    void financialAndDashboardMethodsReturnTheCorrespondingDtos() {
        var finance = mock(FinanceService.class);
        var revenue = new RevenueResponse(3L, 7L, "Manicure", NOW, PRICE);
        var summary = new FinanceSummaryResponse(5, 2030, PRICE, 1);
        var kpis = new DashboardResponse.Kpis(1, 1, PRICE, 0, 0, BigDecimal.ZERO.setScale(2), PRICE);
        var dashboard = new DashboardResponse("Admin", TODAY, TODAY, kpis, List.of());
        when(finance.list(9L, 5, 2030)).thenReturn(List.of(revenue));
        when(finance.summary(9L, 5, 2030)).thenReturn(summary);
        when(finance.dashboard(9L, TODAY, TODAY)).thenReturn(dashboard);

        var controller = new FinanceController(finance);
        assertThat(controller.list(9L, 5, 2030).getBody()).containsExactly(revenue);
        assertThat(controller.summary(9L, 5, 2030).getBody()).isSameAs(summary);
        assertThat(new DashboardController(finance).get(9L, TODAY, TODAY).getBody()).isSameAs(dashboard);
    }
}
