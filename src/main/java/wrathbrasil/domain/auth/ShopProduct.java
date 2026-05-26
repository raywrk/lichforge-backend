package wrathbrasil.domain.auth;

import jakarta.persistence.*;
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

    @Column(name = "wb_points")
    private Integer wbPoints;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "is_set")
    private Boolean isSet = false;

    @OneToMany(fetch = FetchType.EAGER, mappedBy = "product")
    private List<ShopProductItem> items = new ArrayList<>();

    // Getters, Setters, Contrutores...
    public List<Integer> getWowItemIds() {
        return this.items.stream().map(ShopProductItem::getWowItemId).toList();
    }
}