package wrathbrasil.controllers.characters;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import wrathbrasil.domain.characters.PlayerCharacter;
import wrathbrasil.dto.HeroStatsResponse;
import wrathbrasil.dto.OnlineCountResponse;
import wrathbrasil.services.characters.PlayerCharacterService;

import java.util.List;

@RestController
@RequestMapping("/site")
public class SiteController {

    @Autowired
    private PlayerCharacterService characterService;

    @GetMapping("/wotlk/hero-stats")
    public ResponseEntity<HeroStatsResponse> heroStatsLk(
            @RequestParam(required = false) String captchaToken) {
        return ResponseEntity.ok(characterService.getHeroStats(captchaToken));
    }

    @GetMapping("/mop/hero-stats")
    public ResponseEntity<HeroStatsResponse> heroStatsPanda(
            @RequestParam(required = false) String captchaToken) {
        return ResponseEntity.ok(characterService.getHeroStatsPanda(captchaToken));
    }
}