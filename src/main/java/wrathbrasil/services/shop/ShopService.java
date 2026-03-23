package wrathbrasil.services.shop;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import wrathbrasil.domain.auth.AccountWrathBrasil;
import wrathbrasil.domain.auth.ShopHistory;
import wrathbrasil.domain.auth.ShopItems;
import wrathbrasil.dto.ShopCategoryResponse;
import wrathbrasil.dto.ShopItemResponse;
import wrathbrasil.repositories.auth.AccountWrathBrasilRepository;
import wrathbrasil.repositories.auth.ShopCategoryRepository;
import wrathbrasil.repositories.auth.ShopHistoryRepository;
import wrathbrasil.repositories.auth.ShopItemsRepository;
import wrathbrasil.services.auth.AzerothSoapService;

import java.util.List;

@Service
public class ShopService {
    @Autowired
    private AccountWrathBrasilRepository accountRepository;

    @Autowired
    private AzerothSoapService soapService;

    @Autowired
    private ShopHistoryService historyService;

    @Autowired
    private ShopCategoryRepository categoryRepository;

    @Autowired
    private ShopItemsRepository itemRepository;

    // 🔹 LISTAR CATEGORIAS
    @Transactional("authTransactionManager")
    public List<ShopCategoryResponse> getCategories() {
        return categoryRepository.findAllByOrderByLabelPtAsc()
                .stream()
                .map(cat -> new ShopCategoryResponse(
                        cat.getId(),
                        cat.getLabelPt(),
                        cat.getLabelEn()
                ))
                .toList();
    }

    // 🔹 LISTAR ITENS
    @Transactional("authTransactionManager")
    public List<ShopItemResponse> getItems() {
        return itemRepository.findAllByOrderByWbPointsDesc()
                .stream()
                .map(item -> new ShopItemResponse(
                        item.getId(),
                        item.getName(),
                        item.getCategoryId(),
                        item.getRarity(),
                        item.getWbPoints(),
                        item.getIsNew(),
                        item.getImageUrl(),
                        item.getWowheadLink()
                ))
                .toList();
    }

    @Transactional("authTransactionManager")
    public void processPurchase(Long accountId, String charName, Integer itemId) throws Exception {

        AccountWrathBrasil account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Conta não encontrada."));

        ShopItems item = itemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Item não encontrado."));

        // criar coluna
//        if (Boolean.FALSE.equals(item.getIsActive())) {
//            throw new RuntimeException("Item indisponível.");
//        }

        int precoReal = item.getWbPoints();

        if (account.getWbPoints() < precoReal) {
            throw new RuntimeException("Saldo insuficiente!");
        }

        ShopHistory history = new ShopHistory(accountId, charName, itemId, precoReal);

        try {
            String response = soapService.sendItemToChar(charName, itemId);

            account.setWbPoints(account.getWbPoints() - precoReal);
            accountRepository.save(account);

            history.setStatus("SUCCESS");
            history.setSoapResponse(response);
        } catch (Exception e) {
            history.setStatus("FAILED");
            history.setSoapResponse("ERRO: " + e.getMessage());
        } finally {
            historyService.saveIndependent(history);

            if ("FAILED".equals(history.getStatus())) {
                throw new RuntimeException("Falha na entrega do item. Os pontos não foram debitados.");
            }
        }
    }
}
