package lichforge.services.auth;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import lombok.extern.slf4j.Slf4j;
import lichforge.domain.auth.Account;
import lichforge.domain.auth.AccountPending;
import lichforge.domain.auth.AccountVip;
import lichforge.domain.auth.RealmCharacters;
import lichforge.domain.auth.RealmCharactersId;
import lichforge.dto.ForgotPasswordRequest;
import lichforge.dto.RegisterRequest;
import lichforge.repositories.auth.AccountRepository;
import lichforge.repositories.auth.AccountPendingRepository;
import lichforge.repositories.auth.AccountVipRepository;
import lichforge.repositories.auth.RealmCharactersRepository;
import lichforge.exceptions.RegraNegocioException;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final AccountPendingRepository pendingRepository;
    private final AccountVipRepository accountVipRepository;
    private final RealmCharactersRepository realmCharactersRepository;
    private final TurnstileService turnstileService;
    private final EmailService emailService;
    private final ReferralService referralService;
    private final AzerothSoapService azerothSoapService;

    /** Dias de VIP que toda conta nova ganha ao confirmar o e-mail (0 desliga). */
    @Value("${account.welcome.vip-days:5}")
    private int welcomeVipDays;

    private static final String ALPHANUM = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int PASSWORD_LENGTH = 10;
    private static final int TOKEN_HOURS = 24;
    private final SecureRandom secureRandom = new SecureRandom();

    public AccountService(AccountRepository accountRepository,
                          AccountPendingRepository pendingRepository,
                          AccountVipRepository accountVipRepository,
                          RealmCharactersRepository realmCharactersRepository,
                          TurnstileService turnstileService, EmailService emailService,
                          ReferralService referralService,
                          AzerothSoapService azerothSoapService) {
        this.accountRepository = accountRepository;
        this.pendingRepository = pendingRepository;
        this.accountVipRepository = accountVipRepository;
        this.realmCharactersRepository = realmCharactersRepository;
        this.turnstileService = turnstileService;
        this.emailService = emailService;
        this.referralService = referralService;
        this.azerothSoapService = azerothSoapService;
    }

    private String generateToken() {
        byte[] bytes = new byte[24];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private boolean isDisposableEmail(String email) {
        String value = email.toLowerCase(Locale.ROOT);
        return value.contains("example.test") ||
                value.contains("mailinator.com") ||
                value.contains("tempmail.com") ||
                value.contains("10minutemail.com") ||
                value.contains("guerrillamail.com") ||
                value.contains("sharklasers.com") ||
                value.contains("throwawaymail.com") ||
                value.contains("fakeinbox.com") ||
                value.contains("yopmail.com") ||
                value.contains("maildrop.cc") ||
                value.contains("dispostable.com") ||
                value.contains("temp-mail.org") ||
                value.contains("getnada.com");
    }

    /**
     * Cadastro fica pendente: a conta em auth.account so e criada quando o token for confirmado.
     * O SRP6 ja e gerado aqui e guardado no pending, sem manter a senha em texto.
     */
    @Transactional(transactionManager = "authTransactionManager", rollbackFor = Exception.class)
    public String register(RegisterRequest request, String clientIp) {
        String username = request.getUsername() == null ? null : request.getUsername().trim();
        String email = request.getEmail() == null ? null : request.getEmail().trim();
        String password = request.getPassword();

        if (username == null || username.isBlank()) {
            throw new RegraNegocioException("Informe um nome de usuário válido.");
        }
        if (email == null || email.isBlank()) {
            throw new RegraNegocioException("Informe um e-mail válido.");
        }
        if (password == null || password.isBlank()) {
            throw new RegraNegocioException("Informe uma senha válida.");
        }
        if (isDisposableEmail(email)) {
            throw new RegraNegocioException("Erro ao cadastrar.");
        }
        if (!turnstileService.validate(request.getCaptchaToken())) {
            throw new RegraNegocioException("Captcha inválido.");
        }

        // Evita reservar duas vezes o mesmo nome/e-mail, inclusive entre pendências.
        if (accountRepository.existsByUsernameIgnoreCase(username)
                || pendingRepository.existsByUsernameIgnoreCase(username)) {
            throw new RegraNegocioException("Usuário já existe!");
        }
        if (accountRepository.existsByEmailIgnoreCase(email)
                || pendingRepository.existsByEmailIgnoreCase(email)) {
            throw new RegraNegocioException("E-mail já cadastrado!");
        }

        String upperUsername = username.toUpperCase(Locale.ROOT);
        Srp6PasswordUtil.Srp6Data srp6 = Srp6PasswordUtil.generate(upperUsername, password);
        LocalDateTime now = LocalDateTime.now();

        AccountPending pending = new AccountPending();
        pending.setUsername(upperUsername);
        pending.setEmail(email);
        // Código inválido vira null: o cadastro não falha por causa de um link errado.
        pending.setReferralCode(referralService.normalizeForPending(request.getReferralCode()));
        pending.setSalt(srp6.salt());
        pending.setVerifier(srp6.verifier());
        pending.setEmailToken(generateToken());
        pending.setClientIp(clientIp != null ? clientIp : "127.0.0.1");
        pending.setCreatedAt(now);
        pending.setExpiresAt(now.plusHours(TOKEN_HOURS));
        pendingRepository.save(pending);

        emailService.sendConfirmation(email, upperUsername, pending.getEmailToken());
        return "Cadastro recebido! Confirme seu e-mail para criar a conta e liberar o login no jogo.";
    }

    /** Cria a conta de verdade so apos a confirmacao do e-mail. */
    @Transactional(transactionManager = "authTransactionManager", rollbackFor = Exception.class)
    public String confirmAccount(String token) {
        Optional<AccountPending> opt = pendingRepository.findByEmailToken(token);
        if (opt.isEmpty()) {
            throw new RegraNegocioException("Token inválido ou expirado!");
        }

        // O link não vence: expires_at continua sendo gravado, mas não bloqueia a confirmação.
        AccountPending pending = opt.get();

        // Se alguem criou a mesma conta enquanto o token estava pendente, nao duplica.
        if (accountRepository.existsByUsernameIgnoreCase(pending.getUsername())) {
            throw new RegraNegocioException("Usuário já existe!");
        }
        if (accountRepository.existsByEmailIgnoreCase(pending.getEmail())) {
            throw new RegraNegocioException("E-mail já cadastrado!");
        }

        Account account = new Account();
        account.setUsername(pending.getUsername());
        account.setSalt(pending.getSalt());
        account.setVerifier(pending.getVerifier());
        account.setEmail(pending.getEmail());
        account.setRegMail(pending.getEmail());
        account.setJoindate(LocalDateTime.now());
        account.setLastLogin(LocalDateTime.now());
        account.setLastIp(pending.getClientIp());
        account.setEmailConfirmed(true);
        account.setEmailToken(pending.getEmailToken());
        account = accountRepository.save(account);

        // O comando account create do core tambem cria essa linha por realm.
        RealmCharacters realmCharacters = new RealmCharacters();
        realmCharacters.setId(new RealmCharactersId(1L, account.getId()));
        realmCharacters.setNumChars(0);
        realmCharactersRepository.save(realmCharacters);

        // Presente de boas-vindas: a conta já nasce com alguns dias de VIP.
        int bonusDays = Math.max(0, welcomeVipDays);
        AccountVip accountVip = new AccountVip();
        accountVip.setId(account.getId());
        accountVip.setSubscriptionDate(Instant.now().getEpochSecond() + bonusDays * 86_400L);
        accountVipRepository.save(accountVip);

        // Indicador ganha VIP somente aqui: conta nova confirmada, uma vez por indicado.
        referralService.creditOnConfirm(account.getId(), pending.getReferralCode());

        pendingRepository.delete(pending);
        sendWelcomeAfterCommit(account.getEmail(), account.getUsername(), bonusDays);
        // um reload só cobre o bônus da conta nova e os dias do indicador, se houver
        reloadVipAfterCommit();
        return bonusDays > 0
                ? "Conta confirmada com sucesso! Você ganhou " + bonusDays + " dias de VIP e já pode logar no jogo."
                : "Conta confirmada com sucesso! Você já pode logar no jogo.";
    }

    /**
     * Boas-vindas só depois que a conta foi gravada de vez; se o e-mail falhar,
     * a confirmação continua valendo e o erro fica só no log.
     */
    private void sendWelcomeAfterCommit(String email, String username, int vipDays) {
        afterCommit(() -> {
            try {
                emailService.sendWelcome(email, username, vipDays);
            } catch (Exception e) {
                log.warn("Conta {} confirmada, mas o e-mail de boas-vindas falhou: {}", username, e.getMessage());
            }
        });
    }

    /** "vip reload" no servidor do jogo depois que os dias foram gravados de vez. */
    private void reloadVipAfterCommit() {
        afterCommit(() -> {
            try {
                azerothSoapService.reloadVip();
            } catch (Exception e) {
                log.warn("Conta confirmada, mas falhou o vip reload do servidor: {}", e.getMessage());
            }
        });
    }

    private static void afterCommit(Runnable task) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    /**
     * Login do site e da loja usa a mesma conta/senha do jogo. Aceita e-mail ou username.
     * A senha é validada contra o verifier SRP6 de auth.account, sem tabela auxiliar.
     */
    @Transactional(transactionManager = "authTransactionManager", rollbackFor = Exception.class)
    public Account authenticate(String login, String password) {
        if (login == null || login.isBlank() || password == null || password.isBlank()) {
            throw new BadCredentialsException("Usuário ou senha incorretos.");
        }

        String value = login.trim();
        Account account = accountRepository.findByEmailIgnoreCase(value)
                .or(() -> accountRepository.findByUsernameIgnoreCase(value.toUpperCase(Locale.ROOT)))
                .orElseThrow(() -> new BadCredentialsException("Usuário ou senha incorretos."));

        // Contas antigas podem ter o campo nulo; as novas sempre saem do /confirm com true.
        if (Boolean.FALSE.equals(account.getEmailConfirmed())) {
            throw new RegraNegocioException("Conta não confirmada");
        }
        if (!Srp6PasswordUtil.matches(account.getUsername(), password, account.getSalt(), account.getVerifier())) {
            throw new BadCredentialsException("Usuário ou senha incorretos.");
        }

        account.setLastLogin(LocalDateTime.now());
        accountRepository.save(account);
        return account;
    }

    /** Troca a senha do jogo (e do site) atualizando salt/verifier SRP6. */
    @Transactional(transactionManager = "authTransactionManager", rollbackFor = Exception.class)
    public void changePassword(Long accountId, String currentPassword, String newPassword) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RegraNegocioException("Conta não encontrada."));

        if (!Srp6PasswordUtil.matches(account.getUsername(), currentPassword, account.getSalt(), account.getVerifier())) {
            throw new RegraNegocioException("Senha atual incorreta.");
        }
        if (newPassword == null || newPassword.length() < 6 || newPassword.length() > 16) {
            throw new RegraNegocioException("A nova senha deve ter entre 6 e 16 caracteres.");
        }

        Srp6PasswordUtil.Srp6Data srp6 = Srp6PasswordUtil.generate(account.getUsername(), newPassword);
        account.setSalt(srp6.salt());
        account.setVerifier(srp6.verifier());
        accountRepository.save(account);
    }

    private String generateAlphanumericPassword(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHANUM.charAt(secureRandom.nextInt(ALPHANUM.length())));
        }
        return sb.toString();
    }

    @Transactional(transactionManager = "authTransactionManager", rollbackFor = Exception.class)
    public String forgotPassword(ForgotPasswordRequest request) {
        String email = request.getEmail() == null ? null : request.getEmail().trim().toLowerCase(Locale.ROOT);

        if (!turnstileService.validate(request.getCaptchaToken())) {
            throw new RegraNegocioException("Captcha inválido.");
        }
        if (email == null || email.isBlank()) {
            throw new RegraNegocioException("Informe um e-mail válido.");
        }

        Optional<Account> opt = accountRepository.findByEmailIgnoreCase(email);
        if (opt.isEmpty()) {
            return "Se o e-mail informado estiver cadastrado, enviamos uma nova senha para ele.";
        }

        Account account = opt.get();
        if (!Boolean.TRUE.equals(account.getEmailConfirmed())) {
            throw new RegraNegocioException("Conta ainda não foi confirmada. Confirme seu e-mail primeiro ou contate o suporte.");
        }

        String newPassword = generateAlphanumericPassword(PASSWORD_LENGTH);
        Srp6PasswordUtil.Srp6Data srp6 = Srp6PasswordUtil.generate(account.getUsername(), newPassword);
        account.setSalt(srp6.salt());
        account.setVerifier(srp6.verifier());
        accountRepository.save(account);

        emailService.sendPasswordReset(account.getEmail(), account.getUsername(), newPassword);

        return "Se o e-mail informado estiver cadastrado, enviamos uma nova senha para ele.";
    }
}
