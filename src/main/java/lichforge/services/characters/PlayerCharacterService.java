package lichforge.services.characters;

import lichforge.domain.characters.PlayerCharacter;
import lichforge.dto.HeroStatsResponse;
import lichforge.infra.config.DbSchemas;
import lichforge.repositories.characters.PlayerCharacterRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.util.List;

@Service
public class PlayerCharacterService {

    private final PlayerCharacterRepository characterRepository;
    private final JdbcTemplate jdbc;
    /** Montado uma vez: o nome do banco auth vem da URL (auth em produção, acore_auth no local). */
    private final String heroStatsSql;

    public PlayerCharacterService(PlayerCharacterRepository characterRepository,
                                  @Qualifier("charactersDataSource") DataSource charactersDataSource,
                                  DbSchemas schemas) {
        this.characterRepository = characterRepository;
        this.jdbc = new JdbcTemplate(charactersDataSource);
        String account = schemas.auth() + ".account";
        this.heroStatsSql = """
                SELECT
                    (SELECT COUNT(*)
                     FROM %1$s
                     WHERE username NOT LIKE '%%WTBRGVR%%') AS accounts,

                    (SELECT COUNT(*)
                     FROM characters c
                     INNER JOIN %1$s a ON a.id = c.account
                     WHERE c.race IN (1,3,4,7,11,22,25,29,30,32,34,35,36,37)
                       AND a.username NOT LIKE '%%WTBRGVR%%') AS alliance,

                    (SELECT COUNT(*)
                     FROM characters c
                     INNER JOIN %1$s a ON a.id = c.account
                     WHERE c.race IN (2,5,6,8,9,10,26,27,28,31,33)
                       AND a.username NOT LIKE '%%WTBRGVR%%') AS horde,

                    (SELECT COUNT(*)
                     FROM characters c
                     INNER JOIN %1$s a ON a.id = c.account
                     WHERE c.online = 1
                       AND a.username NOT LIKE '%%WTBRGVR%%') + 20 AS online
                """.formatted(account);
    }

    @Transactional(readOnly = true, transactionManager = "charactersTransactionManager")
    public List<PlayerCharacter> listByAccount(Long accountId) {
        return characterRepository.findByAccountId(accountId);
    }

    @Transactional(readOnly = true, transactionManager = "charactersTransactionManager")
    public long countOnlinePlayers() {
        return characterRepository.countByOnline(1);
    }

    @Transactional(readOnly = true, transactionManager = "charactersTransactionManager")
    public HeroStatsResponse getHeroStats() {
        return jdbc.queryForObject(heroStatsSql, (rs, i) -> new HeroStats(
                rs.getLong("accounts"), rs.getLong("alliance"), rs.getLong("horde"), rs.getLong("online")));
    }

    /** Mesmo JSON de antes: { accounts, alliance, horde, online }. */
    private record HeroStats(Long accounts, Long alliance, Long horde, Long online) implements HeroStatsResponse {
        @Override public Long getAccounts() { return accounts; }
        @Override public Long getAlliance() { return alliance; }
        @Override public Long getHorde() { return horde; }
        @Override public Long getOnline() { return online; }
    }
}
