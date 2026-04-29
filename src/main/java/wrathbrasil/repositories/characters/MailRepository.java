package wrathbrasil.repositories.characters;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import wrathbrasil.domain.characters.Mail;

@Repository
public interface MailRepository extends JpaRepository<Mail, Long> {
    // No MailRepository
    @Query(value = "SELECT MAX(id) FROM mail", nativeQuery = true)
    Long getMaxId();
}
