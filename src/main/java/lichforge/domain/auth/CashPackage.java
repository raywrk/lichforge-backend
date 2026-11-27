package lichforge.domain.auth;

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

    /** Dias VIP entregues pelo pacote. Coluna `points` mantida no banco. */
    @Column(name = "points")
    private Long vipDays;

    @Column(name = "price_brl")
    private BigDecimal priceBRL;

    private Boolean active;
}