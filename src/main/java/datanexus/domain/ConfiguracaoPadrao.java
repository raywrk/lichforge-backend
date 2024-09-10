package datanexus.domain;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "configuracao_padrao")
public class ConfiguracaoPadrao {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String chave;
    private String valor;
    private String descricao;

}
