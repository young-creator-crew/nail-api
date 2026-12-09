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
    /** Chave do objeto armazenado no bucket OCI Object Storage. */
    @Column(name = "photo_object_key", length = 255)
    private String photoObjectKey;
    /** URL pública da imagem no bucket para renderização direta no frontend. */
    @Column(name = "photo_url", length = 1000)
    private String photoUrl;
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
            String photoObjectKey,
            String photoUrl,
            List<ServiceOption> options) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.active = active;
        this.photoObjectKey = photoObjectKey;
        this.photoUrl = photoUrl;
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

    public String getPhotoObjectKey() { return photoObjectKey; }

    public void setPhotoObjectKey(String photoObjectKey) { this.photoObjectKey = photoObjectKey; }

    public String getPhotoUrl() { return photoUrl; }

    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }

    public List<ServiceOption> getOptions() { return List.copyOf(options); }

    /** Atualiza a coleção no lugar para preservar o rastreamento de órfãos pelo JPA. */
    public void setOptions(List<ServiceOption> options) {
        List<ServiceOption> updated = List.copyOf(options);
        this.options.clear();
        this.options.addAll(updated);
    }
}
