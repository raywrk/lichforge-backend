package wrathbrasil.services.auth;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import wrathbrasil.domain.auth.Account;
import wrathbrasil.domain.auth.AccountVip;
import wrathbrasil.domain.auth.AccountWrathBrasil;
import wrathbrasil.domain.enums.EAccountStatus;
import wrathbrasil.dto.HeroStatsResponse;
import wrathbrasil.dto.RegisterRequest;
import wrathbrasil.repositories.auth.AccountRepository;
import wrathbrasil.repositories.auth.AccountVipRepository;
import wrathbrasil.repositories.auth.AccountWrathBrasilRepository;
import wrathbrasil.repositories.exeptions.UsernameAlreadyExistsException;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Optional;

@Service
public class AccountWrathBrasilService {

    private final AccountWrathBrasilRepository repository;
    private final AzerothSoapService soapService;
    private final PasswordEncoder passwordEncoder;
    private final AccountRepository accountRepository;
    private final AccountVipRepository accountVipRepository;
    private final TurnstileService turnstileService;

    public AccountWrathBrasilService(AccountWrathBrasilRepository repository, AzerothSoapService soapService, PasswordEncoder passwordEncoder, AccountRepository accountRepository, AccountVipRepository accountVipRepository, TurnstileService turnstileService) {
        this.repository = repository;
        this.soapService = soapService;
        this.passwordEncoder = passwordEncoder;
        this.accountRepository = accountRepository;
        this.accountVipRepository = accountVipRepository;
        this.turnstileService = turnstileService;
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
            throw new UsernameAlreadyExistsException("Usuário já existe!");
        }

        if (repository.findByEmail(request.getEmail()).isPresent()) {
            throw new UsernameAlreadyExistsException("E-mail já cadastrado!");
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

//    @Transactional
//    public AccountWrathBrasil createPendingAccount(RegisterRequest request) {
//
//        if (repository.findByUsername(request.getUsername()).isPresent()) {
//            throw new UsernameAlreadyExistsException("Usuário já existe!");
//        }
//
//        if (repository.findByEmail(request.getEmail()).isPresent()) {
//            throw new UsernameAlreadyExistsException("E-mail já cadastrado!");
//        }
//
//        AccountWrathBrasil pending = new AccountWrathBrasil();
//        pending.setUsername(request.getUsername());
//        pending.setPasswordHash(passwordEncoder.encode(request.getPassword()));
//        pending.setPasswordPlain(request.getPassword());
//        pending.setEmail(request.getEmail());
//        pending.setFullName(request.getFullName());
//        pending.setBirthDate(request.getBirthDate());
//        pending.setToken(generateToken());
//
//        pending.setConfirmed(false);
//        pending.setEmailSent(false);
//        pending.setStatus(EAccountStatus.ATIVO);
//
//        pending.setWbPoints(100L);
//        pending.setOnlinePoints(0L);
//        pending.setWeekPoints(0L);
//
//        // salva conta
//        AccountWrathBrasil savedAccount = repository.save(pending);
//
//        AccountVip vip = new AccountVip();
//
//        vip.setId(savedAccount.getId());
//
//        vip.setSubscriptionDate(
//                Instant.now()
//                        .plus(30, ChronoUnit.DAYS)
//                        .getEpochSecond()
//        );
//        accountVipRepository.save(vip);
//        return savedAccount;
//    }

    public String confirmAccount(String token) throws Exception {
        Optional<AccountWrathBrasil> opt = repository.findByToken(token);
        if (opt.isEmpty()) {
            throw new UsernameAlreadyExistsException("Token inválido ou expirado!");
        }

        AccountWrathBrasil pending = opt.get();

        if (pending.getConfirmed()) {
            throw new UsernameAlreadyExistsException("Conta já confirmada!");
        }

        // Chama SOAP do AzerothCore
        String result = soapService.createAccount(pending.getUsername(), pending.getPasswordPlain());

        if (result.contains("Erro")) {
            throw new UsernameAlreadyExistsException("Erro ao criar conta no game!");
        }

        // busca o account id no auth
        Optional<Account> acc = accountRepository.findByUsername(
                pending.getUsername().toUpperCase()
        );

//        Optional<Account> vip = accountRepository.findByUsername(
//                pending.getUsername().toUpperCase()
//        );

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
}
