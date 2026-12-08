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

    protected ServicePhoto() {}

    public ServicePhoto(NailService service) { this.service = service; }

    public void update(String contentType, byte[] content) {
        this.contentType = contentType;
        this.content = content;
    }

    public String getContentType() { return contentType; }
    public byte[] getContent() { return content; }
}
