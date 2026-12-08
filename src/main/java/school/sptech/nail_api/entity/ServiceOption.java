package school.sptech.nail_api.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** Guarda o valor e a duração de uma modalidade do serviço. */
@Entity
@Table(name = "service_options")
public class ServiceOption {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    /** Serviço ao qual a modalidade pertence. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private NailService service;
    /** Código de modalidade exibido no catálogo. */
    @Column(name = "option_kind", nullable = false, length = 20)
    private String type;
    /** Valor em reais usado como preço contratado ao reservar. */
    @Column(precision = 10, scale = 2, nullable = false)
    private BigDecimal price;
    /** Tamanho do intervalo bloqueado na agenda ao selecionar a opção. */
    @Column(nullable = false)
    private int durationMinutes;
    /** Posição da modalidade na lista, a partir de zero. */
    @Column(nullable = false)
    private int displayOrder;

    protected ServiceOption() {}

    public ServiceOption(NailService service) { this.service = service; }

    /** Substitui os dados comerciais da modalidade preservando o ID. */
    public void update(String type, BigDecimal price, int durationMinutes) {
        this.type = type;
        this.price = price;
        this.durationMinutes = durationMinutes;
    }

    public Long getId() { return id; }
    public String getType() { return type; }
    public BigDecimal getPrice() { return price; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
