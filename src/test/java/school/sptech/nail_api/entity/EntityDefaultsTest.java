package school.sptech.nail_api.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Confere os estados padrão das entidades instanciáveis pelo JPA. */
class EntityDefaultsTest {
    @Test
    void preservesTheDefaultStatesUsedByJpa() {
        assertThat(new Appointment().getStatus()).isEqualTo(AppointmentStatus.SCHEDULED);
        assertThat(new UserAccount().isActive()).isTrue();
        assertThat(new Revenue().getId()).isNull();
        assertThat(new NailService().isActive()).isTrue();
        assertThat(new NailService().getPhotoUrl()).isNull();
        assertThat(new ServiceOption().getId()).isNull();
    }
}
