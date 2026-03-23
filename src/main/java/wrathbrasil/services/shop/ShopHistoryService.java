package wrathbrasil.services.shop;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import wrathbrasil.domain.auth.ShopHistory;
import wrathbrasil.repositories.auth.ShopHistoryRepository;

@Service
public class ShopHistoryService {
    @Autowired
    private ShopHistoryRepository historyRepository;

    @Transactional(value = "authTransactionManager", propagation = Propagation.REQUIRES_NEW)
    public void saveIndependent(ShopHistory history) {
        historyRepository.save(history);
    }
}