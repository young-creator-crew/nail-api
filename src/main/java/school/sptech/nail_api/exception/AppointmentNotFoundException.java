package school.sptech.nail_api.exception;

import org.springframework.http.HttpStatus;

/** A reserva não existe ou não pertence à conta informada. */
public final class AppointmentNotFoundException extends ApiException {
    public AppointmentNotFoundException() {
        super(HttpStatus.NOT_FOUND, "Appointment not found.");
    }
}
