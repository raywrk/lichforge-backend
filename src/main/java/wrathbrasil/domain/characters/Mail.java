package wrathbrasil.domain.characters;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "mail")
@Getter @Setter
public class Mail {
    @Id
    @Column(name = "id")
    private Long id;

    @Column(name = "messageType")
    private Integer messageType = 0;

    @Column(name = "stationery")
    private Integer stationery = 41;

    @Column(name = "mailTemplateId")
    private Integer mailTemplateId = 0;

    @Column(name = "sender")
    private Integer sender = 0; // No banco costuma ser INT

    @Column(name = "receiver")
    private Long receiver;

    @Column(name = "subject")
    private String subject;

    @Column(name = "body", columnDefinition = "TEXT")
    private String body;

    @Column(name = "has_items")
    private Integer has_items = 1;

    @Column(name = "expire_time")
    private Long expire_time;

    @Column(name = "deliver_time")
    private Long deliver_time;

    @Column(name = "money")
    private Long money = 0L;

    @Column(name = "cod")
    private Integer cod = 0;

    @Column(name = "checked")
    private Integer checked = 0;
}