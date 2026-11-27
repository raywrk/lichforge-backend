package lichforge.domain.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDateTime;

/** Cadastro aguardando confirmacao: guarda o SRP6 pronto, sem senha em texto. */
@Entity
@Table(name = "account_pending")
@Data
public class AccountPending {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(nullable = false, length = 32)
    private String username;

    @Column(nullable = false, length = 255)
    private String email;

    /** Código ?ref= capturado no cadastro; o VIP é creditado ao indicador no /confirm. */
    @Column(name = "referral_code", length = 12)
    private String referralCode;

    @Column(nullable = false, columnDefinition = "BINARY(32)")
    private byte[] salt;

    @Column(nullable = false, columnDefinition = "BINARY(32)")
    private byte[] verifier;

    @Column(name = "email_token", nullable = false, length = 100)
    private String emailToken;

    @Column(name = "client_ip", nullable = false, length = 15)
    private String clientIp;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;
}
