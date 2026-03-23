package wrathbrasil.domain.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Data
@Table(name = "shopcategories")
public class ShopCategories {
    @Id
    private String id;

    @Column(name = "label_pt")
    private String labelPt;

    @Column(name = "label_en")
    private String labelEn;
}
