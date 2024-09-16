package datanexus.domain;

import datanexus.domain.enums.TipoChave;
import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "configuracao")
public class Configuracao {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    private TipoChave chave;

    @Column(columnDefinition = "TEXT")
    private String valor;

    @ManyToOne
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    @ManyToOne
    @JoinColumn(name = "organizacao_id")
    private Organizacao organizacao;


}


