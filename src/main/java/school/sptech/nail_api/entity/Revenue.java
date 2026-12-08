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

    /** Construtor usado na hidratação do JPA. */
    protected Revenue() {}

    /** Inicializa todos os atributos mapeados da entidade. */
    public Revenue(
            Long id,
            Appointment appointment,
            String serviceName,
            LocalDateTime completedAt,
            BigDecimal finalValue) {
        this.id = id;
        this.appointment = appointment;
        this.serviceName = serviceName;
        this.completedAt = completedAt;
        this.finalValue = finalValue;
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public Appointment getAppointment() { return appointment; }

    public void setAppointment(Appointment appointment) { this.appointment = appointment; }

    public String getServiceName() { return serviceName; }

    public void setServiceName(String serviceName) { this.serviceName = serviceName; }

    public LocalDateTime getCompletedAt() { return completedAt; }

    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public BigDecimal getFinalValue() { return finalValue; }

    public void setFinalValue(BigDecimal finalValue) { this.finalValue = finalValue; }
}
