package lichforge.controllers.characters;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lichforge.domain.characters.PlayerCharacter;
import lichforge.dto.HeroStatsResponse;
import lichforge.dto.OnlineCountResponse;
import lichforge.services.characters.PlayerCharacterService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/characters")
public class PlayerCharacterController {

    @Autowired
    private PlayerCharacterService characterService;

    @GetMapping("/account/{accountId}")
    public ResponseEntity<List<PlayerCharacter>> getByAccount(@PathVariable Long accountId) {
        List<PlayerCharacter> characters = characterService.listByAccount(accountId);
        return ResponseEntity.ok(characters);
    }

    @GetMapping("/online/count")
    public ResponseEntity<OnlineCountResponse> countOnlinePlayers() {
        long count = characterService.countOnlinePlayers();
        return ResponseEntity.ok(new OnlineCountResponse(count));
    }

    @GetMapping("/hero-stats")
    public ResponseEntity<HeroStatsResponse> heroStats() {
        return ResponseEntity.ok(characterService.getHeroStats());
    }
}