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
                    request.itemId(),
                    request.price()
            );

            return ResponseEntity.ok(Map.of("message", "Compra realizada! Verifique seu correio no jogo."));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}