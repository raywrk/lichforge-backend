package wrathbrasil.domain.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "account")
@Data
public class Account {
    @Id
    private Long id;

    @Column(nullable = false, length = 32)
    private String username;

    @Column(length = 32)
    private String salt;

    @Column(length = 64)
    private String verifier;

    @Column(name = "session_key", length = 80)
    private String sessionKey;

    @Column(name = "totp_secret", length = 32)
    private String totpSecret;

    @Column(length = 255)
    private String email;

    @Column(name = "reg_mail", length = 255)
    private String regMail;

    private LocalDateTime joindate;

    @Column(name = "last_ip", length = 15)
    private String lastIp;

    @Column(name = "last_attempt_ip", length = 15)
    private String lastAttemptIp;

    @Column(name = "failed_logins")
    private Integer failedLogins;

    private Integer locked;

    @Column(name = "lock_country", length = 2)
    private String lockCountry;

    @Column(name = "last_login")
    private LocalDateTime lastLogin;

    private Integer online;

    private Integer expansion;

    @Column(name = "Flags")
    private Integer flags;

    private Long mutetime;

    private String mutereason;

    private String muteby;

    private Integer locale;

    private String os;

    private Integer recruiter;

    private Long totaltime;
}
