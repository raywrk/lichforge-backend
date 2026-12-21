package lichforge.services.launcher;

import lichforge.exceptions.RegraNegocioException;
import lichforge.infra.config.DbSchemas;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dados do launcher desktop, no mesmo formato do antigo mod-launcher-api (para o launcher não mudar):
 * personagens da conta, presença, serviços de personagem, Armory e World Database.
 *
 * Tudo aqui só LÊ o banco, com uma exceção: os serviços (rename, customize, faction, race) marcam o
 * campo characters.at_login de um personagem DESLOGADO da própria conta, como o core faz. Cada serviço
 * fica desligado até ser ligado em launcher.services.* (no módulo original eles eram grátis).
 *
 * Armory e Database são públicos: o resultado de cada busca fica em cache por 60 s, e contas de bot
 * (WTBRGVR, como no ranking) nunca aparecem.
 */
@Slf4j
@Service
public class LauncherApiService {

    private static final String NOT_BOT = "a.username NOT LIKE '%WTBRGVR%'";
    private static final String[] SLOTS = {"Head", "Neck", "Shoulder", "Shirt", "Chest", "Waist", "Legs", "Feet", "Wrist",
            "Hands", "Finger 1", "Finger 2", "Trinket 1", "Trinket 2", "Back", "Main Hand", "Off Hand", "Ranged", "Tabard"};
    private static final Map<String, Integer> SERVICE_FLAGS = Map.of("rename", 0x01, "customize", 0x08, "faction", 0x40, "race", 0x80);
    private static final long CACHE_MILLIS = 60_000L;
    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

    private final NamedParameterJdbcTemplate jdbc;
    private final LauncherGameData data;
    private final String auth;
    private final String world;
    private final Map<String, Boolean> services;

