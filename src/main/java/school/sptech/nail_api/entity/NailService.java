package school.sptech.nail_api.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

/** Representa um serviço do catálogo e suas opções em ordem de apresentação. */
@Entity
@Table(name = "nail_services")
public class NailService {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "service_name", nullable = false, length = 100)
    private String name;
    @Column(name = "service_description", nullable = false, length = 500)
    private String description;
    /** Controla a exibição pública e a aceitação de novas reservas. */
    @Column(name = "is_active", nullable = false)
    private boolean active = true;
    /** Permite gerar o link da imagem sem ler seu conteúdo binário. */
    @Column(nullable = false)
    private boolean hasPhoto;
    /** Modalidades em ordem de exibição. As removidas deixam de compor o catálogo. */
    @OneToMany(mappedBy = "service", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder")
    private List<ServiceOption> options = new ArrayList<>();

    /** Construtor usado na hidratação do JPA. */
    public NailService() {}

    /** Inicializa todos os atributos mapeados da entidade. */
    public NailService(
            Long id,
            String name,
            String description,
            boolean active,
            boolean hasPhoto,
            List<ServiceOption> options) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.active = active;
        this.hasPhoto = hasPhoto;
        this.options.addAll(options);
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }

    public void setDescription(String description) { this.description = description; }

    public boolean isActive() { return active; }

    public void setActive(boolean active) { this.active = active; }

    public boolean getHasPhoto() { return hasPhoto; }

    public void setHasPhoto(boolean hasPhoto) { this.hasPhoto = hasPhoto; }

    public List<ServiceOption> getOptions() { return List.copyOf(options); }

    /** Atualiza a coleção no lugar para preservar o rastreamento de órfãos pelo JPA. */
    public void setOptions(List<ServiceOption> options) {
        List<ServiceOption> updated = List.copyOf(options);
        this.options.clear();
        this.options.addAll(updated);
    }
}
