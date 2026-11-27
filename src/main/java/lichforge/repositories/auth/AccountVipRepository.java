package lichforge.repositories.auth;

import jakarta.persistence.LockModeType;
import lichforge.domain.auth.AccountVip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AccountVipRepository extends JpaRepository<AccountVip, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM AccountVip v WHERE v.id = :id")
    Optional<AccountVip> findByIdForUpdate(@Param("id") Long id);
}
