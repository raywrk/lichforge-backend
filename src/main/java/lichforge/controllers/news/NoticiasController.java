package lichforge.controllers.news;

import lichforge.domain.auth.Account;
import lichforge.domain.auth.Notice;
import lichforge.infra.security.AdminAccess;
import lichforge.services.news.NoticiasService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Notícias públicas: site, launcher e a página de compartilhar (WhatsApp/Discord). */
@RestController
public class NoticiasController {

    private final NoticiasService service;
    private final AdminAccess adminAccess;

    public NoticiasController(NoticiasService service, AdminAccess adminAccess) {
        this.service = service;
        this.adminAccess = adminAccess;
    }

    /** Lista para o site. */
    @GetMapping("/site/wotlk/noticias")
    public ResponseEntity<List<Map<String, Object>>> lista(@RequestParam(value = "limite", defaultValue = "20") int limite) {
        List<Map<String, Object>> itens = service.publicadas(limite).stream().map(service::publico).toList();
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(60, TimeUnit.SECONDS).cachePublic()).body(itens);
    }

    @GetMapping("/site/wotlk/noticias/{id}")
    public ResponseEntity<?> uma(@PathVariable("id") long id) {
        return service.publicada(id)
                .<ResponseEntity<?>>map(n -> ResponseEntity.ok()
                        .cacheControl(CacheControl.maxAge(60, TimeUnit.SECONDS).cachePublic())
                        .body(service.publico(n)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Notícia não encontrada")));
    }

    /** Feed do launcher (mesmo formato que o launcher já lê: { schemaVersion, items: [...] }). */
    @GetMapping("/launcher/v1/news.json")
    public ResponseEntity<Map<String, Object>> launcher() {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("schemaVersion", 1);
        corpo.put("items", service.publicadas(24).stream().map(service::publico).toList());
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(60, TimeUnit.SECONDS).cachePublic()).body(corpo);
    }

    /** Notas de atualização do launcher (notícias da categoria "Atualização"). */
    @GetMapping(value = "/launcher/v1/patchnotes.md", produces = "text/markdown;charset=UTF-8")
    public ResponseEntity<String> notas() {
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(60, TimeUnit.SECONDS).cachePublic())
                .body(service.notasDeAtualizacao());
    }

    /**
     * Página pequena com Open Graph: é o link que vai no WhatsApp e no Discord, para aparecer
     * a foto, o título e o resumo. Quem clica é levado para a notícia no site.
     */
    @GetMapping(value = "/site/wotlk/noticias/{id}/compartilhar", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> compartilhar(@PathVariable("id") long id) {
        Notice n = service.publicada(id).orElse(null);
        if (n == null) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .header("Location", service.siteUrl() + "/noticias").build();
        }
        String titulo = esc(n.getTitle());
        String resumo = esc(n.getSummary() == null ? "" : n.getSummary());
        String destino = esc(service.linkSite(n));
        String imagem = n.getImagePath() == null ? "" : esc(n.getImagePath());
        String html = """
                <!DOCTYPE html>
                <html lang="pt-BR"><head><meta charset="utf-8">
                <title>%1$s · LichForge</title>
                <meta name="description" content="%2$s">
                <meta property="og:type" content="article">
                <meta property="og:site_name" content="LichForge">
                <meta property="og:title" content="%1$s">
                <meta property="og:description" content="%2$s">
                <meta property="og:url" content="%3$s">
                %4$s
                <meta name="twitter:card" content="summary_large_image">
                <meta http-equiv="refresh" content="0; url=%3$s">
                <link rel="canonical" href="%3$s">
                </head><body style="background:#0b1220;color:#dbe9ff;font-family:sans-serif">
                <p><a href="%3$s" style="color:#7cc8ff">%1$s</a></p>
                </body></html>
                """.formatted(titulo, resumo, destino,
                imagem.isEmpty() ? "" : "<meta property=\"og:image\" content=\"" + imagem + "\">");
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(300, TimeUnit.SECONDS).cachePublic())
                .contentType(MediaType.TEXT_HTML).body(html);
    }

    /** O site pergunta se a conta logada é GM (para mostrar o painel). */
    @GetMapping("/site/wotlk/account/admin")
    public ResponseEntity<Map<String, Object>> souAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Object p = auth == null ? null : auth.getPrincipal();
        if (!(p instanceof Account conta)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        int nivel = adminAccess.gmLevel(conta.getId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("admin", nivel >= adminAccess.nivelMinimo());
        m.put("gmLevel", nivel);
        m.put("username", conta.getUsername());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(m);
    }

    private static String esc(String s) {
        return HtmlUtils.htmlEscape(s == null ? "" : s, "UTF-8");
    }
}
