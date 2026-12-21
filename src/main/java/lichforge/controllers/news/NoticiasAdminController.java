package lichforge.controllers.news;

import lichforge.domain.auth.Account;
import lichforge.domain.auth.Notice;
import lichforge.infra.security.AdminAccess;
import lichforge.services.news.NoticiasService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Painel de notícias dos GMs (nível 2 ou mais em account_access).
 * O SecurityConfig já barra quem não é ROLE_ADMIN; aqui confere de novo por segurança.
 */
@RestController
@RequestMapping("/site/wotlk/admin/noticias")
public class NoticiasAdminController {

    private static final Logger log = LoggerFactory.getLogger(NoticiasAdminController.class);

    private final NoticiasService service;
    private final AdminAccess adminAccess;

    public NoticiasAdminController(NoticiasService service, AdminAccess adminAccess) {
        this.service = service;
        this.adminAccess = adminAccess;
    }

    @GetMapping
    public ResponseEntity<?> lista() {
        Account gm = gm();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("discordConfigurado", service.discordConfigurado());
        m.put("imagensConfiguradas", service.r2Configurado());
        m.put("itens", service.todas().stream().map(service::admin).toList());
        log.debug("painel de noticias aberto por {}", gm.getUsername());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(m);
    }

    @PostMapping
    public ResponseEntity<?> criar(@RequestBody NoticiasService.Pedido pedido) {
        Account gm = gm();
        try {
            Notice n = service.criar(pedido, gm);
            log.info("noticia {} criada por {} ({})", n.getId(), gm.getUsername(), n.getStatus());
            return ResponseEntity.status(HttpStatus.CREATED).body(service.admin(n));
        } catch (IllegalArgumentException e) {
            return erro(e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> atualizar(@PathVariable("id") long id, @RequestBody NoticiasService.Pedido pedido) {
        Account gm = gm();
        try {
            Notice n = service.atualizar(id, pedido, gm);
            log.info("noticia {} editada por {} ({})", n.getId(), gm.getUsername(), n.getStatus());
            return ResponseEntity.ok(service.admin(n));
        } catch (IllegalArgumentException e) {
            return erro(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> apagar(@PathVariable("id") long id) {
        Account gm = gm();
        service.apagar(id);
        log.info("noticia {} apagada por {}", id, gm.getUsername());
        return ResponseEntity.ok(Map.of("message", "Notícia apagada"));
    }

    @PostMapping("/{id}/discord")
    public ResponseEntity<?> discord(@PathVariable("id") long id) {
        gm();
        try {
            if (!service.discordConfigurado()) return erro("Discord não configurado (DISCORD_NOTICIAS_WEBHOOK na Railway)");
            return service.reenviarDiscord(id)
                    ? ResponseEntity.ok(Map.of("message", "Enviada ao Discord"))
                    : erro("O Discord não aceitou. Confira o webhook.");
        } catch (IllegalArgumentException e) {
            return erro(e.getMessage());
        }
    }

    @PostMapping(value = "/imagem", consumes = "multipart/form-data")
    public ResponseEntity<?> imagem(@RequestParam("arquivo") MultipartFile arquivo) {
        Account gm = gm();
        try {
            String url = service.enviarImagem(arquivo);
            log.info("imagem de noticia enviada por {}: {}", gm.getUsername(), url);
            return ResponseEntity.ok(Map.of("url", url));
        } catch (IllegalArgumentException e) {
            return erro(e.getMessage());
        } catch (Exception e) {
            log.warn("falha ao enviar imagem ao R2: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("message", "Não foi possível enviar a imagem agora"));
        }
    }

    private Account gm() {
        Object p = SecurityContextHolder.getContext().getAuthentication() == null ? null
                : SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof Account conta && adminAccess.isAdmin(conta.getId())) return conta;
        throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Somente GMs");
    }

    private static ResponseEntity<?> erro(String msg) {
        return ResponseEntity.badRequest().body(Map.of("message", msg));
    }
}
