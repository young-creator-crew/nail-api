package school.sptech.nail_api.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Registra o valor final e a data de conclusão de um atendimento. */
@Entity
@Table(name = "revenues")
public class Revenue {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    /** A chave única garante que uma reserva concluída gere somente uma receita. */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false, unique = true)
    private Appointment appointment;
    /** Nome do serviço já registrado na reserva, preservado no demonstrativo. */
    @Column(nullable = false, length = 100)
    private String serviceName;
    /** Data e hora usadas como referência dos filtros do financeiro. */
    @Column(nullable = false)
    private LocalDateTime completedAt;
    /** Total informado na conclusão, com precisão de centavos. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal finalValue;

    protected Revenue() {}

    /** Registra os dados finais do atendimento no mesmo momento da conclusão. */
    public Revenue(Appointment appointment, LocalDateTime completedAt, BigDecimal finalValue) {
        this.appointment = appointment;
        this.serviceName = appointment.getServiceName();
        this.completedAt = completedAt;
        this.finalValue = finalValue;
    }

    public Long getId() { return id; }
    public Appointment getAppointment() { return appointment; }
    public String getServiceName() { return serviceName; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public BigDecimal getFinalValue() { return finalValue; }
}
