package wrathbrasil.repositories.authPanda;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import wrathbrasil.domain.authPanda.AccountPanda;
import wrathbrasil.domain.characters.PlayerCharacter;

import java.util.Optional;

@Repository
public interface AccountPandaRepository  extends JpaRepository<AccountPanda, Integer> {
    Optional<AccountPanda> findByUsernameIgnoreCase(String username);

    Optional<AccountPanda> findByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    long countByOnline(Integer online);
}
