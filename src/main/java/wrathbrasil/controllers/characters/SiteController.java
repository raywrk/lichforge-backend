package wrathbrasil.controllers.characters;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import wrathbrasil.domain.auth.AccountWrathBrasil;
import wrathbrasil.domain.characters.PlayerCharacter;
import wrathbrasil.dto.ErrorResponse;
import wrathbrasil.dto.HeroStatsResponse;
import wrathbrasil.dto.OnlineCountResponse;
import wrathbrasil.dto.RegisterRequest;
import wrathbrasil.repositories.exeptions.UsernameAlreadyExistsException;
import wrathbrasil.services.auth.AccountWrathBrasilService;
import wrathbrasil.services.auth.AzerothSoapService;
import wrathbrasil.services.characters.PlayerCharacterService;

import java.util.List;

@RestController
@RequestMapping("/site")
public class SiteController {

    @Autowired
    private PlayerCharacterService characterService;

    @Autowired
    AccountWrathBrasilService service;

    @Autowired
    AzerothSoapService azerothService;

    @GetMapping("/wotlk/hero-stats")
    public ResponseEntity<HeroStatsResponse> heroStatsLk(
            @RequestParam(required = false) String captchaToken) {
        return ResponseEntity.ok(characterService.getHeroStats(captchaToken));
    }

    @PostMapping("/wotlk/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        try {
            AccountWrathBrasil created = service.createPendingAccount(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (UsernameAlreadyExistsException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse(e.getMessage()) {
                    });
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Erro inesperado: " + e.getMessage()));
        }
    }

    @GetMapping("/wotlk/confirm")
    public ResponseEntity<?> confirm(@RequestParam("token") String token) {
        try {
            String message = service.confirmAccount(token);
            azerothService.executeCommand("svipreload");
            return ResponseEntity.ok(message); // 200 OK com mensagem de sucesso
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ErrorResponse(e.getMessage()) {
                    });
        }
    }

    @GetMapping("/mop/hero-stats")
    public ResponseEntity<HeroStatsResponse> heroStatsPanda(
            @RequestParam(required = false) String captchaToken) {
        return ResponseEntity.ok(characterService.getHeroStatsPanda(captchaToken));
    }
}