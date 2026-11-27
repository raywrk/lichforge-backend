package lichforge.services.characters;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lichforge.domain.characters.PlayerCharacter;
import lichforge.dto.HeroStatsResponse;
import lichforge.repositories.characters.PlayerCharacterRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlayerCharacterService {

    private final PlayerCharacterRepository characterRepository;

    @Transactional(readOnly = true, transactionManager = "charactersTransactionManager")
    public List<PlayerCharacter> listByAccount(Long accountId) {
        return characterRepository.findByAccountId(accountId);
    }

    @Transactional(readOnly = true, transactionManager = "charactersTransactionManager")
    public long countOnlinePlayers() {
        return characterRepository.countByOnline(1);
    }

    @Transactional(readOnly = true, transactionManager = "charactersTransactionManager")
    public HeroStatsResponse getHeroStats() {
        return characterRepository.getHeroStats();
    }
}
