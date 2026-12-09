package school.sptech.nail_api.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Armazena os dados cadastrais e o tipo de perfil do usuário. */
@Entity
@Table(name = "users")
public class UserAccount {
    /** Identificador gerado pelo banco e referenciado nos agendamentos. */
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nome de exibição na agenda e no perfil. */
    @Column(name = "account_name", nullable = false, length = 100)
    private String name;

    /** Endereço de contato, normalizado e exclusivo. */
    @Column(nullable = false, unique = true)
    private String email;

    /** Número de contato, exclusivo quando informado. */
    @Column(unique = true, length = 20)
    private String phone;

    /** Hash BCrypt da senha da conta. */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    /** Tipo de perfil atribuído pelo cadastro ou pelo provisionamento administrativo. */
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "account_role", nullable = false, length = 16)
    private UserRole role;

    /** Indica se a conta pode participar de novas operações. */
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    /** Construtor usado na hidratação do JPA. */
    protected UserAccount() {}

    /** Inicializa todos os atributos mapeados da entidade. */
    public UserAccount(
            Long id,
            String name,
            String email,
            String phone,
            String passwordHash,
            UserRole role,
            boolean active) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.passwordHash = passwordHash;
        this.role = role;
        this.active = active;
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }

    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }

    public void setPhone(String phone) { this.phone = phone; }

    public String getPasswordHash() { return passwordHash; }

    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public UserRole getRole() { return role; }

    public void setRole(UserRole role) { this.role = role; }

    public boolean isActive() { return active; }

    public void setActive(boolean active) { this.active = active; }
}
