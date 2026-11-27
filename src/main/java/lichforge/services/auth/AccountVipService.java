package lichforge.services.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
                .map(date -> Math.max(0L, date - Instant.now().getEpochSecond()))
                // arredonda para cima: 5 dias creditados agora devem aparecer como 5, nao 4
                .map(segundos -> (segundos + 86_399L) / 86_400L)
                .map(Math::toIntExact)
                .orElse(0);
    }

    /** Soma dias ao VIP a partir do que já existe (ou de agora, se a conta não tiver VIP). */
    @Transactional(transactionManager = "authTransactionManager", rollbackFor = Exception.class)
    public void creditVipDays(Long accountId, int days) {
        if (accountId == null || days <= 0) {
            return;
        }

        long agora = Instant.now().getEpochSecond();
        AccountVip vip = accountVipRepository.findByIdForUpdate(accountId)
                .orElseGet(() -> {
                    AccountVip novo = new AccountVip();
                    novo.setId(accountId);
                    novo.setSubscriptionDate(agora);
                    return novo;
                });
        long base = Math.max(vip.getSubscriptionDate() == null ? agora : vip.getSubscriptionDate(), agora);
        vip.setSubscriptionDate(base + (long) days * 86_400L);
        accountVipRepository.save(vip);
    }
}
