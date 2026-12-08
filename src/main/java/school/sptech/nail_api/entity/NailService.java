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

    /** Atualiza os dados de apresentação do serviço. */
    public void updateDetails(String name, String description) {
        this.name = name;
        this.description = description;
    }

    /** Aplica a lista e a ordem de modalidades recebidas pelo serviço de catálogo. */
    public void replaceOptions(List<ServiceOption> updated) {
        options.clear();
        options.addAll(updated);
    }

    public void deactivate() { active = false; }
    public void markPhotoPresent() { hasPhoto = true; }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public boolean isActive() { return active; }
    public boolean hasPhoto() { return hasPhoto; }
    public List<ServiceOption> getOptions() { return List.copyOf(options); }
}
