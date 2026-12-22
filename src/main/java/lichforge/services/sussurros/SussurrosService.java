package lichforge.services.sussurros;

import lichforge.domain.auth.Account;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sussurros dos jogadores para os bots (tabela lf_bot_sussurros do banco characters).
 * O worldserver grava o que o jogador sussurra (direction = 'in') e entrega as respostas
 * que o GM escreve aqui (direction = 'out', status 'pending' -> 'delivered' ou 'failed').
 */
@Service
public class SussurrosService {

    private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");
    private static final int MAX_BYTES = 255;   // limite do sussurro no WoW

    private final JdbcTemplate jdbc;

    public SussurrosService(@Qualifier("charactersDataSource") DataSource dataSource) {
        this.jdbc = new JdbcTemplate(dataSource);
    }

    private static String iso(Number unix) {
        return unix == null ? null : Instant.ofEpochSecond(unix.longValue()).atZone(BRASILIA).toOffsetDateTime().toString();
    }

    private static boolean online(Object v) {
        return v instanceof Number n && n.intValue() != 0;
    }

    public int novas() {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM lf_bot_sussurros WHERE direction = 'in' AND status = 'new'", Integer.class);
        return n == null ? 0 : n;
    }

    /** Uma linha por par jogador + bot, a conversa mais recente primeiro. */
    public List<Map<String, Object>> conversas() {
        String sql = """
                SELECT c.player_guid, c.bot_guid, c.novas, u.player_name, u.bot_name, u.message, u.direction,
                       u.status, u.created_at,
                       (SELECT ch.online FROM characters ch WHERE ch.guid = c.bot_guid) AS bot_online,
                       (SELECT ch.online FROM characters ch WHERE ch.guid = c.player_guid) AS player_online
                FROM (SELECT player_guid, bot_guid, MAX(id) AS ultimo,
                             SUM(direction = 'in' AND status = 'new') AS novas
                      FROM lf_bot_sussurros GROUP BY player_guid, bot_guid
                      ORDER BY ultimo DESC LIMIT 100) c
                JOIN lf_bot_sussurros u ON u.id = c.ultimo
                ORDER BY c.ultimo DESC
                """;
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : jdbc.queryForList(sql)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("jogadorGuid", ((Number) r.get("player_guid")).longValue());
            m.put("jogadorNome", r.get("player_name"));
            m.put("jogadorOnline", online(r.get("player_online")));
            m.put("botGuid", ((Number) r.get("bot_guid")).longValue());
            m.put("botNome", r.get("bot_name"));
            m.put("botOnline", online(r.get("bot_online")));
            m.put("novas", r.get("novas") == null ? 0 : ((Number) r.get("novas")).intValue());
            m.put("ultimaMensagem", r.get("message"));
            m.put("ultimaDirecao", "in".equals(r.get("direction")) ? "jogador" : "bot");
            m.put("ultimaEm", iso((Number) r.get("created_at")));
            out.add(m);
        }
        return out;
    }

    /** Mensagens de uma conversa (as últimas 200) e marca as novas como lidas. */
    public Map<String, Object> conversa(long jogadorGuid, long botGuid) {
        List<Map<String, Object>> linhas = jdbc.queryForList("""
                SELECT * FROM (SELECT id, direction, message, status, error, gm_name, created_at, player_name, bot_name
                               FROM lf_bot_sussurros WHERE player_guid = ? AND bot_guid = ?
                               ORDER BY id DESC LIMIT 200) t ORDER BY id
                """, jogadorGuid, botGuid);
        if (linhas.isEmpty()) return null;

        jdbc.update("UPDATE lf_bot_sussurros SET status = 'read' "
                + "WHERE player_guid = ? AND bot_guid = ? AND direction = 'in' AND status = 'new'", jogadorGuid, botGuid);

        Map<String, Object> ultima = linhas.get(linhas.size() - 1);
        List<Map<String, Object>> msgs = new ArrayList<>();
        for (Map<String, Object> r : linhas) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ((Number) r.get("id")).longValue());
            m.put("de", "in".equals(r.get("direction")) ? "jogador" : "bot");
            m.put("texto", r.get("message"));
            m.put("status", r.get("status"));
            m.put("erro", r.get("error"));
            m.put("gm", r.get("gm_name"));
            m.put("em", iso((Number) r.get("created_at")));
            msgs.add(m);
        }
        Map<String, Integer> online = new LinkedHashMap<>();
        for (Map<String, Object> r : jdbc.queryForList(
                "SELECT guid, online FROM characters WHERE guid IN (?, ?)", jogadorGuid, botGuid)) {
            online.put(String.valueOf(((Number) r.get("guid")).longValue()), ((Number) r.get("online")).intValue());
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("jogadorGuid", jogadorGuid);
        m.put("jogadorNome", ultima.get("player_name"));
        m.put("jogadorOnline", online.getOrDefault(String.valueOf(jogadorGuid), 0) != 0);
        m.put("botGuid", botGuid);
        m.put("botNome", ultima.get("bot_name"));
        m.put("botOnline", online.getOrDefault(String.valueOf(botGuid), 0) != 0);
        m.put("mensagens", msgs);
        return m;
    }

    public record Resposta(Long jogadorGuid, Long botGuid, String texto) {}

    /** Guarda a resposta; o worldserver faz o bot sussurrar em até alguns segundos. */
    public Map<String, Object> responder(Resposta r, Account gm) {
        if (r == null || r.jogadorGuid() == null || r.botGuid() == null) throw new IllegalArgumentException("Conversa inválida");
        String texto = r.texto() == null ? "" : r.texto().replaceAll("[\\r\\n\\t]+", " ").strip();
        if (texto.isEmpty()) throw new IllegalArgumentException("Escreva a mensagem");
        if (texto.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES)
            throw new IllegalArgumentException("Mensagem muito longa (o WoW aceita até 255 caracteres)");

        // Só responde conversas que existem: o jogador precisa ter sussurrado para esse bot antes
        List<Map<String, Object>> conv = jdbc.queryForList(
                "SELECT player_name, bot_name, player_account FROM lf_bot_sussurros "
                        + "WHERE player_guid = ? AND bot_guid = ? AND direction = 'in' ORDER BY id DESC LIMIT 1",
                r.jogadorGuid(), r.botGuid());
        if (conv.isEmpty()) throw new IllegalArgumentException("Esse jogador nunca sussurrou para esse bot");
        Map<String, Object> c = conv.get(0);

        jdbc.update("""
                INSERT INTO lf_bot_sussurros (bot_guid, bot_name, player_guid, player_name, player_account, direction,
                                              message, status, gm_account, gm_name, created_at)
                VALUES (?, ?, ?, ?, ?, 'out', ?, 'pending', ?, ?, UNIX_TIMESTAMP())
                """, r.botGuid(), c.get("bot_name"), r.jogadorGuid(), c.get("player_name"), c.get("player_account"),
                texto, gm.getId(), gm.getUsername());
        jdbc.update("UPDATE lf_bot_sussurros SET status = 'read' "
                + "WHERE player_guid = ? AND bot_guid = ? AND direction = 'in' AND status = 'new'", r.jogadorGuid(), r.botGuid());
        return conversa(r.jogadorGuid(), r.botGuid());
    }
}
