package wrathbrasil.repositories.auth;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import wrathbrasil.domain.auth.AccountWrathBrasil;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AccountWrathBrasilRepository extends JpaRepository<AccountWrathBrasil, Long> {
    Optional<AccountWrathBrasil> findByEmail(String email);
    Optional<AccountWrathBrasil> findByUsername(String username);
    Optional<AccountWrathBrasil> findByToken(String token);
    @Query("""
       SELECT u
       FROM AccountWrathBrasil u
       WHERE u.email = :email
         AND u.status <> wrathbrasil.domain.enums.EAccountStatus.ATIVO
       """)
    Optional<AccountWrathBrasil> findByEmailNotBanned(@Param("email") String email);

    Optional<AccountWrathBrasil> findByAccountId(Long accountId);


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AccountWrathBrasil a WHERE a.id = :id")
    Optional<AccountWrathBrasil> findByIdForUpdate(Long id);
}
