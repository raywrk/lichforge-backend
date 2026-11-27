package lichforge.domain.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "account")
@Data
public class Account {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String username;

    @Column(nullable = false, columnDefinition = "BINARY(32)")
    private byte[] salt;

    @Column(nullable = false, columnDefinition = "BINARY(32)")
    private byte[] verifier;

    @Column(name = "session_key", columnDefinition = "BINARY(40)")
    private byte[] sessionKey;

    @Column(name = "totp_secret", columnDefinition = "VARBINARY(128)")
    private byte[] totpSecret;

    @Column(nullable = false, length = 255)
    private String email = "";

    @Column(name = "reg_mail", nullable = false, length = 255)
    private String regMail = "";

    @Column(nullable = false)
    private LocalDateTime joindate;

    @Column(name = "last_ip", nullable = false, length = 15)
    private String lastIp = "127.0.0.1";

    @Column(name = "last_attempt_ip", nullable = false, length = 15)
    private String lastAttemptIp = "127.0.0.1";

    @Column(name = "failed_logins", nullable = false)
    private Integer failedLogins = 0;

    @Column(nullable = false)
    private Integer locked = 0;

    @Column(name = "lock_country", nullable = false, length = 2)
    private String lockCountry = "00";

    @Column(name = "last_login")
    private LocalDateTime lastLogin;

    @Column(nullable = false)
    private Integer online = 0;

    @Column(nullable = false)
    private Integer expansion = 2;

    @Column(name = "Flags", nullable = false)
    private Integer flags = 0;

    @Column(nullable = false)
    private Long mutetime = 0L;

    @Column(nullable = false, length = 255)
    private String mutereason = "";

    @Column(nullable = false, length = 50)
    private String muteby = "";

    @Column(nullable = false, length = 4)
    private String locale = "enUS";

    @Column(nullable = false, length = 3)
    private String os = "";

    @Column(nullable = false)
    private Integer recruiter = 0;

    @Column(nullable = false)
    private Long totaltime = 0L;

    @Column(name = "email_confirmed", nullable = false)
    private Boolean emailConfirmed = false;

    @Column(name = "email_token", length = 100)
    private String emailToken;
}
