package lichforge.services.shop;

import lichforge.dto.DropMobItemResponse;
import lichforge.infra.config.DbSchemas;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.List;

/**
 * Drops de um mob, lidos das tabelas do banco world pela conexão do auth.
 * O nome do world vem da URL3 (world em produção, acore_world no local).
 */
@Component
public class MobDropQuery {

    private final NamedParameterJdbcTemplate jdbc;
    private final String sql;

    public MobDropQuery(@Qualifier("authDataSource") DataSource authDataSource, DbSchemas schemas) {
        this.jdbc = new NamedParameterJdbcTemplate(authDataSource);
        String w = schemas.world();
        this.sql = """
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
                FROM %1$s.creature_template ct
                JOIN %1$s.creature_loot_template clt ON ct.lootid = clt.Entry
                JOIN %1$s.item_template it ON clt.Item = it.entry
                WHERE ct.name LIKE CONCAT('%%', :nome, '%%')
                  AND clt.Chance > 1
                """.formatted(w);
    }

    public List<DropMobItemResponse> byMobName(String nome) {
        return jdbc.query(sql, new MapSqlParameterSource("nome", nome), (rs, i) -> new Drop(
                rs.getString("nomeMob"),
                rs.getString("nomeItem"),
                rs.getDouble("chanceDrop"),
                rs.getInt("qtdMinima"),
                rs.getInt("qtdMaxima"),
                rs.getString("tipoLoot")));
    }

    /** Mesmo JSON de antes: { nomeMob, nomeItem, chanceDrop, qtdMinima, qtdMaxima, tipoLoot }. */
    private record Drop(String nomeMob, String nomeItem, Double chanceDrop, Integer qtdMinima,
                        Integer qtdMaxima, String tipoLoot) implements DropMobItemResponse {
        @Override public String getNomeMob() { return nomeMob; }
        @Override public String getNomeItem() { return nomeItem; }
        @Override public Double getChanceDrop() { return chanceDrop; }
        @Override public Integer getQtdMinima() { return qtdMinima; }
        @Override public Integer getQtdMaxima() { return qtdMaxima; }
        @Override public String getTipoLoot() { return tipoLoot; }
    }
}
