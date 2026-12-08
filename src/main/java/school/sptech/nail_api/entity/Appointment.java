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

    protected Appointment() {}

    public Appointment(UserAccount client, LocalDateTime createdAt) {
        this.client = client;
        this.createdAt = createdAt;
    }

    /** Registra o serviço e copia os dados que devem permanecer no histórico. */
    public void selectService(NailService service, ServiceOption option) {
        this.service = service;
        this.serviceName = service.getName();
        this.price = option.getPrice();
    }

    /** Aplica o intervalo previamente validado pela agenda. */
    public void schedule(LocalDateTime startAt, LocalDateTime endAt) {
        this.startAt = startAt;
        this.endAt = endAt;
    }

    /** Atualiza o estado e registra quando ocorreu um eventual cancelamento. */
    public void changeStatus(AppointmentStatus status, LocalDateTime now) {
        this.status = status;
        this.cancelledAt = status == AppointmentStatus.CANCELLED ? now : null;
    }

    public Long getId() { return id; }
    public UserAccount getClient() { return client; }
    public NailService getService() { return service; }
    public LocalDateTime getStartAt() { return startAt; }
    public LocalDateTime getEndAt() { return endAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getServiceName() { return serviceName; }
    public BigDecimal getPrice() { return price; }
    public AppointmentStatus getStatus() { return status; }
}
