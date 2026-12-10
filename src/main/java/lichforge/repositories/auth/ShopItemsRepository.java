package lichforge.repositories.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import lichforge.domain.auth.ShopItems;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShopItemsRepository extends JpaRepository<ShopItems, Integer> {
    List<ShopItems> findAllByOrderByVipDaysDesc();

    Optional<ShopItems> findByIdLoja(Integer idLoja);
}