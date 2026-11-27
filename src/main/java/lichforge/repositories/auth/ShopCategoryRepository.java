package lichforge.repositories.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import lichforge.domain.auth.ShopCategories;

import java.util.List;

@Repository
public interface ShopCategoryRepository extends JpaRepository<ShopCategories, String> {
    List<ShopCategories> findAllByOrderByLabelPtAsc();
}