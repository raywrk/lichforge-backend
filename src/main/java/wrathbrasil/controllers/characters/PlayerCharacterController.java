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
@RequestMapping("/api/v1/characters")
public class PlayerCharacterController {

    @Autowired
    private PlayerCharacterService characterService;

    @GetMapping("/myaccount/{accountId}")
    public ResponseEntity<List<PlayerCharacter>> getByAccount(@PathVariable Long accountId) {
        List<PlayerCharacter> characters = characterService.listByAccount(accountId);
        return ResponseEntity.ok(characters);
    }

    @GetMapping("/online/count")
    public ResponseEntity<OnlineCountResponse> countOnlinePlayers() {
        long count = characterService.countOnlinePlayers();
        return ResponseEntity.ok(new OnlineCountResponse(count));
    }

//    @GetMapping("/hero-stats")
//    public ResponseEntity<HeroStatsResponse> heroStats() {
//        return ResponseEntity.ok(characterService.getHeroStats());
//    }
    @GetMapping("/hero-stats")
    public ResponseEntity<HeroStatsResponse> heroStats(
            @RequestParam(required = false) String captchaToken) {
        return ResponseEntity.ok(characterService.getHeroStats(captchaToken));
    }
}