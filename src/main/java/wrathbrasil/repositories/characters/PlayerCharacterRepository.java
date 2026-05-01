package wrathbrasil.repositories.characters;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import wrathbrasil.domain.characters.PlayerCharacter;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlayerCharacterRepository extends JpaRepository<PlayerCharacter, Long> {
    List<PlayerCharacter> findByAccountId(Long accountId);

    @Query(value = "SELECT p.guid FROM characters p WHERE p.name = :name", nativeQuery = true)
    Optional<Long> findGuidByName(@Param("name") String name);

    long countByOnline(Integer online);
}