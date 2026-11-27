package lichforge.repositories.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import lichforge.domain.auth.AccountPending;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AccountPendingRepository extends JpaRepository<AccountPending, Long> {

    Optional<AccountPending> findByEmailToken(String emailToken);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    List<AccountPending> findAllByExpiresAtBefore(LocalDateTime date);
}
