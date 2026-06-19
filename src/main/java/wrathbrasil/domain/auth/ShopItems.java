package wrathbrasil.domain.auth;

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

    @Column(name = "wb_points")
    private Integer wbPoints;

    @Column(name = "is_new")
    private Boolean isNew;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "wowhead_link")
    private String wowheadLink;


}
