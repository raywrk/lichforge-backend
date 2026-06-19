package wrathbrasil.repositories.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import wrathbrasil.domain.auth.ShopItems;
import wrathbrasil.dto.DropMobItemResponse;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShopItemsRepository extends JpaRepository<ShopItems, Integer> {
    List<ShopItems> findAllByOrderByWbPointsDesc();

    @Query(value = """
    SELECT
        ct.name AS nomeMob,
        it.name AS nomeItem,
        clt.Chance AS chanceDrop,
        clt.MinCount AS qtdMinima,
        clt.MaxCount AS qtdMaxima,
        CASE
            WHEN clt.GroupId = 0 THEN 'Drop Individual'
            ELSE CONCAT('Grupo de Drop: ', clt.GroupId)
        END AS tipoLoot
    FROM acore_world.creature_template ct
    JOIN acore_world.creature_loot_template clt
        ON ct.lootid = clt.Entry
    JOIN acore_world.item_template it
        ON clt.Item = it.entry
    WHERE ct.name LIKE CONCAT('%', :nome, '%')
    AND clt.Chance > 1
    """, nativeQuery = true)
    List<DropMobItemResponse> findDropsByMobName(
            @Param("nome") String nome
    );

    Optional<ShopItems> findByIdLoja(Integer idLoja);
}