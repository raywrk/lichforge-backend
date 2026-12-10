package lichforge.controllers.characters;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import lichforge.domain.auth.Account;
import lichforge.dto.ChangePasswordRequest;
import lichforge.dto.ErrorResponse;
import lichforge.dto.ForgotPasswordRequest;
import lichforge.dto.RegisterRequest;
import lichforge.dto.SuccessResponse;
import lichforge.dto.VipCheckoutRequest;
import lichforge.dto.VipPackageResponse;
import lichforge.exceptions.RegraNegocioException;
import lichforge.services.auth.AccountService;
import lichforge.services.auth.AccountVipService;
import lichforge.services.auth.PaymentService;
import lichforge.services.auth.ReferralService;
import lichforge.services.characters.PlayerCharacterService;
import lichforge.services.characters.RankingService;
import lichforge.services.characters.UnstuckService;
import org.springframework.http.CacheControl;
import org.springframework.web.bind.annotation.PathVariable;
import lombok.extern.slf4j.Slf4j;

import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@RestController
@RequestMapping("/site")
@RequiredArgsConstructor
public class SiteController {

    private final AccountService service;
    private final AccountVipService accountVipService;
    private final PlayerCharacterService playerCharacterService;
    private final ReferralService referralService;
    private final PaymentService paymentService;
    private final RankingService rankingService;
    private final UnstuckService unstuckService;

    @PostMapping("/wotlk/register")
    public ResponseEntity<?> registerNew(@RequestBody RegisterRequest request, HttpServletRequest httpRequest) {
        try {
            String message = service.register(request, getClientIp(httpRequest));
            return ResponseEntity.status(HttpStatus.CREATED).body(new SuccessResponse(message));
        } catch (RegraNegocioException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Erro inesperado: " + e.getMessage()));
        }
    }

    @GetMapping("/wotlk/confirm")
    public ResponseEntity<?> confirm(@RequestParam("token") String token) {
        try {
            return ResponseEntity.ok(new SuccessResponse(service.confirmAccount(token)));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(e.getMessage()));
        }
    }

    @GetMapping("/wotlk/account")
    public ResponseEntity<?> account() {
        Account account = currentAccount();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", account.getUsername());
        body.put("email", account.getEmail());
        body.put("vipDays", accountVipService.getVipDays(account.getId()));
        body.put("createdAt", account.getJoindate() == null
                ? null
                : account.getJoindate().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        return ResponseEntity.ok(body);
    }

    @GetMapping("/wotlk/account/characters")
    public ResponseEntity<?> characters() {
        return ResponseEntity.ok(playerCharacterService.listByAccount(currentAccount().getId()));
    }

    /**
     * Destrava um personagem da conta logada: leva para a pedra de regresso e ressuscita se estiver morto.
     * Só com o personagem deslogado; há uma espera entre usos (unstuck.cooldown-minutes).
     */
    @PostMapping("/wotlk/account/characters/{guid}/unstuck")
    public ResponseEntity<?> unstuck(@PathVariable("guid") long guid) {
        Account account = currentAccount();
        try {
            UnstuckService.Result r = unstuckService.unstuck(account.getId(), guid);
            return ResponseEntity.ok(Map.of("message", r.message(), "revived", r.revived()));
        } catch (RegraNegocioException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            log.error("Falha no unstuck do personagem {}", guid, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Não foi possível destravar agora. Tente de novo em instantes."));
        }
    }

    /** Código, link e estatísticas de indicação da conta logada. */
    @GetMapping("/wotlk/referral/me")
    public ResponseEntity<?> referralMe() {
        try {
            return ResponseEntity.ok(referralService.me(currentAccount().getId()));
        } catch (RegraNegocioException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Erro inesperado: " + e.getMessage()));
        }
    }

    /** Checa um ?ref= antes do cadastro, sem exigir login. */
    @GetMapping("/wotlk/referral/validate")
    public ResponseEntity<?> referralValidate(@RequestParam("code") String code) {
        return ResponseEntity.ok(referralService.validate(code));
    }

    /** Pacotes VIP à venda. Público: a página mostra os preços mesmo antes do login. */
    @GetMapping("/wotlk/vip/packages")
    public ResponseEntity<List<VipPackageResponse>> vipPackages() {
        return ResponseEntity.ok(paymentService.listActivePackages());
    }

    /**
     * Rankings públicos: 1v1, 2v2, 3v3, kills e guilds. Lista fixa (top 50) guardada em memória;
     * o Cache-Control deixa o navegador e o Cloudflare segurarem a resposta pelo mesmo tempo.
     */
    @GetMapping("/wotlk/ranking/{type}")
    public ResponseEntity<?> ranking(@PathVariable("type") String type) {
        if (!RankingService.TYPES.contains(type)) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Ranking desconhecido."));
        }
        try {
            return ResponseEntity.ok()
                    .cacheControl(CacheControl.maxAge(rankingService.cacheSeconds(), TimeUnit.SECONDS).cachePublic())
                    .body(rankingService.get(type));
        } catch (Exception e) {
            log.error("Falha ao montar o ranking {}", type, e);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ErrorResponse("O ranking não está disponível agora."));
        }
    }

    /** Abre o pagamento no Mercado Pago para a conta logada e devolve o endereço do checkout. */
    @PostMapping("/wotlk/account/vip/checkout")
    public ResponseEntity<?> vipCheckout(@RequestBody VipCheckoutRequest request) {
        try {
            String initPoint = paymentService.createPayment(currentAccount().getId(),
                    request == null ? null : request.packageId());
            return ResponseEntity.ok(Map.of("initPoint", initPoint));
        } catch (RegraNegocioException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(e.getMessage()));
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.error("Falha ao abrir o pagamento VIP", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Não foi possível abrir o pagamento agora. Tente de novo em instantes."));
        }
    }

    @PostMapping("/wotlk/account/password")
    public ResponseEntity<?> changePassword(@RequestBody ChangePasswordRequest request) {
        try {
            service.changePassword(currentAccount().getId(), request.currentPassword(), request.newPassword());
            return ResponseEntity.ok(new SuccessResponse("Senha alterada com sucesso."));
        } catch (RegraNegocioException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(e.getMessage()));
        }
    }

    @PostMapping("/wotlk/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody ForgotPasswordRequest request) {
        try {
            return ResponseEntity.ok(new SuccessResponse(service.forgotPassword(request)));
        } catch (RegraNegocioException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Erro inesperado: " + e.getMessage()));
        }
    }

    private Account currentAccount() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Account account)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessão expirada");
        }
        return account;
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
