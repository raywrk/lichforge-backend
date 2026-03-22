package wrathbrasil.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
public class CreatePaymentDTO {
    private Long accountId;
    private String packageId;
}