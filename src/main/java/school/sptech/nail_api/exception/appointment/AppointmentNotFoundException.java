package school.sptech.nail_api.exception.appointment;

import org.springframework.http.HttpStatus;
import school.sptech.nail_api.exception.ApiException;

/** A reserva não existe ou não pertence à conta informada. */
public final class AppointmentNotFoundException extends ApiException {
    public AppointmentNotFoundException() {
        super(HttpStatus.NOT_FOUND, "Appointment not found.");
    }
}
