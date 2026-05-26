package wrathbrasil.dto;

public record PurchaseProductRequest(
        Long accountId,
        String charName,
        Integer productId // Agora usamos o ID da nossa tabela de produtos
) {}