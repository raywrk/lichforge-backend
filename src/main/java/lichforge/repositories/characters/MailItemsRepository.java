package lichforge.repositories.characters;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import lichforge.domain.characters.MailItems;

@Repository
public interface MailItemsRepository extends JpaRepository<MailItems, Long> {
}