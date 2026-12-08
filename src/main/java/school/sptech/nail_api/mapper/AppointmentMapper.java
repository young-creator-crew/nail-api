package school.sptech.nail_api.mapper;

import school.sptech.nail_api.dto.appointment.AppointmentResponse;
import school.sptech.nail_api.entity.Appointment;
import java.time.format.DateTimeFormatter;

/** Publica data e hora separadas e preserva o rótulo esperado pela agenda. */
public final class AppointmentMapper {
    private AppointmentMapper() {}

    /** Formato compartilhado pela reserva e pela consulta de disponibilidade. */
    public static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    /** Converte vínculos, horário e estado da reserva para os campos da resposta. */
    public static AppointmentResponse toResponse(Appointment appointment) {
        return new AppointmentResponse(appointment.getId(), appointment.getClient().getId(),
                appointment.getClient().getName(), appointment.getService().getId(),
                appointment.getServiceName(), appointment.getStartAt().toLocalDate(),
                appointment.getStartAt().format(TIME_FORMAT), appointment.getPrice(),
                appointment.getStatus().getLabel(), appointment.getStatus());
    }
}
