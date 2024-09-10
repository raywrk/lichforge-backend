package datanexus.domain;

import jakarta.persistence.*;

import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "filtro")
public class Filtro {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String nome;

    @ManyToOne
    @JoinColumn(name = "relatorio_id")
    private Relatorio relatorio;

    @ManyToMany
    @JoinTable(name = "filtro_usuario",
            joinColumns = @JoinColumn(name = "filtro_id"),
            inverseJoinColumns = @JoinColumn(name = "usuario_id"))
    private List<User> usuarios;

}
