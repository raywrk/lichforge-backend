package wrathbrasil.controllers.auth;

import org.springframework.web.bind.annotation.*;
import wrathbrasil.domain.auth.AccountWrathBrasil;
import wrathbrasil.domain.auth.Notice;
import wrathbrasil.dto.ForgotPasswordRequest;
import wrathbrasil.dto.LoginDesktopRequestDTO;
import wrathbrasil.dto.LoginRequestDTO;
import wrathbrasil.dto.ResponseDTO;
import wrathbrasil.exceptions.RegraNegocioException;
import wrathbrasil.infra.security.TokenService;
import wrathbrasil.repositories.auth.AccountWrathBrasilRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;

import org.springframework.security.crypto.password.PasswordEncoder;
import wrathbrasil.dto.SuccessResponse;
import wrathbrasil.services.auth.AccountWrathBrasilService;
import wrathbrasil.services.auth.TurnstileService;
import wrathbrasil.services.auth.TurnstileShopService;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AccountWrathBrasilRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final TurnstileShopService turnstileService;
    private final AccountWrathBrasilService accountService;

    @PostMapping("/login")
    public ResponseEntity login(@RequestBody LoginRequestDTO body){
        AccountWrathBrasil user = this.repository.findByEmail(body.email()).orElseThrow(() -> new RuntimeException("User not found"));
        if(!user.getConfirmed()){
            throw new RegraNegocioException("Conta não confirmada");
        }

        if (!turnstileService.validate(body.captchaToken())) {
            throw new IllegalArgumentException("Captcha inválido.");
        }

        if(passwordEncoder.matches(body.password(), user.getPasswordHash())) {
            String token = this.tokenService.generateToken(user);
            return ResponseEntity.ok(new ResponseDTO(user.getId(), user.getFullName(), token, user.getAccountId()));
        }
        return ResponseEntity.badRequest().build();
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<SuccessResponse> forgotPassword(@RequestBody ForgotPasswordRequest request) throws Exception {
        String message = accountService.forgotPassword(request);
        return ResponseEntity.ok(new SuccessResponse(message));
    }

//    @PostMapping("/login-desktop")
//    public ResponseEntity loginDesktop(@RequestBody LoginDesktopRequestDTO body){
//        AccountWrathBrasil user = this.repository.findByEmail(body.email()).orElseThrow(() -> new RuntimeException("User not found"));
//        if(!user.getConfirmed()){
//            throw new RegraNegocioException("Conta não confirmada");
//        }
//
//        if(passwordEncoder.matches(body.password(), user.getPasswordHash())) {
//            String token = this.tokenService.generateToken(user);
//            return ResponseEntity.ok(new ResponseDTO(user.getId(), user.getFullName(), token, user.getAccountId()));
//        }
//        return ResponseEntity.badRequest().build();
//    }

//    @PostMapping("/login-desktop")
//    public ResponseEntity loginDesktop(@RequestBody LoginDesktopRequestDTO body) {
//        AccountWrathBrasil user = this.repository.findByEmail(body.email())
//                .orElseThrow(() -> new RuntimeException("User not found"));
//
//        if (!user.getConfirmed()) {
//            throw new RegraNegocioException("Conta não confirmada");
//        }
//
//        if (passwordEncoder.matches(body.password(), user.getPasswordHash())) {
//            user.setLastLogin(
//                    LocalDateTime.now(ZoneId.of("America/Sao_Paulo"))
//            );
//            repository.save(user);
//
//            String token = this.tokenService.generateToken(user);
//
//            return ResponseEntity.ok(
//                    new ResponseDTO(
//                            user.getId(),
//                            user.getFullName(),
//                            token,
//                            user.getAccountId()
//                    )
//            );
//        }
//
//        return ResponseEntity.badRequest().build();
//    }


}
