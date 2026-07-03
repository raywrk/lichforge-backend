package wrathbrasil.domain.auth;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import wrathbrasil.domain.enums.EAccountStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "accounts_wrath_brasil")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AccountWrathBrasil {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "current_session_id")
    private String currentSessionId;

    @Column(name = "password_plain", length = 255)
    private String passwordPlain;  // nova coluna

    @Column(nullable = false, length = 100)
    private String email;

    @Column(name = "full_name", length = 100)
    private String fullName;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(nullable = false, length = 100)
    private String token;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "confirmed")
    private Boolean confirmed = false;

    @Column(name = "email_sent")
    private Boolean emailSent = false;

    @Column(name = "account_id")
    private Long accountId;

    @Column(name = "wb_points")
    private Long wbPoints;

    @Column(name = "online_points")
    private Long onlinePoints;

    @Column(name = "week_points")
    private Long weekPoints;

    @Column(name = "last_purchase")
    private LocalDateTime lastPurchase;

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    private EAccountStatus status;

    @Column(name = "last_login")
    private LocalDateTime lastLogin = LocalDateTime.now();;
}
