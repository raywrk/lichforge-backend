package lichforge.repositories.characters;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import lichforge.domain.characters.ItemInstance;

@Repository
public interface ItemInstanceRepository extends JpaRepository<ItemInstance, Long> {
    @Query(value = "SELECT MAX(guid) FROM item_instance", nativeQuery = true)
    Long getMaxGuid();
}

