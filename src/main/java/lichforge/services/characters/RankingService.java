package lichforge.services.characters;

import lichforge.dto.RankingResponse;
import lichforge.infra.config.DbSchemas;
import lichforge.dto.RankingResponse.ArenaEntry;
import lichforge.dto.RankingResponse.ArenaMember;
import lichforge.dto.RankingResponse.GuildEntry;
import lichforge.dto.RankingResponse.KillsEntry;
import lichforge.dto.RankingResponse.Player;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rankings públicos do servidor (arena, abates e guildas).
 *
 * A rota é aberta, então quem decide quantas vezes o banco é consultado é o cache, não o visitante:
 * cada lista é lida no máximo uma vez a cada {@code ranking.cache-seconds} (padrão 5 min), com
 * tamanho fixo e sem parâmetro livre. Mil acessos por segundo continuam sendo uma consulta.
 * Se o banco falhar, a última lista boa continua sendo servida.
 *
 * Contas de bot (usuário com WTBRGVR, como no contador da página inicial) ficam de fora.
 */
@Slf4j
@Service
public class RankingService {

    public static final Set<String> TYPES = Set.of("1v1", "2v2", "3v3", "kills", "guilds");

    private static final int LIMIT = 50;
    private static final String NOT_BOT = "a.username NOT LIKE '%WTBRGVR%'";

    private final NamedParameterJdbcTemplate jdbc;
    /** auth.account com o nome do banco auth da URL (auth em produção, acore_auth no local). */
    private final String account;
    private final long cacheMillis;
    private final Map<String, Integer> arenaTypes;

    private final Map<String, RankingResponse> cache = new ConcurrentHashMap<>();
    private final Map<String, Object> locks = new ConcurrentHashMap<>();

    public RankingService(@Qualifier("charactersDataSource") DataSource dataSource,
                          @Value("${ranking.cache-seconds:300}") long cacheSeconds,
                          @Value("${ranking.arena.type-1v1:1}") int type1v1,
                          DbSchemas schemas) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.account = schemas.auth() + ".account";
        this.cacheMillis = Math.max(30, cacheSeconds) * 1000L;
        this.arenaTypes = Map.of("1v1", type1v1, "2v2", 2, "3v3", 3);
    }

    public long cacheSeconds() {
        return cacheMillis / 1000L;
    }

    /** type precisa estar em {@link #TYPES}; o controller confere antes. */
    public RankingResponse get(String type) {
        RankingResponse atual = cache.get(type);
        if (fresh(atual)) return atual;

        // só uma requisição por tipo vai ao banco; as outras esperam e levam o resultado dela
        synchronized (locks.computeIfAbsent(type, k -> new Object())) {
            atual = cache.get(type);
            if (fresh(atual)) return atual;
            try {
                RankingResponse nova = new RankingResponse(type, System.currentTimeMillis(), load(type));
                cache.put(type, nova);
                return nova;
            } catch (RuntimeException e) {
                if (atual != null) {
                    log.warn("Falha ao atualizar o ranking {}, servindo a lista anterior", type, e);
                    return atual;
                }
                throw e;
            }
        }
    }

    private boolean fresh(RankingResponse r) {
        return r != null && System.currentTimeMillis() - r.updatedAt() < cacheMillis;
    }

    private List<?> load(String type) {
        return switch (type) {
            case "kills" -> kills();
            case "guilds" -> guilds();
            default -> arena(arenaTypes.get(type));
        };
    }

    // ---------------------------------------------------------------- arena

    private List<ArenaEntry> arena(int arenaType) {
        record Team(int id, String name, int rating, int games, int wins) {}

        List<Team> teams = jdbc.query("""
                SELECT t.arenaTeamId, t.name, t.rating, t.seasonGames, t.seasonWins
                FROM arena_team t
                JOIN characters cap ON cap.guid = t.captainGuid
                JOIN %s a ON a.id = cap.account
                WHERE t.type = :type AND t.seasonGames > 0 AND %s
                ORDER BY t.rating DESC, t.seasonWins DESC, t.arenaTeamId
                LIMIT :limit
                """.formatted(account, NOT_BOT),
                new MapSqlParameterSource().addValue("type", arenaType).addValue("limit", LIMIT),
                (rs, i) -> new Team(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getInt(4), rs.getInt(5)));

        if (teams.isEmpty()) return List.of();

        Map<Integer, List<ArenaMember>> members = new LinkedHashMap<>();
        jdbc.query("""
                SELECT m.arenaTeamId, c.name, c.race, c.class, m.personalRating
                FROM arena_team_member m
                JOIN characters c ON c.guid = m.guid
                WHERE m.arenaTeamId IN (:ids)
                ORDER BY m.personalRating DESC, c.name
                """,
                new MapSqlParameterSource("ids", teams.stream().map(Team::id).toList()),
                rs -> {
                    members.computeIfAbsent(rs.getInt(1), k -> new ArrayList<>())
                            .add(new ArenaMember(rs.getString(2), rs.getInt(3), rs.getInt(4), rs.getInt(5)));
                });

        List<ArenaEntry> out = new ArrayList<>(teams.size());
        for (int i = 0; i < teams.size(); i++) {
            Team t = teams.get(i);
            out.add(new ArenaEntry(i + 1, t.name(), t.rating(), t.games(), t.wins(),
                    members.getOrDefault(t.id(), List.of())));
        }
        return out;
    }

    // ---------------------------------------------------------------- abates

    private List<KillsEntry> kills() {
        List<KillsEntry> out = new ArrayList<>();
        jdbc.query("""
                SELECT c.name, c.race, c.class, c.level, c.totalKills, g.name
                FROM characters c
                JOIN %s a ON a.id = c.account
                LEFT JOIN guild_member gm ON gm.guid = c.guid
                LEFT JOIN guild g ON g.guildid = gm.guildid
                WHERE c.totalKills > 0 AND %s
                ORDER BY c.totalKills DESC, c.name
                LIMIT :limit
                """.formatted(account, NOT_BOT),
                new MapSqlParameterSource("limit", LIMIT),
                rs -> {
                    out.add(new KillsEntry(out.size() + 1,
                            new Player(rs.getString(1), rs.getInt(2), rs.getInt(3), rs.getInt(4)),
                            rs.getLong(5), rs.getString(6)));
                });
        return out;
    }

    // ---------------------------------------------------------------- guildas

    private List<GuildEntry> guilds() {
        List<GuildEntry> out = new ArrayList<>();
        jdbc.query("""
                SELECT g.name, l.name, l.race, COUNT(c.guid), COALESCE(SUM(c.totalKills), 0) AS kills
                FROM guild g
                JOIN characters l ON l.guid = g.leaderguid
                JOIN %s a ON a.id = l.account
                JOIN guild_member gm ON gm.guildid = g.guildid
                JOIN characters c ON c.guid = gm.guid
                WHERE %s
                GROUP BY g.guildid, g.name, l.name, l.race
                ORDER BY kills DESC, COUNT(c.guid) DESC, g.name
                LIMIT :limit
                """.formatted(account, NOT_BOT),
                new MapSqlParameterSource("limit", LIMIT),
                rs -> {
                    out.add(new GuildEntry(out.size() + 1, rs.getString(1), rs.getString(2), rs.getInt(3),
                            rs.getInt(4), rs.getLong(5)));
                });
        return out;
    }
}
