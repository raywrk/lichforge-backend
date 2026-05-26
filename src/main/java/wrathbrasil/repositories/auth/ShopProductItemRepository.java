package wrathbrasil.repositories.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import wrathbrasil.domain.auth.ShopProductItem;

import java.util.List;

@Repository
public interface ShopProductItemRepository extends JpaRepository<ShopProductItem, Integer> {

    // Se precisar buscar todas as peças vinculadas a um ID de produto específico
    List<ShopProductItem> findByProductId(Integer productId);
}