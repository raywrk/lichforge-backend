package wrathbrasil.repositories.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import wrathbrasil.domain.auth.ShopItems;

import java.util.List;

@Repository
public interface ShopItemsRepository extends JpaRepository<ShopItems, Integer> {
    List<ShopItems> findAllByOrderByWbPointsDesc();
}