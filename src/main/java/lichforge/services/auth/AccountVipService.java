package lichforge.services.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import lichforge.domain.auth.AccountVip;
import lichforge.repositories.auth.AccountVipRepository;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AccountVipService {

    private final AccountVipRepository accountVipRepository;

    /** O id recebido do login já é o id real de auth.account. */
    public Integer getVipDays(Long accountId) {
        if (accountId == null) {
            return 0;
        }

        return accountVipRepository.findById(accountId)
                .map(AccountVip::getSubscriptionDate)
                .map(date -> Math.max(0L, (date - Instant.now().getEpochSecond()) / 86_400L))
                .map(Math::toIntExact)
                .orElse(0);
    }
}
