package lichforge.controllers.launcher;

import lichforge.domain.auth.Account;
import lichforge.exceptions.RegraNegocioException;
import lichforge.services.launcher.LauncherSocialService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Amigos e chat do launcher. Tudo exige o token do /auth/login-desktop.
 * Grupos, imagens e denúncias não existem aqui: capabilities diz isso ao launcher, que esconde esses botões.
 */
@RestController
@RequestMapping("/launcher/v1/social")
@RequiredArgsConstructor
public class LauncherSocialController {

    private final LauncherSocialService social;

    @PostMapping("/heartbeat")
    public ResponseEntity<?> heartbeat(@RequestBody(required = false) Map<String, Object> body) {
        Account me = me();
        String presence = body == null || body.get("presence") == null ? null : String.valueOf(body.get("presence"));
        return run(() -> body == null || body.isEmpty() ? social.feed(me.getId()) : social.heartbeat(me.getId(), presence));
    }

    @GetMapping("/discover")
    public ResponseEntity<?> discover(@RequestParam(value = "q", required = false) String q) {
        return run(() -> social.discover(me().getId(), q));
    }

    @PostMapping("/friends")
    public ResponseEntity<?> addFriend(@RequestBody Map<String, Object> body) {
        return run(() -> social.request(me().getId(), text(body, "username")));
    }

    @PostMapping("/friends/accept")
    public ResponseEntity<?> accept(@RequestBody Map<String, Object> body) {
        return run(() -> social.accept(me().getId(), text(body, "username")));
    }

    @PostMapping("/friends/{name}")
    public ResponseEntity<?> updateFriend(@PathVariable("name") String name, @RequestBody(required = false) Map<String, Object> body) {
        return run(() -> social.update(me().getId(), name, body));
    }

    @DeleteMapping("/friends/{name}")
    public ResponseEntity<?> removeFriend(@PathVariable("name") String name) {
        return run(() -> social.remove(me().getId(), name));
    }

    @GetMapping("/profiles/{name}")
    public ResponseEntity<?> profile(@PathVariable("name") String name) {
        return run(() -> social.profile(me().getId(), name));
    }

    @GetMapping("/messages")
    public ResponseEntity<?> messages(@RequestParam("with") String with,
                                      @RequestParam(value = "since", required = false, defaultValue = "0") long since) {
        Account me = me();
        return run(() -> social.history(me.getId(), me.getUsername(), with, since, 0));
    }

    @PostMapping("/messages")
    public ResponseEntity<?> send(@RequestBody Map<String, Object> body) {
        Account me = me();
        return run(() -> social.send(me.getId(), me.getUsername(), text(body, "to"), text(body, "body"), text(body, "requestId")));
    }

    /** Janela de chat: history, send e read. Grupos ("group:...") não existem. */
    @PostMapping("/chat/op")
    public ResponseEntity<?> op(@RequestBody Map<String, Object> body) {
        Account me = me();
        String op = text(body, "op");
        String conversation = text(body, "conversation");
        if (conversation.startsWith("group:")) return error(HttpStatus.BAD_REQUEST, "Grupos ainda não estão disponíveis.");
        return switch (op) {
            case "history" -> run(() -> social.history(me.getId(), me.getUsername(), conversation, number(body, "since"), number(body, "before")));
            case "send" -> run(() -> social.send(me.getId(), me.getUsername(), conversation, text(body, "body"), text(body, "requestId")));
            case "read" -> run(() -> social.read(me.getId(), conversation, number(body, "cursor")));
            case "privacy" -> ResponseEntity.ok(Map.of("ok", true));
            case "attachmentMetadata" -> ResponseEntity.ok(Map.of("attachments", List.of()));
            default -> error(HttpStatus.BAD_REQUEST, "Isso ainda não está disponível no chat do LichForge.");
        };
    }

    @GetMapping("/chat/capabilities")
    public Map<String, Object> capabilities() {
        return Map.of(
                "productName", "LichForge",
                "features", Map.of("attachments", false, "groups", false, "characterPresence", false),
                "media", Map.of("MaxAttachmentsPerMessage", 0, "MaxUploadBytes", 0, "Formats", List.of()),
                "branding", Map.of());
    }

    @GetMapping("/groups")
    public Map<String, Object> groups() {
        return Map.of("groups", List.of());
    }

    // ---- apoio -----------------------------------------------------------------------------------------------

    private static ResponseEntity<?> run(Supplier<Map<String, Object>> action) {
        try {
            return ResponseEntity.ok(action.get());
        } catch (RegraNegocioException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    private static String text(Map<String, Object> body, String key) {
        Object v = body == null ? null : body.get(key);
        return v == null ? "" : String.valueOf(v);
    }

    private static long number(Map<String, Object> body, String key) {
        Object v = body == null ? null : body.get(key);
        if (v instanceof Number n) return n.longValue();
        try { return v == null ? 0 : Long.parseLong(String.valueOf(v)); } catch (NumberFormatException e) { return 0; }
    }

    private static ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }

    private static Account me() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Account account)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessão expirada");
        }
        return account;
    }
}
