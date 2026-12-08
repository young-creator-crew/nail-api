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

    /** Construtor usado na hidratação do JPA. */
    protected ServiceOption() {}

    /** Inicializa todos os atributos mapeados da entidade. */
    public ServiceOption(
            Long id,
            NailService service,
            String type,
            BigDecimal price,
            int durationMinutes,
            int displayOrder) {
        this.id = id;
        this.service = service;
        this.type = type;
        this.price = price;
        this.durationMinutes = durationMinutes;
        this.displayOrder = displayOrder;
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public NailService getService() { return service; }

    public void setService(NailService service) { this.service = service; }

    public String getType() { return type; }

    public void setType(String type) { this.type = type; }

    public BigDecimal getPrice() { return price; }

    public void setPrice(BigDecimal price) { this.price = price; }

    public int getDurationMinutes() { return durationMinutes; }

    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }

    public int getDisplayOrder() { return displayOrder; }

    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
