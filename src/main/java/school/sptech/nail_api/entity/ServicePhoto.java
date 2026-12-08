package school.sptech.nail_api.entity;

import jakarta.persistence.*;

/** Mantém a imagem separada para que listagens do catálogo não consultem o binário. */
@Entity
@Table(name = "service_photos")
public class ServicePhoto {
    @Id
    private Long serviceId;
    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id")
    private NailService service;
    @Column(nullable = false, length = 32)
    private String contentType;
    @Lob @Column(name = "image_data", nullable = false, columnDefinition = "MEDIUMBLOB")
    private byte[] content;

    /** Construtor usado na hidratação do JPA. */
    protected ServicePhoto() {}

    /** Inicializa todos os atributos mapeados da entidade. */
    public ServicePhoto(Long serviceId, NailService service, String contentType, byte[] content) {
        this.serviceId = serviceId;
        this.service = service;
        this.contentType = contentType;
        this.content = content;
    }

    public Long getServiceId() { return serviceId; }

    public void setServiceId(Long serviceId) { this.serviceId = serviceId; }

    public NailService getService() { return service; }

    public void setService(NailService service) { this.service = service; }

    public String getContentType() { return contentType; }

    public void setContentType(String contentType) { this.contentType = contentType; }

    public byte[] getContent() { return content; }

    public void setContent(byte[] content) { this.content = content; }
}
