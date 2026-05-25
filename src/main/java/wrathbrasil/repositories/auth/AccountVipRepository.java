package wrathbrasil.repositories.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import wrathbrasil.domain.auth.AccountVip;
import wrathbrasil.domain.auth.AccountWrathBrasil;

@Repository
public interface AccountVipRepository extends JpaRepository<AccountVip, Long> {
}
