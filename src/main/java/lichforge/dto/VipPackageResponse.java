package lichforge.dto;

import java.math.BigDecimal;

/** Pacote VIP à venda, como a página da conta mostra. */
public record VipPackageResponse(
        String id,
        String title,
        long vipDays,
        BigDecimal priceBrl
) {
}
