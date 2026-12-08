package school.sptech.nail_api.support;

import org.springframework.test.util.ReflectionTestUtils;
import school.sptech.nail_api.entity.*;

import java.math.BigDecimal;
import java.time.*;

/** Fornece entidades com identificadores simulados para testes sem JPA. */
public final class TestEntities {
    public static final Clock CLOCK = Clock.fixed(Instant.parse("2030-05-06T07:00:00Z"), ZoneOffset.UTC);
    public static final LocalDate TODAY = LocalDate.now(CLOCK);
    public static final LocalDateTime NOW = LocalDateTime.now(CLOCK);
    public static final BigDecimal PRICE = new BigDecimal("150.00");

    private TestEntities() {}

    public static UserAccount account(long id, UserRole role) {
        var user = new UserAccount("User " + id, "user" + id + "@example.test", null, role);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    public static NailService service(long id, int duration) {
        var service = new NailService();
        ReflectionTestUtils.setField(service, "id", id);
        service.updateDetails("Manicure", "Descrição");
        var option = new ServiceOption(service);
        ReflectionTestUtils.setField(option, "id", id * 10);
        option.update("APLICACAO", PRICE, duration);
        service.replaceOptions(java.util.List.of(option));
        return service;
    }

    public static Appointment appointment(long id, UserAccount user, NailService service, LocalDateTime start) {
        var appointment = new Appointment(user, NOW.minusHours(2));
        ReflectionTestUtils.setField(appointment, "id", id);
        ServiceOption option = service.getOptions().getFirst();
        appointment.selectService(service, option);
        appointment.schedule(start, start.plusMinutes(option.getDurationMinutes()));
        return appointment;
    }
}
