package wrathbrasil.services.auth;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import wrathbrasil.domain.auth.AccountVip;
import wrathbrasil.domain.auth.AccountWrathBrasil;
import wrathbrasil.exceptions.RegraNegocioException;
import wrathbrasil.repositories.auth.AccountVipRepository;
import wrathbrasil.repositories.auth.AccountWrathBrasilRepository;

import java.time.Instant;

@Service
public class AccountVipService {

    @Autowired
    private AccountVipRepository accountVipRepository;

    @Autowired
    private AccountWrathBrasilRepository accountWrathBrasilRepository;


    public Integer getVipDays(Long accountId) {

        AccountWrathBrasil account = accountWrathBrasilRepository.findById(accountId)
                .orElseThrow(() -> new RegraNegocioException("Conta não encontrada."));

        var accountVipOptional = accountVipRepository.findById(account.getAccountId());

        if (accountVipOptional.isEmpty()) {
            return 0;
        }

        AccountVip accountVip = accountVipOptional.get();

        long agora = Instant.now().getEpochSecond();

        long diasRestantes = Math.max(
                0,
                (accountVip.getSubscriptionDate() - agora) / 86400
        );

        return (int) diasRestantes;
    }
}
