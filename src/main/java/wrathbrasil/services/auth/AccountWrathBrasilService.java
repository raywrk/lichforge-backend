package wrathbrasil.services.auth;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import wrathbrasil.domain.auth.Account;
import wrathbrasil.domain.auth.AccountVip;
import wrathbrasil.domain.auth.AccountWrathBrasil;
import wrathbrasil.domain.enums.EAccountStatus;
import wrathbrasil.dto.ForgotPasswordRequest;
import wrathbrasil.dto.RegisterRequest;
import wrathbrasil.repositories.auth.AccountRepository;
import wrathbrasil.repositories.auth.AccountVipRepository;
import wrathbrasil.repositories.auth.AccountWrathBrasilRepository;
import wrathbrasil.repositories.exeptions.RegraNegocioException;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;

@Service
public class AccountWrathBrasilService {

    private final AccountWrathBrasilRepository repository;
    private final AzerothSoapService soapService;
    private final PasswordEncoder passwordEncoder;
    private final AccountRepository accountRepository;
    private final AccountVipRepository accountVipRepository;
    private final TurnstileService turnstileService;
    private final EmailService emailService;

    private static final String ALPHANUM = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int PASSWORD_LENGTH = 10;
    private final SecureRandom secureRandom = new SecureRandom();

    public AccountWrathBrasilService(AccountWrathBrasilRepository repository, AzerothSoapService soapService, PasswordEncoder passwordEncoder, AccountRepository accountRepository, AccountVipRepository accountVipRepository, TurnstileService turnstileService, EmailService emailService) {
        this.repository = repository;
        this.soapService = soapService;
        this.passwordEncoder = passwordEncoder;
        this.accountRepository = accountRepository;
        this.accountVipRepository = accountVipRepository;
        this.turnstileService = turnstileService;
        this.emailService = emailService;
    }


    public Integer getBalance(Long accountId) {
        var accountOptional = repository.findById(accountId);
        if (accountOptional.isEmpty()) {
            return 0;
        }
        AccountWrathBrasil account = accountOptional.get();

        int points = account.getWbPoints().intValue();

        return points;
    }

    private String generateToken() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    @Transactional
    public AccountWrathBrasil createPendingAccount(RegisterRequest request) {

        if (request.getEmail().contains("example.test") ||
                request.getEmail().contains("mailinator.com") ||
                request.getEmail().contains("tempmail.com") ||
                request.getEmail().contains("10minutemail.com") ||
                request.getEmail().contains("guerrillamail.com") ||
                request.getEmail().contains("sharklasers.com") ||
                request.getEmail().contains("throwawaymail.com") ||
                request.getEmail().contains("fakeinbox.com") ||
                request.getEmail().contains("yopmail.com") ||
                request.getEmail().contains("maildrop.cc") ||
                request.getEmail().contains("dispostable.com") ||
                request.getEmail().contains("temp-mail.org") ||
                request.getEmail().contains("getnada.com")
        ) {
            throw new IllegalArgumentException("Erro ao cadastrar.");
        }
        if (!turnstileService.validate(request.getCaptchaToken())) {
            throw new IllegalArgumentException("Captcha inválido.");
        }

        if (repository.findByUsername(request.getUsername()).isPresent()) {
            throw new RegraNegocioException("Usuário já existe!");
        }

        if (repository.findByEmail(request.getEmail()).isPresent()) {
            throw new RegraNegocioException("E-mail já cadastrado!");
        }

        AccountWrathBrasil pending = new AccountWrathBrasil();
        pending.setUsername(request.getUsername());
        pending.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        pending.setPasswordPlain(request.getPassword());
        pending.setEmail(request.getEmail());
        pending.setFullName(request.getFullName());
        pending.setBirthDate(request.getBirthDate());
        pending.setToken(generateToken());
        pending.setConfirmed(false);
        pending.setEmailSent(false);
        pending.setStatus(EAccountStatus.ATIVO);
        pending.setWbPoints(100L);
        pending.setOnlinePoints(0L);
        pending.setWeekPoints(0L);
        return repository.save(pending);
    }

    public String confirmAccount(String token) throws Exception {
        Optional<AccountWrathBrasil> opt = repository.findByToken(token);
        if (opt.isEmpty()) {
            throw new RegraNegocioException("Token inválido ou expirado!");
        }

        AccountWrathBrasil pending = opt.get();

        if (pending.getConfirmed()) {
            throw new RegraNegocioException("Conta já confirmada!");
        }

        String result = soapService.createAccount(pending.getUsername(), pending.getPasswordPlain());

        if (result.contains("Erro")) {
            throw new RegraNegocioException("Erro ao criar conta no game!");
        }

        Optional<Account> acc = accountRepository.findByUsername(
                pending.getUsername().toUpperCase()
        );

        if (acc.isEmpty()) {
            throw new RuntimeException("Conta criada mas ID não encontrado.");
        }

        pending.setAccountId(acc.get().getId());
        pending.setConfirmed(true);
        repository.save(pending);

        AccountVip accountVip = new AccountVip();
        accountVip.setId(acc.get().getId());
        accountVip.setSubscriptionDate(
                Instant.now()
                        .plus(30, ChronoUnit.DAYS)
                        .getEpochSecond()
        );

        accountVipRepository.save(accountVip);
        return "Conta confirmada com sucesso! Você já pode logar no jogo.";
    }

    private String generateAlphanumericPassword(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHANUM.charAt(secureRandom.nextInt(ALPHANUM.length())));
        }
        return sb.toString();
    }

    @Transactional(rollbackFor = Exception.class)
    public String forgotPassword(ForgotPasswordRequest request) throws Exception {
        String email = request.getEmail() == null ? null : request.getEmail().trim().toLowerCase(Locale.ROOT);

        if (!turnstileService.validate(request.getCaptchaToken())) {
            throw new RegraNegocioException("Captcha inválido.");
        }

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Informe um e-mail válido.");
        }

        Optional<AccountWrathBrasil> opt = repository.findByEmail(email);
        if (opt.isEmpty()) {
            throw new RegraNegocioException("Se o e-mail informado estiver cadastrado, enviamos uma nova senha para ele.");
        }

        AccountWrathBrasil account = opt.get();

        if (!Boolean.TRUE.equals(account.getConfirmed())) {
            throw new IllegalArgumentException("Conta ainda não foi confirmada. Confirme seu e-mail primeiro ou contate o suporte.");
        }

        String newPassword = generateAlphanumericPassword(PASSWORD_LENGTH);

        String soapCommand = String.format("account set password %s %s %s",
                account.getUsername(), newPassword, newPassword);
        String soapResult = soapService.executeCommand(soapCommand);
        if (soapResult != null && soapResult.toLowerCase(Locale.ROOT).contains("error")) {
            throw new RuntimeException("Erro ao alterar senha no servidor de jogo.");
        }

        // Atualiza o accounts_wrath_brasil (nosso painel) para ficar sincronizado
        account.setPasswordPlain(newPassword);
        account.setPasswordHash(passwordEncoder.encode(newPassword));
        repository.save(account);

        // Envia a senha por e-mail
        emailService.sendPasswordReset(account.getEmail(), account.getUsername(), newPassword);

        return "Se o e-mail informado estiver cadastrado, enviamos uma nova senha para ele.";
    }
}
