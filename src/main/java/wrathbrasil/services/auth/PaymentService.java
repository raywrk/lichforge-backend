package wrathbrasil.services.auth;

import com.mercadopago.MercadoPagoConfig;
import com.mercadopago.client.MercadoPagoClient;
import com.mercadopago.client.preference.*;
import com.mercadopago.resources.preference.Preference;
import jakarta.transaction.Transactional;
import lombok.*;
import org.springframework.stereotype.Service;
import wrathbrasil.domain.auth.CashPackage;
import wrathbrasil.domain.auth.Payments;
import wrathbrasil.domain.enums.PaymentStatus;
import wrathbrasil.dto.CreatePaymentDTO;
import wrathbrasil.dto.CreatePreferenceResponseDTO;
import wrathbrasil.repositories.auth.CashPackageRepository;
import wrathbrasil.repositories.auth.PaymentRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import wrathbrasil.services.exceptions.PaymentGatewayException;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final CashPackageRepository cashPackageRepository;

    @Value("${mercadopago.access.token}")
    private String token;

    @Transactional
    public String createPayment(Long accountId, String packageId) throws Exception {
        CashPackage pack = cashPackageRepository.findById(packageId)
                .orElseThrow(() -> new RuntimeException("Pacote inválido"));

        Payments payment = new Payments();
        payment.setAccountId(accountId);
        payment.setWbPoints(pack.getPoints());
        payment.setAmount(pack.getPriceBRL().longValue());
        payment.setStatus(PaymentStatus.PENDING);
        payment.setProcessed(false);

        // 1. Salva para gerar o ID
        payment = paymentRepository.save(payment);

        // 2. AGORA SETA O EXTERNAL REFERENCE COM O ID GERADO
        payment.setExternalReference(payment.getId().toString());
        paymentRepository.save(payment); // Atualiza no banco

        MercadoPagoConfig.setAccessToken(token);

//        PreferenceItemRequest item = PreferenceItemRequest.builder()
//                .title(pack.getTitle())
//                .quantity(1)
//                .unitPrice(pack.getPriceBRL())
//                .build();
//
//        PreferenceRequest preference = PreferenceRequest.builder()
//                .items(List.of(item))
//                .externalReference(payment.getId().toString()) // Envia o ID para o MP
//                .notificationUrl("https://8a87-2804-1b1-fd03-272-d95f-816d-d6dd-e6e4.ngrok-free.app/webhook/mercadopago")
//                .build();

        // 1. Configura a exclusão de métodos de pagamento (Boleto)
        List<PreferencePaymentMethodRequest> excludedMethods = List.of(
                PreferencePaymentMethodRequest.builder().id("bolbradesco").build() // ID do boleto no Brasil
        );

        // 2. Configura a exclusão de tipos de pagamento (opcional, para ser mais radical)
        List<PreferencePaymentTypeRequest> excludedTypes = List.of(
                PreferencePaymentTypeRequest.builder().id("ticket").build() // "ticket" engloba boletos e casas lotéricas
        );

        PreferenceBackUrlsRequest backUrls = PreferenceBackUrlsRequest.builder()
                .success("https://feb0-2804-1b1-fd03-272-d95f-816d-d6dd-e6e4.ngrok-free.app/comprar-cash/success") // URL do seu Angular para sucesso
                .pending("https://feb0-2804-1b1-fd03-272-d95f-816d-d6dd-e6e4.ngrok-free.app/comprar-cash?status=pending") // URL para boleto/pix aguardando
                .failure("https://feb0-2804-1b1-fd03-272-d95f-816d-d6dd-e6e4.ngrok-free.app/comprar-cash?status=error")   // URL caso o cara cancele ou dê erro
                .build();

        PreferencePaymentMethodsRequest paymentMethods = PreferencePaymentMethodsRequest.builder()
                .excludedPaymentMethods(excludedMethods)
                .excludedPaymentTypes(excludedTypes)
                .installments(12) // Permite parcelar em até 12x no cartão
                .build();

        PreferenceItemRequest item = PreferenceItemRequest.builder()
                .title(pack.getTitle())
                .quantity(1)
                .unitPrice(pack.getPriceBRL())
                .build();

        PreferenceRequest preference = PreferenceRequest.builder()
                .items(List.of(item))
                .paymentMethods(paymentMethods) // <--- Adiciona as restrições aqui
                .externalReference(payment.getId().toString())
                .notificationUrl("https://8a87-2804-1b1-fd03-272-d95f-816d-d6dd-e6e4.ngrok-free.app/webhook/mercadopago")
                .backUrls(backUrls)
                .autoReturn("approved")
                .build();

        PreferenceClient client = new PreferenceClient();
        Preference pref = client.create(preference);

        return pref.getInitPoint();
    }

}