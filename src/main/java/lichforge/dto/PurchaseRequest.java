package lichforge.dto;

public record PurchaseRequest(Long accountId, String charName, Integer itemId, Integer quantity) {

    public PurchaseRequest {
        if (quantity == null || quantity < 1) {
            quantity = 1;
        }
    }

    public int quantityOrOne() {
        return quantity == null ? 1 : quantity;
    }
}
