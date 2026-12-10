package lichforge.services.characters;

import lichforge.exceptions.RegraNegocioException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * "Destravar" personagem pelo site: com o personagem deslogado, leva para o local da pedra de regresso
 * (character_homebind) e, se estiver morto ou como fantasma, ressuscita.
 *
 * Só funciona deslogado: logado, o servidor regravaria a posição antiga ao sair.
 * Ressuscitar: tira a aura de fantasma (8326), a marca de fantasma em playerFlags e o cadáver, e
 * devolve a vida (o core limita ao máximo do personagem ao entrar).
 */
@Slf4j
@Service
public class UnstuckService {

    /** Aura "Ghost" do 3.3.5a. */
    private static final int GHOST_AURA = 8326;
    /** PLAYER_FLAGS_GHOST */
    private static final int GHOST_FLAG = 0x10;
    /** O core corta para a vida máxima ao carregar o personagem. */
    private static final long FULL_HEALTH = 999_999_999L;

    private final NamedParameterJdbcTemplate jdbc;
    private final Duration cooldown;
    /** guid → quando pode usar de novo. Em memória: zera se o backend reiniciar, o que não faz mal. */
    private final Map<Long, Instant> nextUse = new ConcurrentHashMap<>();

    public UnstuckService(@Qualifier("charactersDataSource") DataSource dataSource,
                          @Value("${unstuck.cooldown-minutes:15}") long cooldownMinutes) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.cooldown = Duration.ofMinutes(Math.max(0, cooldownMinutes));
    }

    public record Result(String message, boolean revived) {}

    @Transactional(transactionManager = "charactersTransactionManager")
    public Result unstuck(long accountId, long guid) {
        MapSqlParameterSource p = new MapSqlParameterSource()
                .addValue("guid", guid)
                .addValue("account", accountId)
                .addValue("ghostAura", GHOST_AURA)
                .addValue("ghostFlag", GHOST_FLAG)
                .addValue("fullHealth", FULL_HEALTH);

        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT c.name, c.online, c.health, (c.playerFlags & :ghostFlag) <> 0 AS ghost,
                       h.guid IS NOT NULL AS has_home
                FROM characters c
                LEFT JOIN character_homebind h ON h.guid = c.guid
                WHERE c.guid = :guid AND c.account = :account AND c.deleteDate IS NULL
                """, p);
        if (rows.isEmpty()) {
            throw new RegraNegocioException("Personagem não encontrado nesta conta.");
        }
        Map<String, Object> c = rows.get(0);
        String name = String.valueOf(c.get("name"));

        if (((Number) c.get("online")).intValue() != 0) {
            throw new RegraNegocioException("Saia do jogo com " + name + " antes de destravar.");
        }
        if (!truthy(c.get("has_home"))) {
            throw new RegraNegocioException(name + " não tem local de regresso salvo.");
        }
        Instant now = Instant.now();
        Instant free = nextUse.get(guid);
        if (free != null && now.isBefore(free)) {
            long min = Math.max(1, (Duration.between(now, free).toSeconds() + 59) / 60);
            throw new RegraNegocioException("Aguarde " + min + (min == 1 ? " minuto" : " minutos")
                    + " para destravar " + name + " de novo.");
        }

        boolean dead = ((Number) c.get("health")).longValue() == 0
                || truthy(c.get("ghost"))
                || jdbc.queryForObject(
                        "SELECT COUNT(*) FROM character_aura WHERE guid = :guid AND spell = :ghostAura",
                        p, Long.class) > 0;

        // o "online = 0" de novo aqui: se logou no meio do caminho, não mexe
        int moved = jdbc.update("""
                UPDATE characters c
                JOIN character_homebind h ON h.guid = c.guid
                SET c.map = h.mapId, c.zone = h.zoneId,
                    c.position_x = h.posX, c.position_y = h.posY, c.position_z = h.posZ, c.orientation = 0,
                    c.instance_id = 0,
                    c.trans_x = 0, c.trans_y = 0, c.trans_z = 0, c.trans_o = 0, c.transguid = 0
                WHERE c.guid = :guid AND c.account = :account AND c.online = 0
                """, p);
        if (moved == 0) {
            throw new RegraNegocioException("Saia do jogo com " + name + " antes de destravar.");
        }

        if (dead) {
            jdbc.update("DELETE FROM character_aura WHERE guid = :guid AND spell = :ghostAura", p);
            jdbc.update("DELETE FROM corpse WHERE guid = :guid", p);
            jdbc.update("""
                    UPDATE characters SET health = :fullHealth, playerFlags = playerFlags & ~:ghostFlag
                    WHERE guid = :guid
                    """, p);
        }

        nextUse.put(guid, now.plus(cooldown));
        log.info("Unstuck: conta {} personagem {} ({}){}", accountId, guid, name, dead ? " ressuscitado" : "");
        return new Result(dead
                ? name + " foi levado para a pedra de regresso e ressuscitado. Pode entrar no jogo."
                : name + " foi levado para a pedra de regresso. Pode entrar no jogo.", dead);
    }

    private static boolean truthy(Object v) {
        return v instanceof Boolean b ? b : v instanceof Number n && n.intValue() != 0;
    }
}
