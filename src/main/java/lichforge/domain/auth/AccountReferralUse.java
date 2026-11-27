package lichforge.domain.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDateTime;

/** Auditoria de cada indicação creditada: um indicado só entra uma vez. */
@Entity
@Table(name = "account_referral_use")
@Data
public class AccountReferralUse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "referrer_account_id", nullable = false)
    private Long referrerAccountId;

    @Column(name = "referred_account_id", nullable = false)
    private Long referredAccountId;

    @Column(nullable = false, length = 12)
    private String code;

    @Column(name = "reward_vip_days", nullable = false)
    private Integer rewardVipDays;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
