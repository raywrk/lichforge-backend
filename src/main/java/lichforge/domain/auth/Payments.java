package lichforge.domain.auth;

import jakarta.persistence.*;
import lombok.*;
import lichforge.domain.enums.PaymentStatus;

import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Payments {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id")
    private Long accountId;

    @Column(name = "amount")
    private Long amount;

    /** Quantidade de dias VIP comprados. O nome da coluna foi mantido por compatibilidade. */
    @Column(name = "wb_points")
    private Long vipDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private PaymentStatus status;

    @Column(name = "mercado_pago_payment_id")
    private String mercadoPagoPaymentId;

    @Column(name = "external_reference")
    private String externalReference;

    @Column(name = "processed")
    private Boolean processed = false;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}