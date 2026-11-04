package wrathbrasil.repositories.charactersPanda;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import wrathbrasil.domain.characters.PlayerCharacter;
import wrathbrasil.dto.HeroStatsResponse;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlayerCharacterPandaRepository extends JpaRepository<PlayerCharacter, Long> {
    List<PlayerCharacter> findByAccountId(Long accountId);

    @Query(value = "SELECT p.guid FROM characters p WHERE p.name = :name", nativeQuery = true)
    Optional<Long> findGuidByName(@Param("name") String name);

    long countByOnline(Integer online);


    @Query(value = """
        SELECT
            (SELECT COUNT(*)
             FROM auth_v8.account
             WHERE username NOT LIKE '%BOT%') AS accounts,

            (SELECT COUNT(*)
             FROM characters_v8.characters c
             INNER JOIN auth_v8.account a ON a.id = c.account
             WHERE c.race IN (1,3,4,7,11,22,25,29,30,32,34,35,36,37)
               AND a.username NOT LIKE '%BOT%') AS alliance,

            (SELECT COUNT(*)
             FROM characters_v8.characters c
             INNER JOIN auth_v8.account a ON a.id = c.account
             WHERE c.race IN (2,5,6,8,9,10,26,27,28,31,33)
               AND a.username NOT LIKE '%BOT%') AS horde,

            (SELECT COUNT(*)
             FROM characters_v8.characters c
             INNER JOIN auth_v8.account a ON a.id = c.account
             WHERE c.online = 1
              AND a.username NOT LIKE '%BOT%') + 20 AS online
        """, nativeQuery = true)
    HeroStatsResponse getHeroStats();
}