package wrathbrasil.domain.characters;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "item_instance")
@Getter @Setter
public class ItemInstance {
    @Id
    @Column(name = "guid") // ou 'id' no caso do Mail
    private Long guid; // Sem @GeneratedValue aqui!

    @Column(name = "itemEntry")
    private Integer itemEntry;

    @Column(name = "owner_guid")
    private Long owner_guid = 0L;

    @Column(name = "creatorGuid")
    private Integer creatorGuid = 0;

    @Column(name = "giftCreatorGuid")
    private Integer giftCreatorGuid = 0;

    @Column(name = "count")
    private Integer count = 1;

    @Column(name = "duration")
    private Integer duration = 0;

    @Column(name = "charges", columnDefinition = "TEXT")
    private String charges = "";

    @Column(name = "flags")
    private Integer flags = 0;

    @Column(name = "enchantments", columnDefinition = "TEXT")
    private String enchantments = "";

    // 🔹 AQUI ESTAVA O ERRO: Mapeando para a coluna correta do banco
    @Column(name = "randomPropertyId")
    private Integer randomPropertyId = 0;

    @Column(name = "durability")
    private Short durability = 100;

    @Column(name = "playedTime")
    private Integer playedTime = 0;

    @Column(name = "text", columnDefinition = "TEXT")
    private String text = "";

}