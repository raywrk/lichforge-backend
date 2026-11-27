package lichforge.dto;

public record PurchaseProductRequest(Long accountId, String charName, Integer productId, Integer quantity) {

    public PurchaseProductRequest {
        if (quantity == null || quantity < 1) {
            quantity = 1;
        }
    }

    public int quantityOrOne() {
        return quantity == null ? 1 : quantity;
    }
}
