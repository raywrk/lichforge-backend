package wrathbrasil.repositories.auth;


import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;
import wrathbrasil.domain.auth.Payments;

import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payments, Long> {
    Optional<Payments> findByMercadoPagoPaymentId(String mpId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Payments> findById(Long id);
}
