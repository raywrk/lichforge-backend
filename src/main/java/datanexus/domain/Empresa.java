package datanexus.domain;

import jakarta.persistence.*;

import java.util.List;
import java.util.UUID;


@Entity
@Table(name = "empresa")
public class Empresa {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String nome;

    @ManyToOne
    @JoinColumn(name = "organizacao_id")
    private Organizacao organizacao;

    @OneToMany(mappedBy = "empresa")
    private List<Configuracao> configuracoes;

    @OneToMany(mappedBy = "empresa")
    private List<Grupo> grupos;

    @OneToMany(mappedBy = "empresa")
    private List<Relatorio> relatorios;
}
