package wrathbrasil.services.characters;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import wrathbrasil.domain.characters.PlayerCharacter;
import wrathbrasil.dto.HeroStatsResponse;
import wrathbrasil.exceptions.RegraNegocioException;
import wrathbrasil.repositories.auth.AccountRepository;
import wrathbrasil.repositories.characters.PlayerCharacterRepository;
import wrathbrasil.repositories.charactersPanda.PlayerCharacterPandaRepository;
import wrathbrasil.services.auth.TurnstileService;

import java.util.List;

@Service
public class PlayerCharacterService {
    @Autowired
    private PlayerCharacterRepository characterRepository;

    @Autowired
    private PlayerCharacterPandaRepository characterPandaRepository;

    @Autowired
    private TurnstileService turnstileService;

    @Transactional(readOnly = true, transactionManager = "charactersTransactionManager")
    public List<PlayerCharacter> listByAccount(Long accountId) {
        return characterRepository.findByAccountId(accountId);
    }

    @Transactional(readOnly = true, transactionManager = "charactersTransactionManager")
    public long countOnlinePlayers() {
        return characterRepository.countByOnline(1);
    }

    @Transactional(readOnly = true, transactionManager = "charactersTransactionManager")
    public HeroStatsResponse getHeroStats(String captchaToken) {

        // if (!turnstileService.validate(captchaToken)) {
        //     throw new RegraNegocioException("Captcha inválido.");
        // }
        return characterRepository.getHeroStats();
    }

    @Transactional(readOnly = true, transactionManager = "charactersPandaTransactionManager")
    public HeroStatsResponse getHeroStatsPanda(String captchaToken) {

//        if (!turnstileService.validate(captchaToken)) {
//            throw new RegraNegocioException("Captcha inválido.");
//        }
        return characterPandaRepository.getHeroStats();
    }

}
