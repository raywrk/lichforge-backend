package wrathbrasil.controllers.shop;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import wrathbrasil.dto.PurchaseRequest;
import wrathbrasil.services.auth.AccountWrathBrasilService;
import wrathbrasil.services.shop.ShopService;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/shop")
public class ShopController {

    @Autowired
    private ShopService shopService;

    @Autowired
    private AccountWrathBrasilService accountWrathBrasilService;

    // 🔹 GET CATEGORIES
    @GetMapping("/categories")
    public ResponseEntity<?> getCategories() {
        try {
            return ResponseEntity.ok(shopService.getCategories());
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Erro ao buscar categorias."));
        }
    }

    // 🔹 GET ITEMS
    @GetMapping("/items")
    public ResponseEntity<?> getItems() {
        try {
            return ResponseEntity.ok(shopService.getItems());
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Erro ao buscar itens."));
        }
    }

    @GetMapping("/{accountId}/balance")
    public ResponseEntity<Map<String, Integer>> getBalance(@PathVariable Long accountId) {
        Integer balance = accountWrathBrasilService.getBalance(accountId);
        return ResponseEntity.ok(Map.of("wbPoints", balance));
    }

    @PostMapping("/checkout")
    public ResponseEntity<?> checkout(@RequestBody PurchaseRequest request) {
        try {
            shopService.processPurchase(
                    request.accountId(),
                    request.charName(),
                    request.itemId()
            );

            return ResponseEntity.ok(Map.of("message", "Compra realizada! Verifique seu correio no jogo."));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }


}