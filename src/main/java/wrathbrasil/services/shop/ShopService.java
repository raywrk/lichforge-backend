package wrathbrasil.services.shop;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import wrathbrasil.domain.auth.*;
import wrathbrasil.domain.characters.ItemInstance;
import wrathbrasil.domain.characters.Mail;
import wrathbrasil.domain.characters.MailItems;
import wrathbrasil.dto.DropMobItemResponse;
import wrathbrasil.dto.ShopCategoryResponse;
import wrathbrasil.dto.ShopItemResponse;
import wrathbrasil.exceptions.RegraNegocioException;
import wrathbrasil.repositories.auth.*;
import wrathbrasil.repositories.characters.ItemInstanceRepository;
import wrathbrasil.repositories.characters.MailItemsRepository;
import wrathbrasil.repositories.characters.MailRepository;
import wrathbrasil.repositories.characters.PlayerCharacterRepository;
import wrathbrasil.services.auth.AccountVipService;
import wrathbrasil.services.auth.AzerothSoapService;
import wrathbrasil.services.auth.VipReloadService;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class ShopService {
    @Autowired private AccountWrathBrasilRepository accountRepository;
    @Autowired private AzerothSoapService soapService;
    @Autowired private ShopHistoryService historyService;
    @Autowired private ShopCategoryRepository categoryRepository;
    @Autowired private ShopItemsRepository itemRepository;
    @Autowired private AccountVipRepository accountVipRepository;
    @Autowired private ItemInstanceRepository itemInstanceRepo;
    @Autowired private MailRepository mailRepo;
    @Autowired private MailItemsRepository mailItemsRepo;
    @Autowired private PlayerCharacterRepository playerCharacterRepository;
    @Autowired private ShopProductRepository shopProductRepository;
    @Autowired private VipReloadService vipReloadService;
    @Autowired private AccountVipService accountVipService;
    @Autowired private NoticeRepository noticeRepository;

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

    @Transactional("authTransactionManager") // Garante que lê do banco 'auth'
    public List<Notice> getAllNoticiasOrderedByDate() {
        return noticeRepository.findAllByOrderByPublishedAtDesc();
    }

    // 🔹 LISTAR ITENS
    @Cacheable("shop_items")
    @Transactional("authTransactionManager")
    public List<ShopItemResponse> getItems() {
        return itemRepository.findAllByOrderByWbPointsDesc()
                .stream()
                .map(item -> new ShopItemResponse(
                        item.getIdLoja(),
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


//    @Transactional("authTransactionManager")
//    public List<DropMobItemResponse> getDropModItems() {
//        return itemRepository.findDropsProfessor();
//    }
    @Transactional("authTransactionManager")
    public List<DropMobItemResponse> getDropModItems(String nome, Long accountId) {

        Integer vipDays = accountVipService.getVipDays(accountId);
        if(vipDays < 1){
            throw new RegraNegocioException(
                    "Consulta disponível apenas para contas VIP."
            );
        }
        if (nome == null || nome.trim().length() < 6) {
            throw new RegraNegocioException(
                    "Informe pelo menos 6 caracteres para pesquisar o mob."
            );
        }
        List<DropMobItemResponse> drops = itemRepository.findDropsByMobName(nome);

        if (drops.isEmpty()) {
            throw new RegraNegocioException(
                    "Nenhum drop encontrado para o mob informado."
            );
        }

        return drops;
    }

    @Transactional("authTransactionManager")
    public void processPurchaseProduct(Long accountId, String charName, Integer productId) throws Exception {

        AccountWrathBrasil account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new RegraNegocioException("Conta não encontrada."));

        AccountVip accountVip = accountVipRepository.findById(account.getAccountId())
                .orElseThrow(() -> new RegraNegocioException("Conta não encontrada."));

        // Busca o produto (que pode ser um item avulso ou um set inteiro)
        ShopProduct product = shopProductRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Produto não encontrado na loja."));

        if (Boolean.FALSE.equals(product.getIsActive())) {
            throw new RuntimeException("Este produto está indisponível no momento.");
        }

        // Valida se o produto cadastrado tem itens vinculados a ele
        List<Integer> wowItemIds = product.getWowItemIds();
        if (wowItemIds.isEmpty()) {
            throw new RuntimeException("Erro interno: Nenhuma ID de item vinculada a este produto.");
        }

        long agora = Instant.now().getEpochSecond();

        long diasRestantes = Math.max(
                0,
                (accountVip.getSubscriptionDate() - agora) / 86400
        );

        int precoEmDias = product.getWbPoints();

        if (diasRestantes < precoEmDias) {
            throw new RuntimeException("Dias VIP insuficientes!");
        }

        ShopHistory history = new ShopHistory(accountId, charName, productId, precoEmDias);

//        int precoReal = product.getWbPoints();
//
//        if (account.getWbPoints() < precoReal) {
//            throw new RuntimeException("Saldo insuficiente!");
//        }
//
//        // Grava o histórico original
//        ShopHistory history = new ShopHistory(accountId, charName, productId, precoReal);

        try {
            // Dispara a lista de IDs para o serviço SOAP enviar por email in-game
            String response = soapService.sendMultipleItemsToChar(charName, wowItemIds);

//            account.setWbPoints(account.getWbPoints() - precoReal);
//            accountRepository.save(account);

            long novoSubscriptionDate =
                    accountVip.getSubscriptionDate() - (precoEmDias * 86400L);

            novoSubscriptionDate = Math.max(agora, novoSubscriptionDate);
            accountVip.setSubscriptionDate(novoSubscriptionDate);
            accountVipRepository.save(accountVip);

            history.setStatus("SUCCESS");
            history.setSoapResponse(response);
        } catch (Exception e) {
            history.setStatus("FAILED");
            history.setSoapResponse("ERRO: " + e.getMessage());
        } finally {
            historyService.saveIndependent(history);

            if ("FAILED".equals(history.getStatus())) {
                throw new RuntimeException("Falha na entrega dos itens via SOAP. Seus dias VIP não foram debitados.");
            }
        }
    }



    @Transactional("authTransactionManager")
    public void processPurchase(Long accountId, String charName, Integer itemId) throws Exception {

        AccountWrathBrasil account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new RegraNegocioException("Conta não encontrada."));

        ShopItems item = itemRepository.findByIdLoja(itemId)
                .orElseThrow(() -> new RuntimeException("Item não encontrado."));

        AccountVip accountVip = accountVipRepository.findById(account.getAccountId())
                .orElseThrow(() -> new RegraNegocioException("Conta não encontrada."));

        long agora = Instant.now().getEpochSecond();

        long diasRestantes = Math.max(
                0,
                (accountVip.getSubscriptionDate() - agora) / 86400
        );

        int precoEmDias = item.getWbPoints();

        if (diasRestantes < precoEmDias) {
            throw new RuntimeException("Dias VIP insuficientes!");
        }

        ShopHistory history = new ShopHistory(accountId, charName, itemId, precoEmDias);

        try {
            String response = soapService.sendItemToChar(charName, item.getId());
//            account.setWbPoints(account.getWbPoints() - precoReal);
//            accountRepository.save(account);

            long novoSubscriptionDate =
                    accountVip.getSubscriptionDate() - (precoEmDias * 86400L);

            novoSubscriptionDate = Math.max(agora, novoSubscriptionDate);
            accountVip.setSubscriptionDate(novoSubscriptionDate);
            accountVipRepository.save(accountVip);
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

    @Transactional("charactersTransactionManager")
    public Long characterId (String charName) {
        Long chararacterId = playerCharacterRepository.findGuidByName(charName)
                .orElseThrow(() -> new RuntimeException("Personagem não encontrado."));
        return chararacterId;
    }

//    @Transactional("authTransactionManager")
//    public void processPurchaseDirect(Long accountId, String charName, Integer itemId) throws Exception {
//
//        Long charId = characterId(charName);
//
//        String mensagemImersiva = "Saudações, Herói de Azeroth!\n\n" +
//                "Seu pedido foi processado com sucesso pelos nossos batedores.\n" +
//                "O item solicitado foi anexado a esta correspondência e já está pronto para o uso.\n\n" +
//                "Que este equipamento o auxilie em suas conquistas na Cidadela da Coroa de Gelo!\n\n" +
//                "Atenciosamente,\n" +
//                "Equipe Wrath Brasil.";
//
//        sendDirectMail(
//                charId,
//                itemId,
//                "Encomenda da Loja: Wrath Brasil", // Assunto mais "oficial"
//                mensagemImersiva
//        );
//
//        // historyService.save(...)
//    }


    @Transactional
    public void processPurchaseDirect(Long accountId, String charName, Integer itemId) {

//        AccountWrathBrasil account = accountRepository.findById(accountId)
//                .orElseThrow(() -> new RegraNegocioException("Conta não encontrada."));

        AccountWrathBrasil account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new RegraNegocioException("Conta não encontrada."));

//        ShopItems item = itemRepository.findById(itemId)
//                .orElseThrow(() -> new RegraNegocioException("Item não encontrado."));

        ShopItems item = itemRepository.findByIdLoja(itemId)
                .orElseThrow(() -> new RegraNegocioException("Item não encontrado."));

//        if (Boolean.FALSE.equals(item.getIsActive())) {
//            throw new RuntimeException("Item indisponível.");
//        }

        int preco = item.getWbPoints();

        if (account.getWbPoints() < preco) {
            throw new RegraNegocioException("Saldo insuficiente.");
        }

        Long charId = characterId(charName);

        ShopHistory history = new ShopHistory(accountId, charName, itemId, preco);

        try {
            String mensagem = buildMailMessage();

            sendDirectMail(
                    charId,
                    item.getId(),
                    "Encomenda da Loja: Wrath Brasil",
                    mensagem
            );

            account.setWbPoints(account.getWbPoints() - preco);
            accountRepository.save(account);

            history.setStatus("SUCCESS");
            history.setSoapResponse("DELIVERED VIA DIRECT MAIL");

        } catch (Exception e) {
            history.setStatus("FAILED");
            history.setSoapResponse(e.getMessage());

            throw new RegraNegocioException("Erro ao enviar item: " + e.getMessage());
        } finally {
            historyService.saveIndependent(history);
        }
    }

    private String buildMailMessage() {
        return "Saudações, Herói de Azeroth!\n\n" +
                "Seu pedido foi processado com sucesso.\n" +
                "O item já está anexado a esta correspondência.\n\n" +
                "Boa sorte em suas batalhas!\n\n" +
                "Equipe Wrath Brasil.";
    }

    @Transactional(value = "charactersTransactionManager", propagation = Propagation.REQUIRES_NEW)
    public void sendDirectMail(Long charGuid, Integer itemEntry, String subject, String body) {

        Long nextItemGuid = Optional.ofNullable(itemInstanceRepo.getMaxGuid()).orElse(0L) + 1;
        Long nextMailId = Optional.ofNullable(mailRepo.getMaxId()).orElse(0L) + 1;

        // 2. Cria o Item com ID manual
        ItemInstance item = new ItemInstance();
        item.setGuid(nextItemGuid);
        item.setItemEntry(itemEntry);
        item.setOwner_guid(0L);
        itemInstanceRepo.save(item);

        // 3. Cria o Mail com ID manual
        Mail mail = new Mail();
        mail.setId(nextMailId);
        mail.setSender(1);
        mail.setStationery(61);
        mail.setReceiver(charGuid);
        mail.setSubject(subject);
        mail.setBody(body);

        long nowInSeconds = System.currentTimeMillis() / 1000;
        mail.setDeliver_time(nowInSeconds); // Aqui não pode ser nulo!
        mail.setExpire_time(nowInSeconds + (30 * 24 * 60 * 60)); // 30 dias
        // ... set times ...
        mailRepo.save(mail);

        // 4. Vincula
        MailItems mailItem = new MailItems(nextItemGuid, nextMailId, charGuid);
        mailItemsRepo.save(mailItem);
    }
}
