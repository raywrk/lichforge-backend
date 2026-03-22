package wrathbrasil.domain.auth;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "cash_packages")
@Getter
@Setter
public class CashPackage {

    @Id
    private String id;

    private String title;

    private Long points;

    @Column(name = "price_brl")
    private BigDecimal priceBRL;

    private Boolean active;
}