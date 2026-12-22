package lichforge.services.launcher;

import lichforge.exceptions.RegraNegocioException;
import lichforge.infra.config.DbSchemas;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Timestamp;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Amigos e mensagens privadas do launcher (tabelas launcher_friend, launcher_friend_request e launcher_message
 * no banco auth; o SQL fica em WoWLauncher/sql/launcher_chat.sql e é rodado na mão).
 *
 * Ninguém vê o login de ninguém: cada conta aparece pelo nome do personagem principal (maior nível, depois mais
 * tempo jogado). Para adicionar, digita-se o nome de qualquer personagem da pessoa. Só depois que o pedido é
 * aceito o amigo vê o personagem que você está jogando.
 */
@Service
public class LauncherSocialService {

    public static final int MAX_FRIENDS = 200;
    public static final int MAX_BODY = 500;
    private static final long ONLINE_WINDOW_MS = 70_000L;
    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);
    private static final String BOT = "%WTBRGVR%";

    private final NamedParameterJdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final LauncherGameData data;
    private final String characters;

    /** conta -> {presença escolhida no launcher, último sinal em ms}. Só memória: some quando a API reinicia. */
    private record Seen(String presence, long at) {}
    private final Map<Long, Seen> seen = new ConcurrentHashMap<>();
    private final Map<String, Deque<Long>> limits = new ConcurrentHashMap<>();

    /** Quem a conta é para os outros. key = nome usado nas rotas; current = personagem online agora (ou null). */
    public record Identity(long accountId, String key, Map<String, Object> current) {}

    public LauncherSocialService(@Qualifier("authDataSource") DataSource dataSource, DbSchemas schemas, LauncherGameData data) {
        this.jdbc = new NamedParameterJdbcTemplate(dataSource);
        this.tx = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        this.data = data;
        this.characters = schemas.characters();
    }

    // ---- feed (lista de amigos + pedidos + não lidas) --------------------------------------------------------

    public Map<String, Object> heartbeat(long me, String presence) {
        String p = switch (presence == null ? "" : presence) { case "away", "dnd", "offline" -> presence; default -> "online"; };
        seen.put(me, new Seen(p, System.currentTimeMillis()));
        if (seen.size() > 50_000) seen.entrySet().removeIf(e -> System.currentTimeMillis() - e.getValue().at() > ONLINE_WINDOW_MS);
        return feed(me);
    }

    public Map<String, Object> feed(long me) {
        MapSqlParameterSource p = new MapSqlParameterSource("me", me);
        List<Map<String, Object>> friendRows = jdbc.queryForList(
                "SELECT friend_id, nickname, favorite FROM launcher_friend WHERE account_id = :me", p);
        List<Long> incomingIds = jdbc.queryForList(
                "SELECT from_id FROM launcher_friend_request WHERE to_id = :me ORDER BY id", p, Long.class);
        List<Long> outgoingIds = jdbc.queryForList(
                "SELECT to_id FROM launcher_friend_request WHERE from_id = :me ORDER BY id", p, Long.class);
        Map<Long, Integer> unread = new HashMap<>();
        jdbc.query("SELECT from_id, COUNT(*) AS n FROM launcher_message WHERE to_id = :me AND read_at IS NULL GROUP BY from_id",
                p, rs -> { unread.put(rs.getLong("from_id"), rs.getInt("n")); });

        Set<Long> ids = new HashSet<>();
        ids.add(me);
        friendRows.forEach(r -> ids.add(((Number) r.get("friend_id")).longValue()));
        ids.addAll(incomingIds);
        ids.addAll(outgoingIds);
        Map<Long, Identity> who = identities(ids);

        List<Map<String, Object>> friends = new ArrayList<>();
        int unreadTotal = 0;
        for (Map<String, Object> r : friendRows) {
            long id = ((Number) r.get("friend_id")).longValue();
            Identity f = who.get(id);
            Map<String, Object> e = person(f);
            e.put("presence", presenceOf(f));
            e.put("statusMessage", "");
            e.put("note", String.valueOf(r.get("nickname")));
            Object fav = r.get("favorite");
            e.put("favorite", fav instanceof Boolean bo ? bo : fav instanceof Number n && n.intValue() != 0);
            e.put("gamePresence", f.current());
            int n = unread.getOrDefault(id, 0);
            e.put("unread", n);
            unreadTotal += n;
            friends.add(e);
        }
        Map<String, Object> mine = person(who.get(me));
        mine.put("shareCharacterPresence", true);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("me", mine);
        body.put("friends", friends);
        body.put("incoming", incomingIds.stream().map(id -> person(who.get(id))).toList());
        body.put("outgoing", outgoingIds.stream().map(id -> person(who.get(id))).toList());
        body.put("unread", unreadTotal);
        return body;
    }

    // ---- amizade ---------------------------------------------------------------------------------------------

    /** Manda pedido. Se a outra pessoa já tinha pedido você, vira amizade na hora. */
    public Map<String, Object> request(long me, String name) {
        limit("req:" + me, 20, 3_600_000L, "Muitos pedidos de amizade seguidos. Tente mais tarde.");
        long target = findByCharacter(me, name);
        if (target == me) throw new RegraNegocioException("Esse personagem é seu.");
        if (isFriend(me, target)) throw new RegraNegocioException("Vocês já são amigos.");
        if (hasRequest(target, me)) return accept(me, name);
        if (count("SELECT COUNT(*) FROM launcher_friend WHERE account_id = :me", me) >= MAX_FRIENDS)
            throw new RegraNegocioException("Sua lista de amigos está cheia (" + MAX_FRIENDS + ").");
        if (count("SELECT COUNT(*) FROM launcher_friend_request WHERE from_id = :me", me) >= 50)
            throw new RegraNegocioException("Você tem pedidos demais esperando resposta.");
        jdbc.update("INSERT IGNORE INTO launcher_friend_request (from_id, to_id) VALUES (:me, :t)",
                new MapSqlParameterSource("me", me).addValue("t", target));
        return feed(me);
    }

    public Map<String, Object> accept(long me, String name) {
        long other = findRelated(me, name);
        if (!hasRequest(other, me)) throw new RegraNegocioException("Não há pedido de amizade dessa pessoa.");
        if (count("SELECT COUNT(*) FROM launcher_friend WHERE account_id = :me", me) >= MAX_FRIENDS)
            throw new RegraNegocioException("Sua lista de amigos está cheia (" + MAX_FRIENDS + ").");
        MapSqlParameterSource p = new MapSqlParameterSource("me", me).addValue("o", other);
        tx.executeWithoutResult(s -> {
            jdbc.update("DELETE FROM launcher_friend_request WHERE (from_id = :o AND to_id = :me) OR (from_id = :me AND to_id = :o)", p);
            jdbc.update("INSERT IGNORE INTO launcher_friend (account_id, friend_id) VALUES (:me, :o), (:o, :me)", p);
        });
        return feed(me);
    }

    /** Desfaz amizade, recusa pedido recebido ou cancela pedido enviado. */
    public Map<String, Object> remove(long me, String name) {
        long other = findRelated(me, name);
        MapSqlParameterSource p = new MapSqlParameterSource("me", me).addValue("o", other);
        tx.executeWithoutResult(s -> {
            jdbc.update("DELETE FROM launcher_friend WHERE (account_id = :me AND friend_id = :o) OR (account_id = :o AND friend_id = :me)", p);
            jdbc.update("DELETE FROM launcher_friend_request WHERE (from_id = :o AND to_id = :me) OR (from_id = :me AND to_id = :o)", p);
        });
        return feed(me);
    }

    public Map<String, Object> update(long me, String name, Map<String, Object> body) {
        long other = friendOrFail(me, name);
        MapSqlParameterSource p = new MapSqlParameterSource("me", me).addValue("o", other);
        if (body != null && body.containsKey("nickname")) {
            String nick = String.valueOf(body.get("nickname") == null ? "" : body.get("nickname")).strip();
            if (nick.length() > 32) nick = nick.substring(0, 32);
            jdbc.update("UPDATE launcher_friend SET nickname = :n WHERE account_id = :me AND friend_id = :o", p.addValue("n", nick));
        }
        if (body != null && body.containsKey("favorite")) {
            boolean fav = Boolean.TRUE.equals(body.get("favorite")) || "true".equals(String.valueOf(body.get("favorite")));
            jdbc.update("UPDATE launcher_friend SET favorite = :f WHERE account_id = :me AND friend_id = :o", p.addValue("f", fav ? 1 : 0));
        }
        return feed(me);
    }

    public Map<String, Object> profile(long me, String name) {
        long other = friendOrFail(me, name);
        Identity f = identities(Set.of(other)).get(other);
        Map<String, Object> profile = person(f);
        profile.put("presence", presenceOf(f));
        profile.put("statusMessage", f.current() == null ? "" : "Jogando com " + f.current().get("characterName"));
        profile.put("bio", "");
        return Map.of("profile", profile);
    }

    /** Busca de personagens pelo começo do nome, para adicionar. Não mostra bots nem os seus. */
    public Map<String, Object> discover(long me, String raw) {
        limit("disc:" + me, 40, 60_000L, "Muitas buscas seguidas. Aguarde um pouco.");
        String q = raw == null ? "" : raw.strip();
        if (q.length() < 2 || q.length() > 12 || !q.chars().allMatch(Character::isLetter)) return Map.of("players", List.of());
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT c.account, c.name, c.level, c.class, c.online FROM "
                + characters + ".characters c JOIN account a ON a.id = c.account "
                + "WHERE c.name LIKE :q AND c.deleteDate IS NULL AND c.account <> :me AND a.username NOT LIKE :bot "
                + "ORDER BY (c.name = :exact) DESC, c.level DESC, c.name LIMIT 8",
                new MapSqlParameterSource("q", wowName(q) + "%").addValue("exact", wowName(q)).addValue("me", me).addValue("bot", BOT));
        Set<Long> friends = new HashSet<>(jdbc.queryForList("SELECT friend_id FROM launcher_friend WHERE account_id = :me",
                new MapSqlParameterSource("me", me), Long.class));
        Set<Long> sent = new HashSet<>(jdbc.queryForList("SELECT to_id FROM launcher_friend_request WHERE from_id = :me",
                new MapSqlParameterSource("me", me), Long.class));
        Set<Long> got = new HashSet<>(jdbc.queryForList("SELECT from_id FROM launcher_friend_request WHERE to_id = :me",
                new MapSqlParameterSource("me", me), Long.class));
        List<Map<String, Object>> players = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            long account = ((Number) r.get("account")).longValue();
            String n = String.valueOf(r.get("name"));
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("username", n);
            e.put("displayName", n);
            String cls = data.className(((Number) r.get("class")).intValue());
            e.put("tag", ("Nível " + r.get("level") + " " + cls).strip());
            e.put("presence", ((Number) r.get("online")).intValue() == 1 ? "online" : "offline");
            e.put("relation", friends.contains(account) ? "friend" : sent.contains(account) ? "requested" : got.contains(account) ? "incoming" : "none");
            players.add(e);
        }
        return Map.of("players", players);
    }

    // ---- mensagens -------------------------------------------------------------------------------------------

    public Map<String, Object> history(long me, String myLogin, String name, long since, long before) {
        long other = friendOrFail(me, name);
        String key = identities(Set.of(other)).get(other).key();
        MapSqlParameterSource p = new MapSqlParameterSource("me", me).addValue("o", other)
                .addValue("since", Math.max(0, since)).addValue("before", before > 0 ? before : Long.MAX_VALUE);
        List<Map<String, Object>> messages = new ArrayList<>(jdbc.query("""
                SELECT id, from_id, body, created_at, read_at FROM launcher_message
                WHERE ((from_id = :me AND to_id = :o) OR (from_id = :o AND to_id = :me))
                  AND id > :since AND id < :before
                ORDER BY id DESC LIMIT 100
                """, p, (rs, i) -> message(rs.getLong("id"), rs.getLong("from_id") == me, myLogin, key,
                rs.getString("body"), rs.getTimestamp("created_at"), rs.getTimestamp("read_at"))));
        Collections.reverse(messages);
        return Map.of("messages", messages);
    }

    public Map<String, Object> send(long me, String myLogin, String name, String rawBody, String requestId) {
        long other = friendOrFail(me, name);
        String body = rawBody == null ? "" : rawBody.strip();
        if (body.isEmpty()) throw new RegraNegocioException("Escreva uma mensagem.");
        if (body.length() > MAX_BODY) throw new RegraNegocioException("Mensagem longa demais (máximo " + MAX_BODY + " caracteres).");
        String rid = requestId != null && requestId.matches("[A-Za-z0-9-]{8,36}") ? requestId : null;
        if (rid != null) {
            Map<String, Object> again = existing(me, myLogin, other, rid);
            if (again != null) return again;
        }
        limit("msg:" + me, 30, 60_000L, "Você está mandando mensagens rápido demais. Aguarde um pouco.");
        MapSqlParameterSource p = new MapSqlParameterSource("me", me).addValue("o", other).addValue("b", body).addValue("rid", rid);
        try {
            jdbc.update("INSERT INTO launcher_message (from_id, to_id, body, request_id) VALUES (:me, :o, :b, :rid)", p);
        } catch (DuplicateKeyException e) {
            Map<String, Object> again = existing(me, myLogin, other, rid);
            if (again != null) return again;
            throw e;
        }
        Long id = jdbc.queryForObject("SELECT MAX(id) FROM launcher_message WHERE from_id = :me AND to_id = :o", p, Long.class);
        return messageById(me, myLogin, other, id);
    }

    public Map<String, Object> read(long me, String name, long cursor) {
        long other = friendOrFail(me, name);
        jdbc.update("UPDATE launcher_message SET read_at = NOW() WHERE to_id = :me AND from_id = :o AND id <= :c AND read_at IS NULL",
                new MapSqlParameterSource("me", me).addValue("o", other).addValue("c", cursor));
        return Map.of("ok", true);
    }

    private Map<String, Object> existing(long me, String myLogin, long other, String rid) {
        if (rid == null) return null;
        List<Long> ids = jdbc.queryForList("SELECT id FROM launcher_message WHERE from_id = :me AND request_id = :rid",
                new MapSqlParameterSource("me", me).addValue("rid", rid), Long.class);
        return ids.isEmpty() ? null : messageById(me, myLogin, other, ids.get(0));
    }

    private Map<String, Object> messageById(long me, String myLogin, long other, Long id) {
        String key = identities(Set.of(other)).get(other).key();
        Map<String, Object> m = jdbc.queryForObject("SELECT id, from_id, body, created_at, read_at FROM launcher_message WHERE id = :id",
                new MapSqlParameterSource("id", id), (rs, i) -> message(rs.getLong("id"), rs.getLong("from_id") == me, myLogin, key,
                        rs.getString("body"), rs.getTimestamp("created_at"), rs.getTimestamp("read_at")));
        return Map.of("message", m);
    }

    private static Map<String, Object> message(long id, boolean mine, String myLogin, String otherKey, String body, Timestamp at, Timestamp read) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("from", mine ? myLogin : otherKey);
        m.put("mine", mine);
        m.put("body", body);
        m.put("attachments", List.of());
        m.put("createdAt", at == null ? null : ISO.format(at.toInstant()));
        m.put("read", read != null);
        return m;
    }

    // ---- quem é quem -----------------------------------------------------------------------------------------

    /** Personagem principal (chave) e personagem online de cada conta. Conta sem personagem vira "#id". */
    Map<Long, Identity> identities(Collection<Long> ids) {
        Map<Long, Identity> out = new HashMap<>();
        if (ids.isEmpty()) return out;
        Map<Long, String> main = new HashMap<>();
        Map<Long, Map<String, Object>> online = new HashMap<>();
        jdbc.query("SELECT account, name, level, class, zone, online FROM " + characters + ".characters "
                        + "WHERE account IN (:ids) AND deleteDate IS NULL ORDER BY level DESC, totaltime DESC, guid",
                new MapSqlParameterSource("ids", ids), rs -> {
                    long account = rs.getLong("account");
                    main.putIfAbsent(account, rs.getString("name"));
                    if (rs.getInt("online") == 1 && !online.containsKey(account)) {
                        Map<String, Object> c = new LinkedHashMap<>();
                        c.put("characterName", rs.getString("name"));
                        c.put("level", rs.getInt("level"));
                        c.put("className", data.className(rs.getInt("class")));
                        c.put("zone", data.zone(rs.getInt("zone")));
                        online.put(account, c);
                    }
                });
        for (Long id : ids) out.put(id, new Identity(id, main.getOrDefault(id, "#" + id), online.get(id)));
        return out;
    }

    private static Map<String, Object> person(Identity who) {
        Map<String, Object> e = new LinkedHashMap<>();
        e.put("username", who.key());
        e.put("displayName", who.key());
        e.put("tag", who.key());
        e.put("avatarUrl", "");
        return e;
    }

    private String presenceOf(Identity who) {
        if (who.current() != null) return "online";
        Seen s = seen.get(who.accountId());
        if (s == null || System.currentTimeMillis() - s.at() > ONLINE_WINDOW_MS) return "offline";
        return s.presence();
    }

    /** Conta dona de um personagem (qualquer personagem vivo, nunca bot). */
    private long findByCharacter(long me, String raw) {
        String name = raw == null ? "" : raw.strip();
        if (name.startsWith("@")) name = name.substring(1);
        if (name.startsWith("#")) return findRelated(me, name);
        if (name.isEmpty() || name.length() > 12) throw new RegraNegocioException("Digite o nome de um personagem.");
        name = wowName(name); // characters.name é case-sensitive (utf8mb4_bin) e o jogo guarda "Nyne"
        List<Long> found = jdbc.queryForList("SELECT c.account FROM " + characters + ".characters c JOIN account a ON a.id = c.account "
                        + "WHERE c.name = :n AND c.deleteDate IS NULL AND a.username NOT LIKE :bot LIMIT 1",
                new MapSqlParameterSource("n", name).addValue("bot", BOT), Long.class);
        if (found.isEmpty()) throw new RegraNegocioException("Personagem \"" + name + "\" não encontrado.");
        return found.get(0);
    }

    /** Igual, mas também aceita "#id" de quem já tem amizade ou pedido com você (conta sem personagem). */
    private long findRelated(long me, String raw) {
        String name = raw == null ? "" : raw.strip();
        if (name.startsWith("@")) name = name.substring(1);
        if (name.startsWith("#") && name.substring(1).matches("\\d{1,10}")) {
            long id = Long.parseLong(name.substring(1));
            if (isFriend(me, id) || hasRequest(me, id) || hasRequest(id, me)) return id;
            throw new RegraNegocioException("Jogador não encontrado.");
        }
        return findByCharacter(me, name);
    }

    private long friendOrFail(long me, String name) {
        String n = name == null ? "" : name.strip();
        if (n.toLowerCase(Locale.ROOT).startsWith("dm:")) n = n.substring(3);
        if (n.startsWith("@")) n = n.substring(1);
        // A janela de chat manda o nome em minúsculas ("dm:nyne"): procura primeiro entre os amigos, sem diferenciar maiúsculas.
        List<Long> friendIds = jdbc.queryForList("SELECT friend_id FROM launcher_friend WHERE account_id = :me",
                new MapSqlParameterSource("me", me), Long.class);
        for (Identity f : identities(friendIds).values()) {
            if (f.key().equalsIgnoreCase(n)) return f.accountId();
        }
        long other = findRelated(me, n);
        if (!isFriend(me, other)) throw new RegraNegocioException("Vocês ainda não são amigos.");
        return other;
    }

    /** Nome no formato do jogo: primeira letra maiúscula, o resto minúsculo ("nYNE" -> "Nyne"). */
    static String wowName(String raw) {
        String n = raw == null ? "" : raw.strip();
        if (n.isEmpty()) return n;
        int first = n.offsetByCodePoints(0, 1);
        return n.substring(0, first).toUpperCase(Locale.ROOT) + n.substring(first).toLowerCase(Locale.ROOT);
    }

    private boolean isFriend(long a, long b) {
        return count2("SELECT COUNT(*) FROM launcher_friend WHERE account_id = :a AND friend_id = :b", a, b) > 0;
    }

    private boolean hasRequest(long from, long to) {
        return count2("SELECT COUNT(*) FROM launcher_friend_request WHERE from_id = :a AND to_id = :b", from, to) > 0;
    }

    private int count(String sql, long me) {
        Integer n = jdbc.queryForObject(sql, new MapSqlParameterSource("me", me), Integer.class);
        return n == null ? 0 : n;
    }

    private int count2(String sql, long a, long b) {
        Integer n = jdbc.queryForObject(sql, new MapSqlParameterSource("a", a).addValue("b", b), Integer.class);
        return n == null ? 0 : n;
    }

    private void limit(String key, int max, long windowMs, String message) {
        long now = System.currentTimeMillis();
        if (limits.size() > 50_000) limits.clear();
        Deque<Long> hits = limits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (hits) {
            while (!hits.isEmpty() && now - hits.peekFirst() > windowMs) hits.pollFirst();
            if (hits.size() >= max) throw new RegraNegocioException(message);
            hits.addLast(now);
        }
    }
}
