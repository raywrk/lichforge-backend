package lichforge.domain.characters;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "characters") // Nome da tabela no banco do AzerothCore
@Getter
@Setter
public class PlayerCharacter {

    @Id
    @Column(name = "guid")
    private Long guid;

    @Column(name = "account")
    private Long accountId;

    private String name;
    private Integer race;

    @Column(name = "class") // 'class' é palavra reservada no Java, mapeamos assim
    @JsonProperty("class") // o front lê a chave "class"
    private Integer classId;

    private Integer level;
    private Integer gender;

    @Column(name = "online")
    private Integer online;

    // Métodos auxiliares para o Front Angular do Wrath Brasil
    public String getClassName() {
        return switch (this.classId) {
            case 1 -> "Warrior"; case 2 -> "Paladin"; case 3 -> "Hunter";
            case 4 -> "Rogue"; case 5 -> "Priest"; case 6 -> "Death Knight";
            case 7 -> "Shaman"; case 8 -> "Mage"; case 9 -> "Warlock";
            case 11 -> "Druid"; default -> "Unknown";
        };
    }

    public String getRaceName() {
        return switch (this.race) {
            case 1 -> "Human"; case 2 -> "Orc"; case 3 -> "Dwarf";
            case 4 -> "Night Elf"; case 5 -> "Undead"; case 6 -> "Tauren";
            case 7 -> "Gnome"; case 8 -> "Troll"; case 10 -> "Blood Elf";
            case 11 -> "Draenei"; default -> "Unknown";
        };
    }
}