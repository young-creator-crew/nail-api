package school.sptech.nail_api.entity;

import jakarta.persistence.*;

/** Fila transacional da agenda compartilhada, representada por uma linha fixa. */
@Entity
@Table(name = "schedule_lock")
public class ScheduleLock {
    @Id
    private Integer id;
}
