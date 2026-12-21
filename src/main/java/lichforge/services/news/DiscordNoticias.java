package lichforge.services.news;

import com.fasterxml.jackson.databind.ObjectMapper;
import lichforge.domain.auth.Notice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Posta a notícia num canal do Discord pelo webhook (variável DISCORD_NOTICIAS_WEBHOOK na Railway).
 * Sem webhook configurado, não faz nada.
 */
@Service
public class DiscordNoticias {

    private static final Logger log = LoggerFactory.getLogger(DiscordNoticias.class);

    private final String webhook;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public DiscordNoticias(@Value("${discord.noticias.webhook:}") String webhook) {
        this.webhook = webhook.trim();
    }

    public boolean configurado() {
        return webhook.startsWith("https://discord.com/api/webhooks/") || webhook.startsWith("https://discordapp.com/api/webhooks/");
    }

    /** true se o Discord aceitou. */
    public boolean enviar(Notice n, String linkNoticia) {
        if (!configurado()) return false;
        try {
            Map<String, Object> embed = new LinkedHashMap<>();
            embed.put("title", corta(n.getTitle(), 256));
            embed.put("description", corta(n.getSummary() == null || n.getSummary().isBlank() ? n.getBody() : n.getSummary(), 3500));
            embed.put("url", linkNoticia);
            embed.put("color", 0x5BC0FF);
            if (n.getImagePath() != null && n.getImagePath().startsWith("https://")) {
                embed.put("image", Map.of("url", n.getImagePath()));
            }
            embed.put("footer", Map.of("text", "LichForge" + (n.getCategory() == null || n.getCategory().isBlank() ? "" : " · " + n.getCategory())));
            if (n.getPublishedAt() != null) {
                embed.put("timestamp", n.getPublishedAt().atZone(ZoneId.of("America/Sao_Paulo")).toInstant().toString());
            }
            Map<String, Object> corpo = new LinkedHashMap<>();
            corpo.put("username", "LichForge");
            corpo.put("embeds", List.of(embed));
            corpo.put("allowed_mentions", Map.of("parse", List.of()));

            HttpRequest req = HttpRequest.newBuilder(URI.create(webhook))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(corpo)))
                    .build();
            HttpResponse<String> r = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() / 100 == 2) return true;
            log.warn("Discord recusou a notícia {} (HTTP {})", n.getId(), r.statusCode());
        } catch (Exception e) {
            log.warn("Falha ao enviar a notícia {} ao Discord: {}", n.getId(), e.getMessage());
        }
        return false;
    }

    private static String corta(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
