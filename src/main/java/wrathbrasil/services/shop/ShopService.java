package wrathbrasil.services.shop;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import wrathbrasil.domain.auth.AccountWrathBrasil;
import wrathbrasil.repositories.auth.AccountWrathBrasilRepository;
import wrathbrasil.services.auth.AzerothSoapService;

@Service
public class ShopService {
    @Autowired
    private AccountWrathBrasilRepository accountRepository;

    @Autowired
    private AzerothSoapService soapService;

    @Transactional("authTransactionManager")
    public void processPurchase(Long accountId, String charName, Integer itemId, Integer price) throws Exception {
        // 1. Busca a conta do Ray/Jogador no banco Auth
        AccountWrathBrasil account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Conta não encontrada."));

        // 2. Verifica se o saldo de WBPoints é suficiente
        if (account.getWbPoints() < price) {
            throw new RuntimeException("Saldo insuficiente! Você precisa de " + price + " WBPoints.");
        }

        // 3. Deduz os pontos e salva
        account.setWbPoints(account.getWbPoints() - price);
        accountRepository.save(account);

        // 4. Se o desconto deu certo, chama o SOAP para entregar o item no jogo
        // O comando .send items já cuida de mandar pro mail do char
        soapService.sendItemToChar(charName, itemId);
    }
}
