package wrathbrasil.repositories.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import wrathbrasil.domain.auth.ShopCategories;

import java.util.List;

@Repository
public interface ShopCategoryRepository extends JpaRepository<ShopCategories, String> {
    List<ShopCategories> findAllByOrderByLabelPtAsc();
}