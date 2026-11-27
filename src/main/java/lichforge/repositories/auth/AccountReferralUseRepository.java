package lichforge.repositories.auth;

import lichforge.domain.auth.AccountReferralUse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AccountReferralUseRepository extends JpaRepository<AccountReferralUse, Long> {

    boolean existsByReferredAccountId(Long referredAccountId);

    long countByReferrerAccountId(Long referrerAccountId);

    @Query("select coalesce(sum(u.rewardVipDays), 0) from AccountReferralUse u "
            + "where u.referrerAccountId = :accountId")
    Long sumRewardVipDays(@Param("accountId") Long accountId);
}
