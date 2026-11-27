package lichforge.services.shop;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lichforge.domain.characters.ItemInstance;
import lichforge.domain.characters.Mail;
import lichforge.domain.characters.MailItems;
import lichforge.repositories.characters.ItemInstanceRepository;
import lichforge.repositories.characters.MailItemsRepository;
import lichforge.repositories.characters.MailRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Entrega de itens por correio no banco de characters, sem depender do SOAP. */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailDeliveryService {

    private static final long MAIL_EXPIRE_SECONDS = 30L * 24 * 60 * 60;
    private static final int MAX_ATTACHMENTS_PER_MAIL = 12;
    private static final int MAX_STACK_COUNT = 1000;

    private final ItemInstanceRepository itemInstanceRepository;
    private final MailRepository mailRepository;
    private final MailItemsRepository mailItemsRepository;

    public record ItemDelivery(Integer entry, int count) {}

    @Transactional(value = "charactersTransactionManager", propagation = Propagation.REQUIRES_NEW)
    public void deliver(Long charGuid, List<ItemDelivery> items, String subject, String body) {
        if (charGuid == null || items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Personagem ou lista de itens inválida.");
        }

        long nextItemGuid = Optional.ofNullable(itemInstanceRepository.getMaxGuid()).orElse(0L) + 1;
        long nextMailId = Optional.ofNullable(mailRepository.getMaxId()).orElse(0L) + 1;
        long now = System.currentTimeMillis() / 1000;

        int offset = 0;
        while (offset < items.size()) {
            int end = Math.min(offset + MAX_ATTACHMENTS_PER_MAIL, items.size());
            List<ItemDelivery> chunk = items.subList(offset, end);

            Mail mail = new Mail();
            mail.setId(nextMailId);
            mail.setSender(1);
            mail.setStationery(61);
            mail.setReceiver(charGuid);
            mail.setSubject(subject);
            mail.setBody(body);
            mail.setDeliver_time(now);
            mail.setExpire_time(now + MAIL_EXPIRE_SECONDS);
            mailRepository.save(mail);

            int index = 0;
            for (ItemDelivery item : chunk) {
                int count = Math.max(1, Math.min(item.count(), MAX_STACK_COUNT));

                ItemInstance instance = new ItemInstance();
                instance.setGuid(nextItemGuid + index);
                instance.setItemEntry(item.entry());
                instance.setOwner_guid(0L);
                instance.setCount(count);
                itemInstanceRepository.save(instance);

                mailItemsRepository.save(new MailItems(nextItemGuid + index, nextMailId, charGuid));
                index++;
            }

            log.info("Correio {} entregue ao personagem {} com {} anexo(s).",
                    nextMailId, charGuid, chunk.size());

            nextMailId++;
            nextItemGuid += chunk.size();
            offset = end;
        }
    }
}
