package lichforge.controllers.shop;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lichforge.domain.auth.Notice;
import lichforge.domain.dto.ApiResponse;
import lichforge.dto.PurchaseProductRequest;
import lichforge.dto.PurchaseRequest;
import lichforge.services.auth.AccountVipService;
import lichforge.services.auth.AzerothSoapService;
import lichforge.services.shop.ShopService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/shop")
@RequiredArgsConstructor
public class ShopController {

    private final ShopService shopService;
    private final AccountVipService accountVipService;
    private final AzerothSoapService azerothSoapService;

    @GetMapping("/noticias")
    public ResponseEntity<List<Notice>> getNoticias() {
        return ResponseEntity.ok(shopService.getAllNoticiasOrderedByDate());
    }

    @PostMapping("/direct-checkout")
    public ResponseEntity<ApiResponse> directCheckout(@RequestBody PurchaseRequest request) {
        shopService.processPurchase(
                request.accountId(),
                request.charName(),
                request.itemId(),
                request.quantityOrOne()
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
                    request.itemId(),
                    request.quantityOrOne()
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
            return ResponseEntity.badRequest().body(Map.of("error", "Erro ao recarregar o VIP."));
        }
    }

    @PostMapping("/product-checkout")
    public ResponseEntity<?> productCheckout(@RequestBody PurchaseProductRequest request) {
        try {
            shopService.processPurchaseProduct(
                    request.accountId(),
                    request.charName(),
                    request.productId(),
                    request.quantityOrOne()
            );
            return ResponseEntity.ok(Map.of("message", "Compra realizada! Verifique seu correio no jogo."));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/categories")
    public ResponseEntity<?> getCategories() {
        try {
            return ResponseEntity.ok(shopService.getCategories());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Erro ao buscar categorias."));
        }
    }

    @GetMapping("/items")
    public ResponseEntity<?> getItems() {
        try {
            return ResponseEntity.ok(shopService.getItems());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Erro ao buscar itens."));
        }
    }

    @GetMapping("/items-drop-mobs")
    public ResponseEntity<?> getDropModItems(@RequestParam String nome, @RequestParam Long accountId) {
        return ResponseEntity.ok(shopService.getDropModItems(nome, accountId));
    }

    /** A moeda da loja é dias VIP; `wbPoints` permanece como alias para clients antigos. */
    @GetMapping("/{accountId}/balance")
    public ResponseEntity<Map<String, Integer>> getBalance(@PathVariable Long accountId) {
        Integer vipDays = accountVipService.getVipDays(accountId);
        return ResponseEntity.ok(Map.of("vipDays", vipDays, "wbPoints", vipDays));
    }

    @GetMapping("/{accountId}/vip-days")
    public ResponseEntity<Map<String, Integer>> getVipDays(@PathVariable Long accountId) {
        return ResponseEntity.ok(Map.of("vipDays", accountVipService.getVipDays(accountId)));
    }
}
