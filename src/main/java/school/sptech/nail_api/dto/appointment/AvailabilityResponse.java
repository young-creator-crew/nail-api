package school.sptech.nail_api.dto.appointment;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;

/** Transporta os horários livres e os serializa como a lista esperada pelo frontend. */
public final class AvailabilityResponse {
    private final List<String> times;

    public AvailabilityResponse(List<String> times) {
        this.times = times;
    }

    @JsonValue
    public List<String> getTimes() {
        return times;
    }
}
