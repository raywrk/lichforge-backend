package lichforge.repositories.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import lichforge.domain.auth.RealmCharacters;
import lichforge.domain.auth.RealmCharactersId;

@Repository
public interface RealmCharactersRepository extends JpaRepository<RealmCharacters, RealmCharactersId> {
}
