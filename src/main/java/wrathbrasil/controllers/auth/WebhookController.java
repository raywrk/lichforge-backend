package wrathbrasil.controllers.auth;
import com.mercadopago.MercadoPagoConfig;
import com.mercadopago.client.payment.PaymentClient;
import lombok.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import wrathbrasil.domain.auth.AccountVip;
import wrathbrasil.domain.auth.Payments;
import wrathbrasil.domain.enums.EAccountStatus;
import wrathbrasil.domain.enums.PaymentStatus;
import wrathbrasil.repositories.auth.AccountVipRepository;
import wrathbrasil.repositories.auth.AccountWrathBrasilRepository;
import wrathbrasil.repositories.auth.PaymentRepository;
import org.springframework.beans.factory.annotation.Value;
import wrathbrasil.services.auth.AccountVipService;
import wrathbrasil.services.auth.AzerothSoapService;

import java.time.Instant;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/webhook")
@RequiredArgsConstructor
public class WebhookController {

    private final PaymentRepository paymentRepository;
    private final AccountWrathBrasilRepository accountWrathBrasilRepository;
    private final AccountVipRepository accountVipRepository;
    private final AzerothSoapService azerothSoapService;

    @Value("${mercadopago.access.token}")
    private String token;

    @PostMapping("/mercadopago")
    @Transactional
    public ResponseEntity<Void> webhook(
            @RequestParam(value = "data.id", required = false) String dataId,
            @RequestParam(value = "id", required = false) String id,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "topic", required = false) String topic) {

        // 1. Identifica o ID (o MP varia muito entre data.id e id)
        String resourceId = (dataId != null) ? dataId : id;

        // 2. Determina o tipo da notificação (se vier nulo, tratamos como possível pagamento)
        String notificationType = (type != null) ? type : topic;

        if (resourceId == null) return ResponseEntity.ok().build();

        try {
            MercadoPagoConfig.setAccessToken(token);
            PaymentClient client = new PaymentClient();

            // 3. Se não sabemos o tipo, ou se for 'payment', tentamos buscar.
            // Se for 'merchant_order' (ordem de venda), ignoramos para não dar o erro 404 que vimos antes.
            if (notificationType == null || notificationType.equals("payment")) {

                com.mercadopago.resources.payment.Payment mpPayment = client.get(Long.valueOf(resourceId));
                String externalRef = mpPayment.getExternalReference();

                if (externalRef != null) {
                    Payments payment = paymentRepository.findById(Long.valueOf(externalRef))
                            .orElseThrow(() -> new RuntimeException("Pagamento não achado: " + externalRef));

                    // 4. ATUALIZAÇÃO DOS PONTOS E STATUS

                    String mpStatus = mpPayment.getStatus();

                    if ("approved".equals(mpStatus) && !payment.getProcessed()) {

                        var account = accountWrathBrasilRepository.findById(payment.getAccountId())
                                .orElseThrow(() -> new RuntimeException("Conta não encontrada"));

                        // quantidade de dias que o pagamento comprou
                        long diasComprados = payment.getWbPoints();

                        long agora = Instant.now().getEpochSecond();

                        AccountVip accountVip = accountVipRepository.findById(account.getAccountId())
                                .orElseThrow(() -> new RuntimeException("Conta não encontrada"));

                        // segundos dos dias comprados
                        long segundosAdicionar = diasComprados * 86400L;

                        if (accountVip == null) {
                            accountVip = new AccountVip();
                            accountVip.setId(account.getAccountId());
                            accountVip.setSubscriptionDate(agora + segundosAdicionar);
                        } else {
                            long subscriptionAtual = accountVip.getSubscriptionDate();
                            if (subscriptionAtual > agora) {
                                accountVip.setSubscriptionDate(subscriptionAtual + segundosAdicionar);
                            } else {
                                accountVip.setSubscriptionDate(agora + segundosAdicionar);
                            }
                        }
                        accountVipRepository.save(accountVip);
                          // Credita os pontos ( wb points n vai mais existir)
//                        Long saldoAtual = (account.getWbPoints() != null) ? account.getWbPoints() : 0L;
//                        account.setWbPoints(saldoAtual + payment.getWbPoints());
//                        accountWrathBrasilRepository.save(account);

                        // AGORA SIM: Só marcamos como Processado se foi APROVADO e pontos entregues
                        payment.setProcessed(true);
                        payment.setStatus(PaymentStatus.APPROVED);
                        payment.setMercadoPagoPaymentId(resourceId);
                        payment.setUpdatedAt(LocalDateTime.now());
                        paymentRepository.save(payment);
                        System.out.println("✅ SUCESSO: Pontos entregues para Account " + account.getId());
                        azerothSoapService.executeCommand("svipreload");

                    } else if (("rejected".equals(mpStatus) || "cancelled".equals(mpStatus)) && !payment.getProcessed()) {
                        payment.setStatus(PaymentStatus.REJECTED);
                        payment.setMercadoPagoPaymentId(resourceId);
                        payment.setUpdatedAt(LocalDateTime.now());
                        paymentRepository.save(payment);
                        System.out.println("⚠️ TENTATIVA FALHA: Status " + mpStatus + " para ID " + payment.getId());
                    }
                }
            } else {
                System.out.println("ℹ️ Notificação do tipo " + notificationType + " ignorada.");
            }
        } catch (com.mercadopago.exceptions.MPApiException e) {
            // Se der 404 aqui, significa que o resourceId era de uma ordem e não de um pagamento.
            // Apenas logamos e deixamos passar.
            System.err.println("MP API Error 404/400 para ID: " + resourceId + " (Notificação de ordem ignorada)");
        } catch (Exception e) {
            System.err.println("Erro inesperado no Webhook: " + e.getMessage());
        }

        return ResponseEntity.ok().build();
    }
}