    private record Cached(long until, Map<String, Object> body) {}
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    public LauncherApiService(@Qualifier("charactersDataSource") DataSource dataSource,
                              LauncherGameData data,
                              DbSchemas schemas,
                              @Value("${launcher.services.rename:false}") boolean rename,
                              @Value("${launcher.services.customize:false}") boolean customize,
                              @Value("${launcher.services.faction:false}") boolean faction,
                              @Value("${launcher.services.race:false}") boolean race) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.data = data;
        this.auth = schemas.auth();
        this.world = schemas.world();
        this.services = Map.of("rename", rename, "customize", customize, "faction", faction, "race", race);
    }

    // ---- info / conta ----------------------------------------------------------------------------------------

    public Map<String, Object> info() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", "lichforge-api");
        body.put("registration", false);
        body.put("services", services);
        body.put("characterDelete", false);
        return body;
    }

    public Map<String, Object> characters(long accountId) {
        MapSqlParameterSource p = new MapSqlParameterSource("account", accountId);
        List<Map<String, Object>> live = new ArrayList<>();
        jdbc.query("""
                SELECT c.guid, c.name, c.race, c.class, c.gender, c.level, c.zone, c.map, c.online, c.at_login,
                       c.totaltime, c.logout_time, c.money, c.totalKills, c.totalHonorPoints, c.arenaPoints,
                       IFNULL(g.name, '') AS guild,
                       (SELECT COUNT(*) FROM character_achievement a WHERE a.guid = c.guid) AS achievements
                FROM characters c
                LEFT JOIN guild_member gm ON gm.guid = c.guid
                LEFT JOIN guild g ON g.guildid = gm.guildid
                WHERE c.account = :account AND c.deleteDate IS NULL
                ORDER BY c.guid
                """, p, rs -> {
            int race = rs.getInt("race");
            int cls = rs.getInt("class");
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("guid", rs.getLong("guid"));
            c.put("name", rs.getString("name"));
            c.put("raceId", race);
            c.put("classId", cls);
            c.put("gender", rs.getInt("gender"));
            c.put("race", data.race(race));
            c.put("class", data.className(cls));
            c.put("level", rs.getInt("level"));
            c.put("zone", data.zone(rs.getInt("zone")));
            c.put("online", rs.getInt("online") != 0);
            c.put("pendingService", rs.getLong("at_login"));
            c.put("playedSeconds", rs.getLong("totaltime"));
            c.put("lastSeen", rs.getLong("logout_time"));
            c.put("money", rs.getLong("money"));
            c.put("kills", rs.getLong("totalKills"));
            c.put("honor", rs.getLong("totalHonorPoints"));
            c.put("arena", rs.getLong("arenaPoints"));
            c.put("guild", rs.getString("guild"));
            c.put("achievements", rs.getLong("achievements"));
            live.add(c);
        });

        Map<String, Object> account = new LinkedHashMap<>();
        jdbc.query("SELECT UNIX_TIMESTAMP(joindate) AS joined, IFNULL(UNIX_TIMESTAMP(last_login), 0) AS last_login FROM "
                + auth + ".account WHERE id = :account", p, rs -> {
            account.put("joined", rs.getLong("joined"));
            account.put("lastLogin", rs.getLong("last_login"));
        });

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("characters", live);
        body.put("deleted", List.of()); // apagar/restaurar personagem não é oferecido pelo launcher
        body.put("account", account);
        return body;
    }

    public Map<String, Object> presence(long accountId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT name, level, race, class, zone, map FROM characters
                WHERE account = :account AND online = 1 AND deleteDate IS NULL LIMIT 1
                """, new MapSqlParameterSource("account", accountId));
        if (rows.isEmpty()) {
            return Map.of("online", false);
        }
        Map<String, Object> r = rows.get(0);
        int race = ((Number) r.get("race")).intValue();
        int cls = ((Number) r.get("class")).intValue();
        Map<String, Object> character = new LinkedHashMap<>();
        character.put("name", r.get("name"));
        character.put("level", r.get("level"));
        character.put("race", data.race(race));
        character.put("raceId", race);
        character.put("class", data.className(cls));
        character.put("classId", cls);
        character.put("zone", data.zone(((Number) r.get("zone")).intValue()));
        character.put("map", r.get("map"));
        return Map.of("online", true, "character", character);
    }

    public Map<String, Object> service(long accountId, long guid, String service) {
        Integer flag = SERVICE_FLAGS.get(service == null ? "" : service);
        if (flag == null || !services.getOrDefault(service, false)) {
            throw new RegraNegocioException("Esse serviço não está disponível.");
        }
        MapSqlParameterSource p = new MapSqlParameterSource().addValue("guid", guid).addValue("account", accountId).addValue("flag", flag);
        int updated = jdbc.update("""
                UPDATE characters SET at_login = at_login | :flag
                WHERE guid = :guid AND account = :account AND online = 0 AND deleteDate IS NULL
                """, p);
        if (updated == 0) {
            Integer online = jdbc.query("SELECT online FROM characters WHERE guid = :guid AND account = :account AND deleteDate IS NULL",
                    p, rs -> rs.next() ? rs.getInt(1) : null);
            throw new RegraNegocioException(online == null
                    ? "Personagem não encontrado nesta conta."
                    : "Saia do jogo com esse personagem antes de usar o serviço.");
        }
        log.info("Launcher: serviço {} marcado para o personagem {} da conta {}", service, guid, accountId);
        return Map.of("ok", true, "message", "Entre com esse personagem no jogo para concluir.");
    }

    // ---- Armory (público) ------------------------------------------------------------------------------------

    public Map<String, Object> armory(String rawQuery) {
        String q = term(rawQuery);
        return cached("armory|" + q.toLowerCase(Locale.ROOT), () -> armorySearch(q));
    }

    private Map<String, Object> armorySearch(String q) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        StringBuilder where = new StringBuilder("c.deleteDate IS NULL AND " + NOT_BOT);
        if (!q.isEmpty()) {
            String lower = q.toLowerCase(Locale.ROOT);
            p.addValue("like", "%" + escapeLike(q) + "%");
            StringBuilder any = new StringBuilder("c.name LIKE :like OR IFNULL(g.name, '') LIKE :like");
            List<Integer> races = matching(data.races(), lower);
            List<Integer> classes = matching(data.classes(), lower);
            List<Integer> zones = new ArrayList<>();
            data.zones().forEach((id, z) -> { if (zones.size() < 200 && z.n().toLowerCase(Locale.ROOT).contains(lower)) zones.add(id); });
            if (!races.isEmpty()) { any.append(" OR c.race IN (:races)"); p.addValue("races", races); }
            if (!classes.isEmpty()) { any.append(" OR c.class IN (:classes)"); p.addValue("classes", classes); }
            if (!zones.isEmpty()) { any.append(" OR c.zone IN (:zones)"); p.addValue("zones", zones); }
            where.append(" AND (").append(any).append(')');
        }
        p.addValue("limit", q.isEmpty() ? 250 : 100);

        Map<Long, Map<String, Object>> rows = new LinkedHashMap<>();
        jdbc.query("SELECT c.guid, c.name, c.level, c.race, c.class, IFNULL(g.name, '') AS guild, c.zone, c.online, c.logout_time "
                + "FROM characters c JOIN " + auth + ".account a ON a.id = c.account "
                + "LEFT JOIN guild_member gm ON gm.guid = c.guid LEFT JOIN guild g ON g.guildid = gm.guildid "
                + "WHERE " + where + " ORDER BY c.online DESC, c.level DESC, c.totaltime DESC LIMIT :limit", p, rs -> {
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("name", rs.getString("name"));
            c.put("level", rs.getInt("level"));
            String race = data.race(rs.getInt("race"));
            String cls = data.className(rs.getInt("class"));
            c.put("race", race.isEmpty() ? "Unknown" : race);
            c.put("className", cls.isEmpty() ? "Unknown" : cls);
            c.put("online", rs.getInt("online") != 0);
            String guild = rs.getString("guild");
            if (guild != null && !guild.isEmpty()) c.put("guild", guild);
            String zone = data.zone(rs.getInt("zone"));
            if (!zone.isEmpty()) c.put("zone", zone);
            long seen = rs.getLong("logout_time");
            if (seen > 0) c.put("lastSeen", ISO.format(Instant.ofEpochSecond(seen)));
            c.put("equipment", new ArrayList<Map<String, Object>>());
            c.put("_points", 0);
            rows.put(rs.getLong("guid"), c);
        });

        if (!rows.isEmpty()) {
            MapSqlParameterSource g = new MapSqlParameterSource("guids", rows.keySet());
            jdbc.query("SELECT ci.guid, ci.slot, it.entry, it.name, it.Quality, it.ItemLevel "
                    + "FROM character_inventory ci JOIN item_instance ii ON ii.guid = ci.item "
                    + "JOIN " + world + ".item_template it ON it.entry = ii.itemEntry "
                    + "WHERE ci.bag = 0 AND ci.slot < 19 AND ci.guid IN (:guids) ORDER BY ci.guid, ci.slot", g, rs -> {
                Map<String, Object> c = rows.get(rs.getLong("guid"));
                if (c == null) return;
                int slot = rs.getInt("slot");
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("slot", SLOTS[slot]);
                item.put("id", rs.getLong("entry"));
                item.put("name", rs.getString("name"));
                item.put("quality", rs.getInt("Quality"));
                item.put("itemLevel", rs.getInt("ItemLevel"));
                item.put("_slot", slot);
                @SuppressWarnings("unchecked") List<Map<String, Object>> gear = (List<Map<String, Object>>) c.get("equipment");
                gear.add(item);
            });
            jdbc.query("SELECT guid, achievement FROM character_achievement WHERE guid IN (:guids)", g, rs -> {
                Map<String, Object> c = rows.get(rs.getLong("guid"));
                if (c != null) c.put("_points", (Integer) c.get("_points") + data.achievementPoints(rs.getInt("achievement")));
            });
        }

        List<Map<String, Object>> characters = new ArrayList<>();
        for (Map<String, Object> c : rows.values()) {
            @SuppressWarnings("unchecked") List<Map<String, Object>> gear = (List<Map<String, Object>>) c.get("equipment");
            int total = 0, counted = 0;
            for (Map<String, Object> item : gear) {
                int slot = (Integer) item.remove("_slot");
                if (slot != 3 && slot != 18) { total += (Integer) item.get("itemLevel"); counted++; }
            }
            c.put("itemLevel", counted == 0 ? 0 : Math.round((float) total / counted));
            c.put("achievementPoints", c.remove("_points"));
            characters.add(c);
        }
        return Map.of("schemaVersion", 1, "characters", characters);
    }

    // ---- World Database (público) ----------------------------------------------------------------------------

    public Map<String, Object> database(String rawQuery, String rawType) {
        String q = term(rawQuery);
        String type = term(rawType).toLowerCase(Locale.ROOT);
        return cached("db|" + type + "|" + q.toLowerCase(Locale.ROOT), () -> databaseSearch(q, type));
    }

    private Map<String, Object> databaseSearch(String q, String type) {
        boolean specific = !type.isEmpty() && !type.equals("all");
        int cap = specific ? 200 : 40;
        List<Map<String, Object>> entries = new ArrayList<>();

        if (q.isEmpty()) {
            // Sem busca: mostra os lendários, como o launcher original.
            if (!specific || type.equals("item")) {
                jdbc.query("SELECT entry, name, Quality, ItemLevel, RequiredLevel, description FROM " + world
                        + ".item_template WHERE Quality = 5 ORDER BY ItemLevel DESC, name LIMIT 60", new MapSqlParameterSource(),
                        rs -> { entries.add(item(rs)); });
            }
            return Map.of("schemaVersion", 1, "entries", entries);
        }

        long id = q.matches("\\d{1,9}") ? Long.parseLong(q) : -1;
        MapSqlParameterSource p = new MapSqlParameterSource()
                .addValue("id", id).addValue("like", "%" + escapeLike(q) + "%")
                .addValue("prefix", escapeLike(q) + "%").addValue("cap", cap);
        String order = " ORDER BY (%1$s = :id) DESC, (%2$s LIKE :prefix) DESC, CHAR_LENGTH(%2$s), %2$s LIMIT :cap";

        if (!specific || type.equals("item")) {
            jdbc.query("SELECT entry, name, Quality, ItemLevel, RequiredLevel, description FROM " + world + ".item_template"
                    + " WHERE entry = :id OR name LIKE :like" + order.formatted("entry", "name"), p, rs -> { entries.add(item(rs)); });
        }
        if (!specific || type.equals("quest")) {
            jdbc.query("SELECT ID, LogTitle, QuestLevel, MinLevel, QuestSortID, QuestDescription FROM " + world + ".quest_template"
                    + " WHERE ID = :id OR LogTitle LIKE :like" + order.formatted("ID", "LogTitle"), p, rs -> {
                Map<String, Object> e = new LinkedHashMap<>();
                e.put("type", "quest");
                e.put("id", rs.getLong("ID"));
                e.put("name", rs.getString("LogTitle"));
                int sort = rs.getInt("QuestSortID");
                e.put("subtitle", sort > 0 ? data.zone(sort) : "");
                e.put("description", cut(rs.getString("QuestDescription"), 260));
                e.put("level", rs.getInt("QuestLevel"));
                e.put("minLevel", rs.getInt("MinLevel"));
                entries.add(e);
            });
        }
        if (!specific || type.equals("npc")) {
            jdbc.query("SELECT entry, name, subname, minlevel, maxlevel FROM " + world + ".creature_template"
                    + " WHERE entry = :id OR name LIKE :like" + order.formatted("entry", "name"), p, rs -> {
                Map<String, Object> e = new LinkedHashMap<>();
                e.put("type", "npc");
                e.put("id", rs.getLong("entry"));
                e.put("name", rs.getString("name"));
                e.put("subtitle", Objects.toString(rs.getString("subname"), ""));
                e.put("level", rs.getInt("maxlevel"));
                e.put("minLevel", rs.getInt("minlevel"));
                e.put("maxLevel", rs.getInt("maxlevel"));
                entries.add(e);
            });
        }
        if (!specific || type.equals("spell")) {
            List<Map<String, Object>> hits = new ArrayList<>();
            data.spells().forEach((sid, names) -> {
                if (rank(sid, names.get(0), id, q) < 3) {
                    hits.add(new LinkedHashMap<>(Map.of("type", "spell", "id", sid, "name", names.get(0),
                            "subtitle", names.size() > 1 ? names.get(1) : "")));
                }
            });
            entries.addAll(best(hits, id, q, cap));
        }
        if (!specific || type.equals("zone")) {
            List<Map<String, Object>> hits = new ArrayList<>();
            data.zones().forEach((zid, z) -> {
                if (rank(zid, z.n(), id, q) < 3) {
                    hits.add(new LinkedHashMap<>(Map.of("type", "zone", "id", zid, "name", z.n(),
                            "subtitle", z.p() > 0 ? data.zone(z.p()) : "", "mapId", z.m())));
                }
            });
            entries.addAll(best(hits, id, q, cap));
        }
        return Map.of("schemaVersion", 1, "entries", entries);
    }

    private static Map<String, Object> item(java.sql.ResultSet rs) throws java.sql.SQLException {
        Map<String, Object> e = new LinkedHashMap<>();
        e.put("type", "item");
        e.put("id", rs.getLong("entry"));
        e.put("name", rs.getString("name"));
        e.put("subtitle", "Item level " + rs.getInt("ItemLevel"));
        e.put("description", Objects.toString(rs.getString("description"), ""));
        e.put("quality", rs.getInt("Quality"));
        e.put("level", rs.getInt("ItemLevel"));
        e.put("requiredLevel", rs.getInt("RequiredLevel"));
        return e;
    }

    /** 0: id exato, 1: nome começa com o termo, 2: nome contém, 3: não serve. */
    private static int rank(long candidate, String name, long id, String q) {
        if (id >= 0 && candidate == id) return 0;
        int at = name.toLowerCase(Locale.ROOT).indexOf(q.toLowerCase(Locale.ROOT));
        return at == 0 ? 1 : at > 0 ? 2 : 3;
    }

    private static List<Map<String, Object>> best(List<Map<String, Object>> hits, long id, String q, int cap) {
        hits.sort(Comparator.<Map<String, Object>>comparingInt(e -> rank(((Number) e.get("id")).longValue(), (String) e.get("name"), id, q))
                .thenComparingInt(e -> ((String) e.get("name")).length())
                .thenComparing(e -> (String) e.get("name")));
        return hits.size() > cap ? new ArrayList<>(hits.subList(0, cap)) : hits;
    }

    // ---- utilidades ------------------------------------------------------------------------------------------

    private Map<String, Object> cached(String key, java.util.function.Supplier<Map<String, Object>> load) {
        long now = System.currentTimeMillis();
        Cached hit = cache.get(key);
        if (hit != null && hit.until() > now) return hit.body();
        Map<String, Object> body = load.get();
        if (cache.size() > 256) cache.clear();
        cache.put(key, new Cached(now + CACHE_MILLIS, body));
        return body;
    }

    private static List<Integer> matching(Map<Integer, String> names, String lower) {
        List<Integer> ids = new ArrayList<>();
        names.forEach((id, name) -> { if (name.toLowerCase(Locale.ROOT).contains(lower)) ids.add(id); });
        return ids;
    }

    /** Termo de busca: sem espaços nas pontas, até 40 caracteres. */
    private static String term(String raw) {
        if (raw == null) return "";
        String t = raw.trim();
        return t.length() > 40 ? t.substring(0, 40) : t;
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static String cut(String value, int max) {
        if (value == null) return "";
        return value.length() > max ? value.substring(0, max) + "..." : value;
    }
}
