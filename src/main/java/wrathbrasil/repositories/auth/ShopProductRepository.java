package wrathbrasil.repositories.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import wrathbrasil.domain.auth.ShopProduct;

import java.util.Optional;

@Repository
public interface ShopProductRepository extends JpaRepository<ShopProduct, Integer> {

    // Caso você queira buscar o produto futuramente pelo código textual (ex: 'wrathful-battlegear')
    Optional<ShopProduct> findByCodeIdentifier(String codeIdentifier);
}