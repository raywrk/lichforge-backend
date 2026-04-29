package wrathbrasil.domain.characters;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "mail_items")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
public class MailItems {
    @Id
    private Long item_guid; // O GUID da item_instance

    private Long mail_id;   // O ID da mail
    private Long receiver;  // GUID do personagem
}