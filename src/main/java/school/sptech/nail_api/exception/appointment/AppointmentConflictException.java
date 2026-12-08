package school.sptech.nail_api.exception.appointment;

import org.springframework.http.HttpStatus;
import school.sptech.nail_api.exception.ApiException;

/** O horário ou estado atual da reserva impede a operação. */
public final class AppointmentConflictException extends ApiException {
    public AppointmentConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
