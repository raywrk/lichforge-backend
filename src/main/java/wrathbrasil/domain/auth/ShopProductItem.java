package wrathbrasil.domain.auth;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "shop_product_items")
@Data
public class ShopProductItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private ShopProduct product;

    @Column(name = "wow_item_id", nullable = false)
    private Integer wowItemId;
}