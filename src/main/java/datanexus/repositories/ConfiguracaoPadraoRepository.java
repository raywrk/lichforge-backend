package datanexus.repositories;

import datanexus.domain.Configuracao;
import datanexus.domain.ConfiguracaoPadrao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ConfiguracaoPadraoRepository extends JpaRepository<ConfiguracaoPadrao, UUID> {

}
