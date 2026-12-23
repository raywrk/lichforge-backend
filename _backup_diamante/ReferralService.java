package lichforge.services.auth;

import lichforge.domain.auth.AccountReferral;
import lichforge.domain.auth.AccountReferralUse;
import lichforge.dto.ReferralMeResponse;
import lichforge.dto.ReferralValidateResponse;
import lichforge.exceptions.RegraNegocioException;
import lichforge.repositories.auth.AccountReferralRepository;
import lichforge.repositories.auth.AccountReferralUseRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;

/** Indicação de amigos: código automático, validação no cadastro e VIP ao confirmar o e-mail. */
@Service
public class ReferralService {

    private final AccountReferralRepository referralRepository;
    private final AccountReferralUseRepository useRepository;
    private final AccountVipService accountVipService;

    /** Dias ganhos pelo indicador a cada amigo que confirma o cadastro. */
    @Value("${referral.reward.vip-days:1}")
    private int rewardVipDays;

    // sem I, O, 0 e 1 para o código ser fácil de ler e digitar
    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int TAMANHO_CODIGO = 10;
    private final SecureRandom secureRandom = new SecureRandom();

    public ReferralService(AccountReferralRepository referralRepository,
                           AccountReferralUseRepository useRepository,
                           AccountVipService accountVipService) {
        this.referralRepository = referralRepository;
        this.useRepository = useRepository;
        this.accountVipService = accountVipService;
    }

    /** Dados exibidos na aba "Indique amigos"; o código é criado na primeira visita. */
    @Transactional(transactionManager = "authTransactionManager", rollbackFor = Exception.class)
    public ReferralMeResponse me(Long accountId) {
        String code = ensureCode(accountId);
        long confirmados = useRepository.countByReferrerAccountId(accountId);
        Long ganhos = useRepository.sumRewardVipDays(accountId);
        return new ReferralMeResponse(code, rewardVipDays, confirmados, ganhos == null ? 0 : ganhos);
    }

    /** Usado pelo cadastro para avisar se o ?ref= é válido. Não revela dono do código. */
    public ReferralValidateResponse validate(String code) {
        String normalizado = normalize(code);
        if (normalizado.isEmpty()) {
            return new ReferralValidateResponse(false, null);
        }
        return referralRepository.findByCodeIgnoreCase(normalizado)
                .map(r -> new ReferralValidateResponse(true, r.getCode()))
                .orElseGet(() -> new ReferralValidateResponse(false, null));
    }

    /**
     * Guarda a forma canônica do código no pending. Código inválido é ignorado em silêncio:
     * o cadastro não deve falhar por causa de um link digitado errado.
     */
    public String normalizeForPending(String code) {
        String normalizado = normalize(code);
        if (normalizado.isEmpty()) {
            return null;
        }
        return referralRepository.findByCodeIgnoreCase(normalizado)
                .map(AccountReferral::getCode)
                .orElse(null);
    }

    /** Cria o código de uma conta antiga ou nova, no maximo uma vez por conta. */
    @Transactional(transactionManager = "authTransactionManager", rollbackFor = Exception.class)
    public String ensureCode(Long accountId) {
        if (accountId == null) {
            throw new RegraNegocioException("Conta não encontrada.");
        }
        return referralRepository.findById(accountId)
                .map(AccountReferral::getCode)
                .orElseGet(() -> criarCodigo(accountId));
    }

    private String criarCodigo(Long accountId) {
        for (int tentativa = 0; tentativa < 5; tentativa++) {
            String codigo = gerarCodigo();
            if (referralRepository.findByCodeIgnoreCase(codigo).isPresent()) {
                continue;
            }
            AccountReferral indicacao = new AccountReferral();
            indicacao.setAccountId(accountId);
            indicacao.setCode(codigo);
            indicacao.setCreatedAt(LocalDateTime.now());
            referralRepository.saveAndFlush(indicacao);
            return codigo;
        }
        throw new RegraNegocioException("Não foi possível gerar seu código de indicação. Tente de novo.");
    }

    /**
     * Chamado quando o e-mail é confirmado. Só credita se o código existir, não for a própria conta
     * e este indicado ainda não tiver sido usado (a chave única no banco é o ultimo seguro).
     */
    @Transactional(transactionManager = "authTransactionManager", rollbackFor = Exception.class)
    public void creditOnConfirm(Long referredAccountId, String code) {
        String normalizado = normalize(code);
        if (referredAccountId == null || normalizado.isEmpty()) {
            return;
        }

        AccountReferral indicacao = referralRepository.findByCodeIgnoreCase(normalizado).orElse(null);
        if (indicacao == null || indicacao.getAccountId().equals(referredAccountId)) {
            return;
        }
        if (useRepository.existsByReferredAccountId(referredAccountId)) {
            return;
        }

        AccountReferralUse uso = new AccountReferralUse();
        uso.setReferrerAccountId(indicacao.getAccountId());
        uso.setReferredAccountId(referredAccountId);
        uso.setCode(indicacao.getCode());
        uso.setRewardVipDays(rewardVipDays);
        uso.setCreatedAt(LocalDateTime.now());
        useRepository.saveAndFlush(uso);

        accountVipService.creditVipDays(indicacao.getAccountId(), rewardVipDays);
    }

    private String gerarCodigo() {
        StringBuilder sb = new StringBuilder(TAMANHO_CODIGO);
        for (int i = 0; i < TAMANHO_CODIGO; i++) {
            sb.append(ALFABETO.charAt(secureRandom.nextInt(ALFABETO.length())));
        }
        return sb.toString();
    }

    private String normalize(String code) {
        if (code == null) {
            return "";
        }
        String value = code.trim().toUpperCase(Locale.ROOT);
        return value.length() <= 12 ? value : "";
    }
}
