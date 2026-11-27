package lichforge.domain.auth;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Table(name = "realmcharacters")
@Data
public class RealmCharacters {

    @EmbeddedId
    private RealmCharactersId id;

    @Column(name = "numchars", nullable = false)
    private Integer numChars = 0;
}
