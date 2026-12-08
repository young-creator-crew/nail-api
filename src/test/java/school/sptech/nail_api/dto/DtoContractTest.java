package school.sptech.nail_api.dto;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import school.sptech.nail_api.dto.appointment.*;
import school.sptech.nail_api.dto.finance.RevenueResponse;
import school.sptech.nail_api.dto.service.*;
import school.sptech.nail_api.dto.user.UserResponse;
import school.sptech.nail_api.entity.AppointmentStatus;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static school.sptech.nail_api.support.TestEntities.*;

/** Confere os nomes, formatos e validações dos DTOs serializados. */
class DtoContractTest {
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void deserializesTheAppointmentRequestAndPreservesTheAvailabilityArray() {
        var body = """
                {"userId":15,"serviceId":21,"optionId":33,"date":"2030-05-06","time":"08:00"}
                """;
        var request = json.readValue(body, AppointmentRequest.class);
        assertThat(request.getUserId()).isEqualTo(15L);
        assertThat(request.getServiceId()).isEqualTo(21L);
        assertThat(request.getOptionId()).isEqualTo(33L);
        assertThat(request.getDate()).isEqualTo(TODAY);
        assertThat(request.getTime()).isEqualTo(LocalTime.of(8, 0));

        assertThat(json.writeValueAsString(new AvailabilityResponse(List.of("08:00"))))
                .isEqualTo("[\"08:00\"]");
    }

    @Test
    void deserializesNestedOptionsAndKeepsTheirValidationConstraints() {
        var body = """
                {
                  "serviceName":"Manicure",
                  "serviceDescription":"Detalhes",
                  "options":[{"price":-1,"durationMinutes":0}],
                  "addons":[{}]
                }
                """;
        ServiceRequest request = json.readValue(body, ServiceRequest.class);
        assertThat(request.getAddons()).hasSize(1);
        assertThat(request.getOptions().getFirst().getPrice()).isEqualByComparingTo("-1");
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var violations = factory.getValidator().validate(request);
            assertThat(violations).extracting(violation -> violation.getPropertyPath().toString())
                    .containsExactlyInAnyOrder("options[0].price", "options[0].durationMinutes", "addons");
        }
    }

    @Test
    void keepsExistingJsonFieldNamesAndDomainStatusValues() {
        var profile = new UserResponse(1L, "Maria", "maria@example.test", null, "CLIENTE");
        assertThat(json.valueToTree(profile).get("userType").asString()).isEqualTo("CLIENTE");
        var revenue = new RevenueResponse(4L, 2L, "Manicure", NOW, PRICE);
        assertThat(json.valueToTree(revenue).get("id").asLong()).isEqualTo(4L);
        var catalog = new ServiceResponse(3L, "Manicure", "Detalhes", null, true, List.of(), List.of());
        assertThat(json.valueToTree(catalog).get("active").asBoolean()).isTrue();
        var status = json.readValue("{\"status\":\"CONFIRMED\"}", AppointmentStatusRequest.class);
        assertThat(status.getStatus()).isEqualTo(AppointmentStatus.CONFIRMED);
    }
}
