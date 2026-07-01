package wrathbrasil.controllers.shop;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import wrathbrasil.domain.auth.Notice;
import wrathbrasil.domain.dto.ApiResponse;
import wrathbrasil.dto.PurchaseProductRequest;
import wrathbrasil.dto.PurchaseRequest;
import wrathbrasil.services.auth.AccountVipService;
import wrathbrasil.services.auth.AccountWrathBrasilService;
import wrathbrasil.services.auth.AzerothSoapService;
import wrathbrasil.services.shop.ShopService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/shop")
public class ShopController {

    @Autowired
    private ShopService shopService;

    @Autowired
    private AccountWrathBrasilService accountWrathBrasilService;
    @Autowired
    private AzerothSoapService azerothSoapService;
    @Autowired
    private AccountVipService accountVipService;

    @GetMapping("/noticias")
    public ResponseEntity<List<Notice>> getNoticias() {
        List<Notice> noticias = shopService.getAllNoticiasOrderedByDate();
        return ResponseEntity.ok(noticias);
    }

    @PostMapping("/direct-checkout")
    public ResponseEntity<ApiResponse> directCheckout(@RequestBody PurchaseRequest request) {

        shopService.processPurchaseDirect(
                request.accountId(),
                request.charName(),
                request.itemId()
        );

        return ResponseEntity.ok(
                new ApiResponse("SUCCESS", "Item enviado com sucesso! Verifique o correio.")
        );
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

    @GetMapping("/atualizar-vip")
    public ResponseEntity<?> getAtualizarVip() {
        try {
            return ResponseEntity.ok(azerothSoapService.executeCommand("svipreload"));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Erro ao buscar categorias."));
        }
    }

    @PostMapping("/product-checkout")
    public ResponseEntity<?> productCheckout(@RequestBody PurchaseProductRequest request) {
        try {
            shopService.processPurchaseProduct(
                    request.accountId(),
                    request.charName(),
                    request.productId()
            );

            return ResponseEntity.ok(Map.of("message", "Compra realizada! Verifique seu correio no jogo."));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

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

    @GetMapping("/items-drop-mobs")
    public ResponseEntity<?> getDropModItems(@RequestParam String nome, Long accountId) {
        return ResponseEntity.ok(shopService.getDropModItems(nome, accountId));
    }

    @GetMapping("/{accountId}/balance")
    public ResponseEntity<Map<String, Integer>> getBalance(@PathVariable Long accountId) {
        Integer balance = accountWrathBrasilService.getBalance(accountId);
        return ResponseEntity.ok(Map.of("wbPoints", balance));
    }

    @GetMapping("/{accountId}/vip-days")
    public ResponseEntity<Map<String, Integer>> getVipDays(
            @PathVariable Long accountId
    ) {

        Integer vipDays = accountVipService.getVipDays(accountId);

        return ResponseEntity.ok(
                Map.of("vipDays", vipDays)
        );
    }

}