package school.sptech.nail_api.support;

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
        return new UserAccount(id, "User " + id, "user" + id + "@example.test", "+55119000000" + String.format("%02d", id),
                "$2a$10$hashedpassword", role, true);
    }

    public static NailService service(long id, int duration) {
        var service = new NailService(id, "Manicure", "Descrição", true, null, null, java.util.List.of());
        service.setOptions(java.util.List.of(new ServiceOption(id * 10, service, "APLICACAO", PRICE, duration, 0)));
        return service;
    }

    public static Appointment appointment(long id, UserAccount user, NailService service, LocalDateTime start) {
        ServiceOption option = service.getOptions().getFirst();
        return new Appointment(id, user, service, start, start.plusMinutes(option.getDurationMinutes()),
                NOW.minusHours(2), null, service.getName(), option.getPrice(), AppointmentStatus.SCHEDULED);
    }
}
