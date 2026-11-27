package lichforge.repositories.auth;

import lichforge.domain.auth.AccountReferral;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AccountReferralRepository extends JpaRepository<AccountReferral, Long> {

    Optional<AccountReferral> findByCodeIgnoreCase(String code);
}
