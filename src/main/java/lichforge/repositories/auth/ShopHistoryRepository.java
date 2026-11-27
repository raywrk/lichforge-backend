package lichforge.repositories.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import lichforge.domain.auth.ShopHistory;

@Repository
public interface ShopHistoryRepository extends JpaRepository<ShopHistory, Long> {
    // Se no futuro você quiser listar as compras de um player:
    // List<ShopHistory> findByAccountIdOrderByPurchaseDateDesc(Long accountId);

}