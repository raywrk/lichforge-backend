package wrathbrasil.domain.auth;

import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "account_vip")
@Getter @Setter
@Data
public class AccountVip {

    @Id
    private Long id;

    @Column(name = "subscription_date")
    private Long subscriptionDate;
}
