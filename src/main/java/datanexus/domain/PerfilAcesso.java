package datanexus.domain;

import jakarta.persistence.*;

import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "perfil_acesso")
public class PerfilAcesso {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String nome; // Ex: "Admin", "Usuário", etc.

    @ManyToMany
    @JoinTable(name = "perfil_acesso_menu",
            joinColumns = @JoinColumn(name = "perfil_acesso_id"),
            inverseJoinColumns = @JoinColumn(name = "menu_id"))
    private List<Menu> menus;

    @OneToMany(mappedBy = "perfilAcesso")
    private List<User> usuarios;
}
