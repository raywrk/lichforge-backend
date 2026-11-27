package lichforge.controllers.auth;

import lichforge.domain.auth.Account;
import lichforge.dto.ErrorResponse;
import lichforge.dto.ForgotPasswordRequest;
import lichforge.dto.LoginDesktopRequestDTO;
import lichforge.dto.LoginRequestDTO;
import lichforge.dto.LoginResponseDTO;
import lichforge.dto.SuccessResponse;
import lichforge.exceptions.RegraNegocioException;
import lichforge.infra.security.TokenService;
import lichforge.services.auth.AccountService;
import lichforge.services.auth.AccountVipService;
import lichforge.services.auth.TurnstileShopService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.format.DateTimeFormatter;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AccountService accountService;
    private final AccountVipService accountVipService;
    private final TokenService tokenService;
    private final TurnstileShopService turnstileService;

    /** /site/wotlk/login é a rota usada pelo front; /auth/login fica para clients antigos. */
    @PostMapping({"/auth/login", "/site/wotlk/login"})
    public ResponseEntity<?> login(@RequestBody LoginRequestDTO body) {
        if (!turnstileService.validate(body.captchaToken())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse("Captcha inválido."));
        }

        Account account;
        try {
            account = accountService.authenticate(body.login(), body.password());
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErrorResponse("Usuário ou senha incorretos."));
        } catch (RegraNegocioException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ErrorResponse(e.getMessage()));
        }

        return ResponseEntity.ok(toResponse(account, tokenService.generateToken(account)));
    }

    @PostMapping("/auth/forgot-password")
    public ResponseEntity<SuccessResponse> forgotPassword(@RequestBody ForgotPasswordRequest request) throws Exception {
        return ResponseEntity.ok(new SuccessResponse(accountService.forgotPassword(request)));
    }

    /** Login sem captcha, usado pelo launcher desktop. */
    @PostMapping("/auth/login-desktop")
    public ResponseEntity<?> loginDesktop(@RequestBody LoginDesktopRequestDTO body) {
        Account account;
        try {
            account = accountService.authenticate(body.login(), body.password());
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErrorResponse("Usuário ou senha incorretos."));
        } catch (RegraNegocioException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ErrorResponse(e.getMessage()));
        }

        return ResponseEntity.ok(toResponse(account, tokenService.generateToken(account)));
    }

    private LoginResponseDTO toResponse(Account account, String token) {
        String createdAt = account.getJoindate() == null
                ? null
                : account.getJoindate().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        return new LoginResponseDTO(
                account.getId(),
                account.getUsername(),
                token,
                account.getId(),
                new LoginResponseDTO.AccountSummary(
                        account.getUsername(),
                        account.getEmail(),
                        accountVipService.getVipDays(account.getId()),
                        createdAt
                )
        );
    }
}
