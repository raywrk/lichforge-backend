package lichforge.domain.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDateTime;

/** Código público de indicação de uma conta de auth.account. */
@Entity
@Table(name = "account_referral")
@Data
public class AccountReferral {

    @Id
    @Column(name = "account_id")
    private Long accountId;

    @Column(nullable = false, length = 12)
    private String code;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
