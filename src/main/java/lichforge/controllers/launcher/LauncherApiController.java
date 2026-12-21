package lichforge.controllers.launcher;

import jakarta.servlet.http.HttpServletRequest;
import lichforge.domain.auth.Account;
import lichforge.exceptions.RegraNegocioException;
import lichforge.services.auth.AccountService;
import lichforge.services.launcher.LauncherApiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rotas do launcher desktop, no formato do antigo mod-launcher-api (/launcher/v1/...).
 * O login continua em /auth/login-desktop; o token dele vale para estas rotas.
 * info, armory e database são públicas; o resto exige o token.
 */
@Slf4j
@RestController
@RequestMapping("/launcher/v1")
@RequiredArgsConstructor
public class LauncherApiController {

    /** Buscas públicas (armory/database) por IP por minuto. O cache do serviço já segura repetições. */
    private static final int LOOKUPS_PER_MINUTE = 60;

    private final LauncherApiService launcher;
    private final AccountService accountService;
    private final Map<String, Deque<Long>> lookups = new ConcurrentHashMap<>();

    @GetMapping("/info")
    public Map<String, Object> info() {
        return launcher.info();
    }

    @GetMapping("/me")
    public Map<String, Object> me() {
        Account account = currentAccount();
        return Map.of("username", account.getUsername(), "email", account.getEmail() == null ? "" : account.getEmail());
    }

    @PostMapping("/logout")
    public Map<String, Object> logout() {
        return Map.of("ok", true); // o token é sem estado; o launcher só esquece ele
    }

    @GetMapping("/characters")
    public Map<String, Object> characters() {
        return launcher.characters(currentAccount().getId());
    }

    @GetMapping("/presence")
    public Map<String, Object> presence() {
        return launcher.presence(currentAccount().getId());
    }

    @PostMapping("/characters/{guid}/{action}")
    public ResponseEntity<?> characterAction(@PathVariable("guid") long guid, @PathVariable("action") String action,
                                             @RequestBody(required = false) Map<String, Object> body) {
        Account account = currentAccount();
        if (!"service".equals(action)) {
            return error(HttpStatus.FORBIDDEN, "Apagar ou restaurar personagem não está disponível pelo launcher.");
        }
        try {
            String service = body == null ? "" : String.valueOf(body.getOrDefault("service", ""));
            return ResponseEntity.ok(launcher.service(account.getId(), guid, service));
        } catch (RegraNegocioException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @PostMapping("/password")
    public ResponseEntity<?> password(@RequestBody Map<String, String> body) {
        try {
            accountService.changePassword(currentAccount().getId(), body.get("current"), body.get("new"));
            return ResponseEntity.ok(Map.of("ok", true));
        } catch (RegraNegocioException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @PostMapping("/email")
    public ResponseEntity<?> email() {
        return error(HttpStatus.FORBIDDEN, "Troque o e-mail pelo site do LichForge.");
    }

    @GetMapping("/armory")
    public ResponseEntity<?> armory(@RequestParam(value = "q", required = false) String q, HttpServletRequest request) {
        if (throttled(request)) return error(HttpStatus.TOO_MANY_REQUESTS, "Muitas buscas seguidas. Aguarde um pouco.");
        return ResponseEntity.ok(launcher.armory(q));
    }

    @GetMapping("/database")
    public ResponseEntity<?> database(@RequestParam(value = "q", required = false) String q,
                                      @RequestParam(value = "type", required = false) String type,
                                      HttpServletRequest request) {
        if (throttled(request)) return error(HttpStatus.TOO_MANY_REQUESTS, "Muitas buscas seguidas. Aguarde um pouco.");
        return ResponseEntity.ok(launcher.database(q, type));
    }

    private boolean throttled(HttpServletRequest request) {
        String ip = request.getHeader("CF-Connecting-IP");
        if (ip == null || ip.isBlank()) ip = request.getRemoteAddr();
        long now = System.currentTimeMillis();
        if (lookups.size() > 10_000) lookups.clear();
        Deque<Long> hits = lookups.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (hits) {
            while (!hits.isEmpty() && now - hits.peekFirst() > 60_000L) hits.pollFirst();
            if (hits.size() >= LOOKUPS_PER_MINUTE) return true;
            hits.addLast(now);
            return false;
        }
    }

    private static ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }

    private Account currentAccount() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Account account)) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessão expirada");
        }
        return account;
    }
}
