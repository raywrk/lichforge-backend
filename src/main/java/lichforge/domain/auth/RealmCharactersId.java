package lichforge.domain.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RealmCharactersId implements Serializable {

    @Column(name = "realmid", nullable = false)
    private Long realmId;

    @Column(name = "acctid", nullable = false)
    private Long accountId;
}
