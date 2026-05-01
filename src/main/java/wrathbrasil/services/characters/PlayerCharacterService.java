package wrathbrasil.services.characters;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import wrathbrasil.domain.characters.PlayerCharacter;
import wrathbrasil.repositories.characters.PlayerCharacterRepository;

import java.util.List;

@Service
public class PlayerCharacterService {
    @Autowired
    private PlayerCharacterRepository characterRepository;

    @Transactional(readOnly = true, transactionManager = "charactersTransactionManager")
    public List<PlayerCharacter> listByAccount(Long accountId) {
        return characterRepository.findByAccountId(accountId);
    }

    @Transactional(readOnly = true, transactionManager = "charactersTransactionManager")
    public long countOnlinePlayers() {
        return characterRepository.countByOnline(1);
    }

}
