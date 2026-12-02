package lichforge.services.auth;

import com.mercadopago.MercadoPagoConfig;
import com.mercadopago.client.preference.*;
import com.mercadopago.resources.preference.Preference;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lichforge.domain.auth.CashPackage;
import lichforge.domain.auth.Payments;
import lichforge.domain.enums.PaymentStatus;
import lichforge.dto.VipPackageResponse;
import lichforge.exceptions.RegraNegocioException;
import lichforge.repositories.auth.CashPackageRepository;
import lichforge.repositories.auth.PaymentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/** Cria preferências de pagamento. A "moeda" dos pacotes é sempre dias VIP. */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final CashPackageRepository cashPackageRepository;

    @Value("${mercadopago.access.token}")
    private String token;

    @Value("${mercadopago.webhook.url:https://wrathbrasil-brasil-backend-productions.up.railway.app/webhook/mercadopago}")
    private String notificationUrl;

    /** Voltas do Mercado Pago: a aba VIP da conta, que lê ?pagamento= e mostra o resultado. */
    @Value("${mercadopago.backurl.success:https://lichforge.com.br/conta?aba=vip&pagamento=aprovado}")
    private String successUrl;

    @Value("${mercadopago.backurl.pending:https://lichforge.com.br/conta?aba=vip&pagamento=pendente}")
    private String pendingUrl;

    @Value("${mercadopago.backurl.failure:https://lichforge.com.br/conta?aba=vip&pagamento=erro}")
    private String failureUrl;

    @Value("${mercadopago.installments:12}")
    private Integer installments;

    @Value("${mercadopago.exclude-ticket:true}")
    private Boolean excludeTicket;

    /** Pacotes ativos e válidos, do mais barato ao mais caro. */
    public List<VipPackageResponse> listActivePackages() {
        return cashPackageRepository.findByActiveTrueOrderByPriceBRLAsc().stream()
                .filter(p -> p.getVipDays() != null && p.getVipDays() > 0
                        && p.getPriceBRL() != null && p.getPriceBRL().signum() > 0)
                .map(p -> new VipPackageResponse(p.getId(), p.getTitle(), p.getVipDays(), p.getPriceBRL()))
                .toList();
    }

    @Transactional
    public String createPayment(Long accountId, String packageId) throws Exception {
        if (accountId == null) {
            throw new RegraNegocioException("Informe a conta.");
        }
        if (packageId == null || packageId.isBlank()) {
            throw new RegraNegocioException("Escolha um pacote.");
        }

        CashPackage pack = cashPackageRepository.findById(packageId)
                .orElseThrow(() -> new RegraNegocioException("Pacote inválido."));
        if (Boolean.FALSE.equals(pack.getActive())) {
            throw new RegraNegocioException("Este pacote não está disponível no momento.");
        }
        if (pack.getVipDays() == null || pack.getVipDays() < 1
                || pack.getPriceBRL() == null || pack.getPriceBRL().signum() <= 0) {
            throw new RegraNegocioException("Pacote com configuração inválida.");
        }

        Payments payment = new Payments();
        payment.setAccountId(accountId);
        payment.setVipDays(pack.getVipDays());
        payment.setAmount(pack.getPriceBRL().longValue());
        payment.setStatus(PaymentStatus.PENDING);
        payment.setProcessed(false);
        payment.setCreatedAt(LocalDateTime.now());
        payment = paymentRepository.save(payment);

        // O external_reference usa o ID gerado no banco para ligar o webhook ao pagamento.
        payment.setExternalReference(payment.getId().toString());
        paymentRepository.save(payment);

        MercadoPagoConfig.setAccessToken(token);

        PreferenceBackUrlsRequest backUrls = PreferenceBackUrlsRequest.builder()
                .success(successUrl)
                .pending(pendingUrl)
                .failure(failureUrl)
                .build();

        PreferencePaymentMethodsRequest paymentMethods = PreferencePaymentMethodsRequest.builder()
                .excludedPaymentMethods(excludeTicket
                        ? List.of(PreferencePaymentMethodRequest.builder().id("bolbradesco").build())
                        : List.of())
                .excludedPaymentTypes(excludeTicket
                        ? List.of(PreferencePaymentTypeRequest.builder().id("ticket").build())
                        : List.of())
                .installments(installments)
                .build();

        PreferenceItemRequest item = PreferenceItemRequest.builder()
                .title(pack.getTitle())
                .quantity(1)
                .unitPrice(pack.getPriceBRL())
                .build();

        PreferenceRequest preference = PreferenceRequest.builder()
                .items(List.of(item))
                .paymentMethods(paymentMethods)
                .externalReference(payment.getId().toString())
                .notificationUrl(notificationUrl)
                .backUrls(backUrls)
                .autoReturn("approved")
                .build();

        Preference pref = new PreferenceClient().create(preference);
        log.info("Preferência MP criada: pagamento {} -> {}", payment.getId(), pref.getId());
        return pref.getInitPoint();
    }
}
