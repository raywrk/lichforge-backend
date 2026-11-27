package lichforge.domain.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Data
@Table(name = "shopitems")
public class ShopItems {

    @Id
    @Column(name = "idLoja")
    private Integer idLoja;

    @Column(name = "id")
    private Integer id;

    private String name;

    @Column(name = "category_id")
    private String categoryId;

    private String rarity;

    /** Preço em dias VIP. A coluna antiga `wb_points` foi mantida no banco. */
    @Column(name = "wb_points")
    private Integer vipDays;

    @Column(name = "is_new")
    private Boolean isNew;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "wowhead_link")
    private String wowheadLink;

    /** Itens que podem vir em pilha (poções, materiais, moedas etc.). */
    @Column(name = "stackable")
    private Boolean stackable = false;

    /** Quantidade por pilha quando o item é stackable. */
    @Column(name = "stack_size")
    private Integer stackSize = 1;

    /** Limite de unidades por compra. */
    @Column(name = "max_quantity")
    private Integer maxQuantity = 1;

    public boolean isStackable() {
        return Boolean.TRUE.equals(stackable);
    }

    public int getEffectiveStackSize() {
        return isStackable() ? Math.max(1, stackSize == null ? 1 : stackSize) : 1;
    }

    public int getEffectiveMaxQuantity() {
        return Math.max(1, maxQuantity == null ? 1 : maxQuantity);
    }
}
