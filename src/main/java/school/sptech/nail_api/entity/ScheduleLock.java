package school.sptech.nail_api.entity;

import jakarta.persistence.*;

/** Fila transacional da agenda compartilhada, representada por uma linha fixa. */
@Entity
@Table(name = "schedule_lock")
public class ScheduleLock {
    @Id
    private Integer id;

    /** Construtor usado na hidratação do JPA. */
    protected ScheduleLock() {}

    /** Inicializa todos os atributos mapeados da entidade. */
    public ScheduleLock(Integer id) {
        this.id = id;
    }

    public Integer getId() { return id; }

    public void setId(Integer id) { this.id = id; }
}
