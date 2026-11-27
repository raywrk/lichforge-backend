package lichforge.domain.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;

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

    /** Unidades deste item dentro do produto (ex.: 5 poções). */
    @Column(name = "quantity")
    private Integer quantity = 1;

    /** Se verdadeiro, as unidades são entregues em uma única pilha. */
    @Column(name = "stackable")
    private Boolean stackable = false;

    public boolean isStackable() {
        return Boolean.TRUE.equals(stackable);
    }

    public int getEffectiveQuantity() {
        return Math.max(1, quantity == null ? 1 : quantity);
    }
}
