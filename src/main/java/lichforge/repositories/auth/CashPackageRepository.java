package lichforge.repositories.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import lichforge.domain.auth.CashPackage;

@Repository
public interface CashPackageRepository extends JpaRepository<CashPackage, String> {

    java.util.List<CashPackage> findByActiveTrueOrderByPriceBRLAsc();
}