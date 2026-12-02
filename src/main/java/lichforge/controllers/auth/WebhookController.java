package lichforge.controllers.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mercadopago.MercadoPagoConfig;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.resources.payment.Payment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lichforge.domain.auth.AccountVip;
import lichforge.domain.auth.Payments;
import lichforge.domain.enums.PaymentStatus;
import lichforge.repositories.auth.AccountVipRepository;
import lichforge.repositories.auth.PaymentRepository;
import lichforge.services.auth.AzerothSoapService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.bind.annotation.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Map;

/** Webhook do Mercado Pago: valida assinatura, é idempotente e credita dias VIP com lock. */
@Slf4j
@RestController
@RequestMapping("/webhook")
@RequiredArgsConstructor
public class WebhookController {

    private static final long SECONDS_PER_DAY = 86_400L;

    private final PaymentRepository paymentRepository;
    private final AccountVipRepository accountVipRepository;
    private final AzerothSoapService azerothSoapService;

    @Value("${mercadopago.access.token}")
    private String token;

    /** Sem segredo configurado a validação é ignorada (útil em desenvolvimento). */
    @Value("${mercadopago.webhook.secret:}")
    private String webhookSecret;

    @PostMapping("/mercadopago")
    @Transactional("authTransactionManager")
    public ResponseEntity<Void> webhook(
            @RequestParam(value = "data.id", required = false) String dataId,
            @RequestParam(value = "id", required = false) String id,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "topic", required = false) String topic,
            @RequestHeader(value = "x-signature", required = false) String xSignature,
            @RequestHeader(value = "x-request-id", required = false) String xRequestId,
            @RequestBody(required = false) String rawBody) {

        Map<String, Object> body = parseBody(rawBody);
        String resourceId = firstNonBlank(dataId, id, extractBodyId(body));
        String notificationType = firstNonBlank(type, topic, extractBodyString(body, "type"),
                extractBodyString(body, "topic"));

        if (resourceId == null) {
            log.info("Webhook MP sem resourceId; ignorado.");
            return ResponseEntity.ok().build();
        }

        if (!isSignatureValid(resourceId, xSignature, xRequestId)) {
            log.warn("Assinatura inválida no webhook MP para o recurso {}.", resourceId);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (notificationType != null && !"payment".equalsIgnoreCase(notificationType)) {
            log.info("Notificação MP do tipo {} ignorada.", notificationType);
            return ResponseEntity.ok().build();
        }

        try {
            MercadoPagoConfig.setAccessToken(token);
            Payment mpPayment = new PaymentClient().get(Long.valueOf(resourceId));
            processPayment(resourceId, mpPayment);
        } catch (MPApiException e) {
            // Notificações de merchant_order/ordem não são pagamentos; não devem derrubar o webhook.
            log.warn("MP não encontrou pagamento para o recurso {}: {}", resourceId, e.getMessage());
        } catch (NumberFormatException e) {
            log.warn("ResourceId inválido no webhook MP: {}", resourceId);
        } catch (Exception e) {
            log.error("Erro ao processar webhook MP (recurso {}).", resourceId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }

        return ResponseEntity.ok().build();
    }

    private void processPayment(String resourceId, Payment mpPayment) {
        String externalRef = mpPayment.getExternalReference();
        Payments payment = null;

        if (externalRef != null && externalRef.matches("\\d+")) {
            payment = paymentRepository.findById(Long.valueOf(externalRef)).orElse(null);
        }
        if (payment == null) {
            payment = paymentRepository.findByMercadoPagoPaymentId(resourceId).orElse(null);
        }
        if (payment == null) {
            log.warn("Pagamento local não encontrado (external_reference={}, mp={}).",
                    externalRef, resourceId);
            return;
        }

        String mpStatus = mpPayment.getStatus();
        PaymentStatus current = payment.getStatus();

        // Idempotência: a mesma notificação pode chegar várias vezes.
        if (Boolean.TRUE.equals(payment.getProcessed())
                || current == PaymentStatus.APPROVED || current == PaymentStatus.REFUNDED) {
            if ("refunded".equalsIgnoreCase(mpStatus) && current != PaymentStatus.REFUNDED) {
                refundVipDays(payment);
            } else {
                log.info("Webhook MP {} já processado (status={}); ignorado.", payment.getId(), current);
            }
            return;
        }

        payment.setMercadoPagoPaymentId(resourceId);
        payment.setUpdatedAt(LocalDateTime.now());

        if ("approved".equalsIgnoreCase(mpStatus)) {
            long days = payment.getVipDays() == null ? 0L : payment.getVipDays();
            if (days > 0) {
                creditVipDays(payment.getAccountId(), days);
                reloadVipAfterCommit();
            }
            payment.setStatus(PaymentStatus.APPROVED);
            payment.setProcessed(true);
            log.info("VIP aprovado: {} dia(s) creditados na conta {}.", days, payment.getAccountId());
        } else if ("rejected".equalsIgnoreCase(mpStatus) || "cancelled".equalsIgnoreCase(mpStatus)) {
            payment.setStatus(PaymentStatus.REJECTED);
            log.info("Pagamento {} rejeitado/cancelado pelo MP.", payment.getId());
        } else if ("refunded".equalsIgnoreCase(mpStatus)) {
            payment.setStatus(PaymentStatus.REFUNDED);
            log.info("Pagamento {} estornado pelo MP.", payment.getId());
        } else {
            log.info("Pagamento {} com status {}, aguardando.", payment.getId(), mpStatus);
        }

        paymentRepository.save(payment);
    }

    /**
     * Manda o "vip reload" só depois que os dias foram gravados de vez no banco;
     * antes disso o servidor do jogo leria o valor antigo.
     */
    private void reloadVipAfterCommit() {
        Runnable reload = () -> {
            try {
                azerothSoapService.reloadVip();
            } catch (Exception e) {
                log.warn("VIP creditado, mas falhou o reload do servidor: {}", e.getMessage());
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    reload.run();
                }
            });
        } else {
            reload.run();
        }
    }

    private void creditVipDays(Long accountId, long days) {
        Long gameAccountId = accountId;
        AccountVip vip = accountVipRepository.findByIdForUpdate(gameAccountId)
                .orElseGet(() -> {
                    AccountVip created = new AccountVip();
                    created.setId(gameAccountId);
                    created.setSubscriptionDate(0L);
                    return created;
                });

        long now = Instant.now().getEpochSecond();
        long base = Math.max(now, vip.getSubscriptionDate() == null ? 0L : vip.getSubscriptionDate());
        vip.setSubscriptionDate(base + days * SECONDS_PER_DAY);
        accountVipRepository.save(vip);
    }

    private void refundVipDays(Payments payment) {
        Long gameAccountId = payment.getAccountId();
        long days = payment.getVipDays() == null ? 0L : payment.getVipDays();
        if (days <= 0) return;

        accountVipRepository.findByIdForUpdate(gameAccountId).ifPresent(vip -> {
            long now = Instant.now().getEpochSecond();
            long base = vip.getSubscriptionDate() == null ? 0L : vip.getSubscriptionDate();
            vip.setSubscriptionDate(Math.max(now, base - days * SECONDS_PER_DAY));
            accountVipRepository.save(vip);
        });

        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setUpdatedAt(LocalDateTime.now());
        paymentRepository.save(payment);
        log.info("Estorno aplicado: {} dia(s) removidos da conta {}.", days, payment.getAccountId());
    }

    private boolean isSignatureValid(String dataId, String xSignature, String xRequestId) {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            return true;
        }
        if (xSignature == null || xRequestId == null) {
            return false;
        }

        String ts = null;
        String v1 = null;
        for (String part : xSignature.split(",")) {
            String[] kv = part.trim().split("=", 2);
            if (kv.length != 2) continue;
            if ("ts".equals(kv[0])) ts = kv[1];
            if ("v1".equals(kv[0])) v1 = kv[1];
        }
        if (ts == null || v1 == null) {
            return false;
        }

        String manifest = "id:" + dataId + ";request-id:" + xRequestId + ";ts:" + ts + ";";
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = HexFormat.of().formatHex(
                    mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8)));
            return MessageDigestWrapper.constantTimeEquals(expected, v1);
        } catch (Exception e) {
            log.warn("Falha ao validar assinatura do webhook MP: {}", e.getMessage());
            return false;
        }
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) return value;
        }
        return null;
    }

    private static Map<String, Object> parseBody(String rawBody) {
        if (rawBody == null || rawBody.isBlank()) return Map.of();
        try {
            return new ObjectMapper().readValue(rawBody, Map.class);
        } catch (Exception e) {
            return Map.of();
        }
    }

    private static String extractBodyId(Map<String, Object> body) {
        if (body == null) return null;
        Object data = body.get("data");
        if (data instanceof Map<?, ?> map) {
            Object value = map.get("id");
            return value == null ? null : String.valueOf(value);
        }
        return null;
    }

    private static String extractBodyString(Map<String, Object> body, String key) {
        if (body == null) return null;
        Object value = body.get(key);
        return value == null ? null : String.valueOf(value);
    }

    /** Comparação em tempo constante sem depender de APIs extras. */
    private static final class MessageDigestWrapper {
        private MessageDigestWrapper() {}

        static boolean constantTimeEquals(String expected, String actual) {
            if (expected.length() != actual.length()) return false;
            int diff = 0;
            for (int i = 0; i < expected.length(); i++) {
                diff |= expected.charAt(i) ^ actual.charAt(i);
            }
            return diff == 0;
        }
    }
}
