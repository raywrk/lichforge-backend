package wrathbrasil.controllers.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import wrathbrasil.dto.CreatePreferenceResponseDTO;
import wrathbrasil.services.auth.PaymentService;
import wrathbrasil.dto.CreatePaymentDTO;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/create")
    public ResponseEntity<?> createPayment(@RequestBody CreatePaymentDTO dto) {
        try {
            String initPoint = paymentService.createPayment(
                    dto.getAccountId(),
                    dto.getPackageId()
            );

            return ResponseEntity.ok(Map.of(
                    "initPoint", initPoint
            ));

        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(e.getMessage());
        }
    }
}