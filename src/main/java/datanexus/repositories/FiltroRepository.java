package datanexus.repositories;

import datanexus.domain.Filtro;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface FiltroRepository extends JpaRepository<Filtro, UUID> {

}
