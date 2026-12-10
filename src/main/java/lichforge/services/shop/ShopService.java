package lichforge.services.shop;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lichforge.domain.auth.AccountVip;
import lichforge.domain.auth.Notice;
import lichforge.domain.auth.ShopHistory;
import lichforge.domain.auth.ShopItems;
import lichforge.domain.auth.ShopProduct;
import lichforge.domain.auth.ShopProductItem;
import lichforge.dto.DropMobItemResponse;
import lichforge.dto.ShopCategoryResponse;
import lichforge.dto.ShopItemResponse;
import lichforge.exceptions.RegraNegocioException;
import lichforge.repositories.auth.AccountVipRepository;
import lichforge.repositories.auth.NoticeRepository;
import lichforge.repositories.auth.ShopCategoryRepository;
import lichforge.repositories.auth.ShopItemsRepository;
import lichforge.repositories.auth.ShopProductRepository;
import lichforge.repositories.characters.PlayerCharacterRepository;
import lichforge.services.auth.AccountVipService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Loja 100% em dias VIP, com suporte a itens empilháveis e não empilháveis. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShopService {

    private static final long SECONDS_PER_DAY = 86_400L;
    private static final int MAX_STACK_COUNT = 1000;

    private final ShopHistoryService historyService;
    private final ShopCategoryRepository categoryRepository;
    private final ShopItemsRepository itemRepository;
    private final AccountVipRepository accountVipRepository;
    private final PlayerCharacterRepository playerCharacterRepository;
    private final ShopProductRepository shopProductRepository;
    private final AccountVipService accountVipService;
    private final NoticeRepository noticeRepository;
    private final MailDeliveryService mailDeliveryService;
    private final MobDropQuery mobDropQuery;

    @Value("${shop.mail.subject:Encomenda da Loja: LichForge}")
    private String mailSubject;

    @Value("${shop.mail.body:Seu pedido foi entregue pelo correio do jogo. Boa sorte em suas batalhas!}")
    private String mailBody;

    @Transactional("authTransactionManager")
    public List<ShopCategoryResponse> getCategories() {
        return categoryRepository.findAllByOrderByLabelPtAsc()
                .stream()
                .map(cat -> new ShopCategoryResponse(cat.getId(), cat.getLabelPt(), cat.getLabelEn()))
                .toList();
    }

    @Transactional("authTransactionManager")
    public List<Notice> getAllNoticiasOrderedByDate() {
        return noticeRepository.findAllByOrderByPublishedAtDesc();
    }

    @Cacheable("shop_items")
    @Transactional("authTransactionManager")
    public List<ShopItemResponse> getItems() {
        return itemRepository.findAllByOrderByVipDaysDesc()
                .stream()
                .map(item -> new ShopItemResponse(
                        item.getIdLoja(),
                        item.getName(),
                        item.getCategoryId(),
                        item.getRarity(),
                        item.getVipDays(),
                        item.getVipDays(),
                        item.getIsNew(),
                        item.getIsActive(),
                        item.isStackable(),
                        item.getEffectiveStackSize(),
                        item.getEffectiveMaxQuantity(),
                        item.getImageUrl(),
                        item.getWowheadLink()
                ))
                .toList();
    }

    @Transactional("authTransactionManager")
    public List<DropMobItemResponse> getDropModItems(String nome, Long accountId) {
        Integer vipDays = accountVipService.getVipDays(accountId);
        if (vipDays == null || vipDays < 1) {
            throw new RegraNegocioException("Consulta disponível apenas para contas VIP.");
        }
        if (nome == null || nome.trim().length() < 6) {
            throw new RegraNegocioException("Informe pelo menos 6 caracteres para pesquisar o mob.");
        }

        List<DropMobItemResponse> drops = mobDropQuery.byMobName(nome.trim());
        if (drops.isEmpty()) {
            throw new RegraNegocioException("Nenhum drop encontrado para o mob informado.");
        }
        return drops;
    }

    /** Compatibilidade com o endpoint antigo: sempre cobra em dias VIP. */
    @Transactional("authTransactionManager")
    public void processPurchaseDirect(Long accountId, String charName, Integer itemId) {
        processPurchase(accountId, charName, itemId, 1);
    }

    @Transactional("authTransactionManager")
    public void processPurchase(Long accountId, String charName, Integer itemId, Integer quantity) {
        ShopItems item = itemRepository.findByIdLoja(itemId)
                .orElseThrow(() -> new RegraNegocioException("Item não encontrado."));
        if (Boolean.FALSE.equals(item.getIsActive())) {
            throw new RegraNegocioException("Item indisponível no momento.");
        }

        int qtd = normalizeQuantity(quantity, item.getEffectiveMaxQuantity());
        int pricePerUnit = item.getVipDays() == null ? 0 : item.getVipDays();
        if (pricePerUnit < 1) {
            throw new RegraNegocioException("Este item não está disponível para compra.");
        }

        int countPerStack = item.getEffectiveStackSize() * qtd;
        if (countPerStack > MAX_STACK_COUNT) {
            throw new RegraNegocioException("Quantidade acima do limite permitido para este item.");
        }

        Long gameAccountId = accountId;
        Long charGuid = resolveCharacter(charName);
        int totalPrice = pricePerUnit * qtd;

        ShopHistory history = new ShopHistory(accountId, charName, item.getIdLoja(), totalPrice);
        history.setQuantity(qtd);

        debitVipDays(gameAccountId, totalPrice);
        try {
            List<MailDeliveryService.ItemDelivery> deliveries = item.isStackable()
                    ? List.of(new MailDeliveryService.ItemDelivery(item.getId(), countPerStack))
                    : repeat(item.getId(), qtd);

            mailDeliveryService.deliver(charGuid, deliveries, mailSubject, mailBody);
            history.setStatus("SUCCESS");
            history.setSoapResponse("DELIVERED VIA MAIL");
        } catch (Exception e) {
            refundVipDays(gameAccountId, totalPrice);
            history.setStatus("FAILED");
            history.setSoapResponse("ERRO: " + e.getMessage());
            log.error("Falha ao entregar item {} para {}", item.getIdLoja(), charName, e);
            throw new RegraNegocioException("Falha na entrega do item. Seus dias VIP não foram debitados.");
        } finally {
            historyService.saveIndependent(history);
        }
    }

    @Transactional("authTransactionManager")
    public void processPurchaseProduct(Long accountId, String charName, Integer productId, Integer quantity) {
        ShopProduct product = shopProductRepository.findById(productId)
                .orElseThrow(() -> new RegraNegocioException("Produto não encontrado na loja."));
        if (Boolean.FALSE.equals(product.getIsActive())) {
            throw new RegraNegocioException("Produto indisponível no momento.");
        }

        List<ShopProductItem> productItems = product.getItems();
        if (productItems == null || productItems.isEmpty()) {
            throw new RegraNegocioException("Produto sem itens vinculados.");
        }

        int qtd = normalizeQuantity(quantity, product.getEffectiveMaxQuantity());
        int pricePerUnit = product.getVipDays() == null ? 0 : product.getVipDays();
        if (pricePerUnit < 1) {
            throw new RegraNegocioException("Este produto não está disponível para compra.");
        }

        List<MailDeliveryService.ItemDelivery> deliveries = buildProductDeliveries(productItems, qtd);
        int totalPrice = pricePerUnit * qtd;

        Long gameAccountId = accountId;
        Long charGuid = resolveCharacter(charName);

        ShopHistory history = new ShopHistory(accountId, charName, productId, totalPrice);
        history.setQuantity(qtd);

        debitVipDays(gameAccountId, totalPrice);
        try {
            mailDeliveryService.deliver(charGuid, deliveries, mailSubject, mailBody);
            history.setStatus("SUCCESS");
            history.setSoapResponse("DELIVERED VIA MAIL");
        } catch (Exception e) {
            refundVipDays(gameAccountId, totalPrice);
            history.setStatus("FAILED");
            history.setSoapResponse("ERRO: " + e.getMessage());
            log.error("Falha ao entregar produto {} para {}", productId, charName, e);
            throw new RegraNegocioException("Falha na entrega dos itens. Seus dias VIP não foram debitados.");
        } finally {
            historyService.saveIndependent(history);
        }
    }

    private List<MailDeliveryService.ItemDelivery> buildProductDeliveries(
            List<ShopProductItem> productItems, int quantity) {
        List<MailDeliveryService.ItemDelivery> deliveries = new ArrayList<>();
        for (ShopProductItem productItem : productItems) {
            int units = productItem.getEffectiveQuantity() * quantity;
            if (productItem.isStackable()) {
                if (units > MAX_STACK_COUNT) {
                    throw new RegraNegocioException("Pilha acima do limite permitido em um dos itens do produto.");
                }
                deliveries.add(new MailDeliveryService.ItemDelivery(productItem.getWowItemId(), units));
            } else {
                deliveries.addAll(repeat(productItem.getWowItemId(), units));
            }
        }
        return deliveries;
    }

    private List<MailDeliveryService.ItemDelivery> repeat(Integer itemId, int times) {
        List<MailDeliveryService.ItemDelivery> deliveries = new ArrayList<>(times);
        for (int i = 0; i < times; i++) {
            deliveries.add(new MailDeliveryService.ItemDelivery(itemId, 1));
        }
        return deliveries;
    }

    private int normalizeQuantity(Integer quantity, int max) {
        int qtd = quantity == null ? 1 : quantity;
        if (qtd < 1 || qtd > max) {
            throw new RegraNegocioException("Quantidade inválida. Limite por compra: " + max + ".");
        }
        return qtd;
    }

    private Long resolveCharacter(String charName) {
        if (charName == null || charName.isBlank()) {
            throw new RegraNegocioException("Informe o personagem.");
        }
        return playerCharacterRepository.findGuidByName(charName.trim())
                .orElseThrow(() -> new RegraNegocioException("Personagem não encontrado."));
    }

    private void debitVipDays(Long gameAccountId, long days) {
        AccountVip vip = accountVipRepository.findByIdForUpdate(gameAccountId)
                .orElseThrow(() -> new RegraNegocioException("Conta VIP não encontrada."));

        long now = Instant.now().getEpochSecond();
        long remainingDays = Math.max(0, (vip.getSubscriptionDate() - now) / SECONDS_PER_DAY);
        if (remainingDays < days) {
            throw new RegraNegocioException("Dias VIP insuficientes.");
        }

        long newDate = Math.max(now, vip.getSubscriptionDate() - days * SECONDS_PER_DAY);
        vip.setSubscriptionDate(newDate);
        accountVipRepository.save(vip);
    }

    private void refundVipDays(Long gameAccountId, long days) {
        accountVipRepository.findByIdForUpdate(gameAccountId).ifPresent(vip -> {
            vip.setSubscriptionDate(vip.getSubscriptionDate() + days * SECONDS_PER_DAY);
            accountVipRepository.save(vip);
        });
    }
}
