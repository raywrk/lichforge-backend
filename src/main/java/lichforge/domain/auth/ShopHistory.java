package lichforge.domain.auth;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Getter
@Setter
@Table(name = "shop_history")
public class ShopHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Column(name = "char_name", nullable = false, length = 50)
    private String charName;

    @Column(name = "item_id", nullable = false)
    private Integer itemId;

    @Column(name = "quantity", nullable = false)
    private Integer quantity = 1;

    /** Preço cobrado em dias VIP. */
    @Column(nullable = false)
    private Integer price;

    @Column(name = "purchase_date", nullable = false)
    private LocalDateTime purchaseDate;

    @Column(length = 20, nullable = false)
    private String status; // SUCCESS, FAILED

    @Column(name = "soap_response", columnDefinition = "TEXT")
    private String soapResponse;

    public ShopHistory() {}

    public ShopHistory(Long accountId, String charName, Integer itemId, Integer price) {
        this.accountId = accountId;
        this.charName = charName;
        this.itemId = itemId;
        this.price = price;
        this.purchaseDate = LocalDateTime.now(ZoneId.of("America/Sao_Paulo"));
    }

}
