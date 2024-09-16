package datanexus.domain;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;


@Entity
@Table(name = "organizacao")
@Data
public class Organizacao {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String nome;
    private String subdominio;
    private int licencas;

    @OneToMany(mappedBy = "organizacao")
    private List<Configuracao> configuracoes;

    @OneToMany(mappedBy = "organizacao")
    private List<Empresa> empresas;

    @OneToMany(mappedBy = "organizacao")
    private List<User> usuarios;

    @Column(nullable = false)
    private LocalDateTime dataCadastro;

    public enum TipoLogin{
        CENTRALIZADO,
        ESQUERDA

    }
}
