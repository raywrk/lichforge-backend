package wrathbrasil.repositories.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import wrathbrasil.domain.auth.CashPackage;

@Repository
public interface CashPackageRepository extends JpaRepository<CashPackage, String> {
}