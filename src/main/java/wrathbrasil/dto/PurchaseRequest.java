package wrathbrasil.dto;

public record PurchaseRequest(Long accountId, String charName, Integer itemId, Integer price) {}
