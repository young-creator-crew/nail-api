package school.sptech.nail_api.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Reserva um intervalo na agenda e preserva nome e preço contratados. */
@Entity
@Table(name = "appointments")
public class Appointment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    /** Conta vinculada à reserva, preservada inclusive após desativação. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount client;
    /** Serviço de origem, usado para manter o vínculo com o catálogo. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private NailService service;
    /** Início local do atendimento, escolhido entre os horários fixos. */
    @Column(nullable = false)
    private LocalDateTime startAt;
    /** Término estimado usado para verificar sobreposição com outras reservas. */
    @Column(nullable = false)
    private LocalDateTime endAt;
    /** Momento do cadastro da reserva, usado no painel administrativo. */
    @Column(nullable = false)
    private LocalDateTime createdAt;
    /** Momento do cancelamento, preenchido somente nesse estado. */
    private LocalDateTime cancelledAt;
    /** Nome do serviço guardado para preservar o histórico após edições no catálogo. */
    @Column(nullable = false, length = 100)
    private String serviceName;
    /** Preço contratado no agendamento, independente do valor final da receita. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;
    /** Situação atual, usada para decidir se o intervalo continua ocupado. */
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "appointment_state", nullable = false, length = 16)
    private AppointmentStatus status = AppointmentStatus.SCHEDULED;

    /** Construtor usado na hidratação do JPA. */
    protected Appointment() {}

    /** Inicializa todos os atributos mapeados da entidade. */
    public Appointment(
            Long id,
            UserAccount client,
            NailService service,
            LocalDateTime startAt,
            LocalDateTime endAt,
            LocalDateTime createdAt,
            LocalDateTime cancelledAt,
            String serviceName,
            BigDecimal price,
            AppointmentStatus status) {
        this.id = id;
        this.client = client;
        this.service = service;
        this.startAt = startAt;
        this.endAt = endAt;
        this.createdAt = createdAt;
        this.cancelledAt = cancelledAt;
        this.serviceName = serviceName;
        this.price = price;
        this.status = status;
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public UserAccount getClient() { return client; }

    public void setClient(UserAccount client) { this.client = client; }

    public NailService getService() { return service; }

    public void setService(NailService service) { this.service = service; }

    public LocalDateTime getStartAt() { return startAt; }

    public void setStartAt(LocalDateTime startAt) { this.startAt = startAt; }

    public LocalDateTime getEndAt() { return endAt; }

    public void setEndAt(LocalDateTime endAt) { this.endAt = endAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getCancelledAt() { return cancelledAt; }

    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }

    public String getServiceName() { return serviceName; }

    public void setServiceName(String serviceName) { this.serviceName = serviceName; }

    public BigDecimal getPrice() { return price; }

    public void setPrice(BigDecimal price) { this.price = price; }

    public AppointmentStatus getStatus() { return status; }

    public void setStatus(AppointmentStatus status) { this.status = status; }
}
