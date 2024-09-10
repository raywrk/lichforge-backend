package datanexus.domain;

import jakarta.persistence.*;

import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "menu")
public class Menu {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String nome; // Ex: "MENU_A", "MENU_B"
    private String rota; // Ex: "/dashboard", "/relatorios"

    @ManyToMany(mappedBy = "menus")
    private List<PerfilAcesso> perfis;
}
