package lichforge.domain.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "shop_products")
@Data
public class ShopProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "code_identifier", nullable = false, unique = true)
    private String codeIdentifier;

    private String name;

    /** Preço em dias VIP. Coluna antiga mantida por compatibilidade. */
    @Column(name = "wb_points")
    private Integer vipDays;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "is_set")
    private Boolean isSet = false;

    @Column(name = "max_quantity")
    private Integer maxQuantity = 1;

    @OneToMany(fetch = FetchType.EAGER, mappedBy = "product")
    private List<ShopProductItem> items = new ArrayList<>();

    public int getEffectiveMaxQuantity() {
        return Math.max(1, maxQuantity == null ? 1 : maxQuantity);
    }

    public List<Integer> getWowItemIds() {
        return items.stream().map(ShopProductItem::getWowItemId).toList();
    }
}
