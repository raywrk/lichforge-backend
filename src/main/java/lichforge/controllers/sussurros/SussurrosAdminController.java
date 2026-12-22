package lichforge.controllers.sussurros;

import lichforge.domain.auth.Account;
import lichforge.infra.security.AdminAccess;
import lichforge.services.sussurros.SussurrosService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Painel: sussurros dos jogadores para os bots, respondidos pelos GMs (nível 2 ou mais).
 * O SecurityConfig já barra quem não é ROLE_ADMIN em /site/wotlk/admin/**; aqui confere de novo.
 */
@RestController
@RequestMapping("/site/wotlk/admin/sussurros")
public class SussurrosAdminController {

    private static final Logger log = LoggerFactory.getLogger(SussurrosAdminController.class);

    private final SussurrosService service;
    private final AdminAccess adminAccess;

    public SussurrosAdminController(SussurrosService service, AdminAccess adminAccess) {
        this.service = service;
        this.adminAccess = adminAccess;
    }

    @GetMapping
    public ResponseEntity<?> conversas() {
        gm();
        try {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("novas", service.novas());
            m.put("conversas", service.conversas());
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(m);
        } catch (DataAccessException e) {
            return semTabela(e);
        }
    }

    @GetMapping("/novas")
    public ResponseEntity<?> novas() {
        gm();
        try {
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("novas", service.novas()));
        } catch (DataAccessException e) {
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("novas", 0));
        }
    }

    @GetMapping("/conversa")
    public ResponseEntity<?> conversa(@RequestParam("jogador") long jogador, @RequestParam("bot") long bot) {
        gm();
        try {
            Map<String, Object> c = service.conversa(jogador, bot);
            if (c == null) return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Conversa não encontrada"));
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(c);
        } catch (DataAccessException e) {
            return semTabela(e);
        }
    }

    @PostMapping("/responder")
    public ResponseEntity<?> responder(@RequestBody SussurrosService.Resposta resposta) {
        Account gm = gm();
        try {
            Map<String, Object> c = service.responder(resposta, gm);
            log.info("sussurro respondido por {} (bot {} -> jogador {})", gm.getUsername(),
                    resposta.botGuid(), resposta.jogadorGuid());
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(c);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (DataAccessException e) {
            return semTabela(e);
        }
    }

    private ResponseEntity<?> semTabela(DataAccessException e) {
        log.warn("sussurros: erro no banco characters: {}", e.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("message",
                "Sussurros indisponíveis: confira se a tabela lf_bot_sussurros foi criada no banco characters."));
    }

    private Account gm() {
        Object p = SecurityContextHolder.getContext().getAuthentication() == null ? null
                : SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof Account conta && adminAccess.isAdmin(conta.getId())) return conta;
        throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Somente GMs");
    }
}
