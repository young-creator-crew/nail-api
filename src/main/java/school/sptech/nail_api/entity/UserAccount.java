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

    /** Número de contato, opcional e exclusivo quando informado. */
    @Column(unique = true, length = 20)
    private String phone;

    /** Tipo de perfil atribuído pelo cadastro ou pelo provisionamento administrativo. */
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "account_role", nullable = false, length = 16)
    private UserRole role;

    /** Indica se a conta pode participar de novas operações. */
    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    protected UserAccount() {}

    public UserAccount(String name, String email, String phone, UserRole role) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.role = role;
    }

    /** Substitui os dados de contato que já foram validados no serviço. */
    public void updateProfile(String name, String email, String phone) {
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    /** Mantém a referência histórica da conta e impede novas operações com seu ID. */
    public void deactivate() { active = false; }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public UserRole getRole() { return role; }
    public boolean isActive() { return active; }
}
