package wrathbrasil.controllers.auth;

import wrathbrasil.domain.auth.AccountWrathBrasil;
import wrathbrasil.dto.LoginDesktopRequestDTO;
import wrathbrasil.dto.LoginRequestDTO;
import wrathbrasil.dto.ResponseDTO;
import wrathbrasil.exceptions.RegraNegocioException;
import wrathbrasil.infra.security.TokenService;
import wrathbrasil.repositories.auth.AccountWrathBrasilRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import wrathbrasil.services.auth.TurnstileService;
import wrathbrasil.services.auth.TurnstileShopService;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AccountWrathBrasilRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final TurnstileShopService turnstileService;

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

    @PostMapping("/login-desktop")
    public ResponseEntity loginDesktop(@RequestBody LoginDesktopRequestDTO body){
        AccountWrathBrasil user = this.repository.findByEmail(body.email()).orElseThrow(() -> new RuntimeException("User not found"));
        if(!user.getConfirmed()){
            throw new RegraNegocioException("Conta não confirmada");
        }

        if(passwordEncoder.matches(body.password(), user.getPasswordHash())) {
            String token = this.tokenService.generateToken(user);
            return ResponseEntity.ok(new ResponseDTO(user.getId(), user.getFullName(), token, user.getAccountId()));
        }
        return ResponseEntity.badRequest().build();
    }

}
