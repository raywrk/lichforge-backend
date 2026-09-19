package wrathbrasil.services.authPanda;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import wrathbrasil.domain.authPanda.AccountPanda;
import wrathbrasil.domain.dto.ApiResponse;
import wrathbrasil.dto.AuthPandaResponse;
import wrathbrasil.dto.RegisterRequest;
import wrathbrasil.dto.RegisterRequestDTO;
import wrathbrasil.repositories.authPanda.AccountPandaRepository;
import wrathbrasil.repositories.exeptions.RegraNegocioException;
import wrathbrasil.services.auth.TurnstileService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AuthPandaService {

    private final AccountPandaRepository accountRepository;
    private final TurnstileService turnstileService;
    private final PandaSoapService pandaSoapService;

    public AuthPandaService(AccountPandaRepository accountRepository, TurnstileService turnstileService, PandaSoapService pandaSoapService)
    {
        this.accountRepository = accountRepository;
        this.turnstileService = turnstileService;
        this.pandaSoapService = pandaSoapService;
    }

    public static String shaPassword(String username, String password) {
        try {
            String input = username.toUpperCase() + ":" + password.toUpperCase();
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : digest) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString().toUpperCase();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-1 not available", e);
        }
    }

    public String registerSoap(RegisterRequest request) throws Exception {
        String username = request.getUsername() == null ? null : request.getUsername().trim();
        String email = request.getEmail() == null ? null : request.getEmail().trim();
        String password = request.getPassword() == null ? null : request.getPassword();

        if (username == null || username.isBlank()) {
            throw new RegraNegocioException("Informe um nome de usuário válido.");
        }
        if (email == null || email.isBlank()) {
            throw new RegraNegocioException("Informe um e-mail válido.");
        }
        if (password == null || password.isBlank()) {
            throw new RegraNegocioException("Informe uma senha válida.");
        }

       if (!turnstileService.validate(request.getCaptchaToken())) {
           throw new IllegalArgumentException("Captcha inválido.");
       }

        String cleanUser = username.toUpperCase();

        // Chama diretamente o SOAP do servidor Panda (igual o script Python).
        // O próprio servidor Panda já valida se usuário/e-mail já existe e retorna erro.
        String soapResult = pandaSoapService.createAccount(cleanUser, password, email);

        if (soapResult != null && soapResult.toLowerCase().contains("already")) {
            throw new RegraNegocioException("Usuário ou e-mail já existe no servidor Panda.");
        }
        if (soapResult != null && soapResult.toLowerCase().contains("error")) {
            throw new RuntimeException("Erro no servidor Panda: " + soapResult);
        }

        return "Conta criada com sucesso no servidor Panda!";
    }

    @Transactional(transactionManager = "authPandaTransactionManager", rollbackFor = Exception.class)
    public AccountPanda register(RegisterRequest request, String clientIp) {

        if (accountRepository.existsByUsernameIgnoreCase(request.getUsername())) {
            throw new RegraNegocioException("Usuário já existe!");
        }

        if (accountRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new RegraNegocioException("E-mail já existe!");
        }

        if (!turnstileService.validate(request.getCaptchaToken())) {
            throw new IllegalArgumentException("Captcha inválido.");
        }

        AccountPanda account = new AccountPanda();
        account.setUsername(request.getUsername().toUpperCase());
        account.setShaPassHash(shaPassword(request.getUsername(), request.getPassword()));
        account.setEmail(request.getEmail());
        account.setRegMail(request.getEmail());
        account.setJoinDate(LocalDateTime.now());
        account.setLastLogin(LocalDateTime.now());
        account.setLastIp(clientIp != null ? clientIp : "127.0.0.1");
        account.setExpansion(5);
        account.setFailedLogins(0);
        account.setLocked(0);
        account.setOnline(0);
        account.setGmLevel(0);
        account.setLocale(0);
        account.setMuteTime(0L);
        account.setMuteReason("");
        account.setMutedBy("");
        account.setOs("");
        account.setRecruiter(0);

        // Colunas SRP6 / session: NOT NULL no seu repack — NÃO pode ser null!
        account.setSessionKey("");
        account.setV("");
        account.setS("");
        account.setTokenKey("");

        // Colunas custom (NOT NULL no seu banco)
        account.setMemberId(0);
        account.setRank(0);
        account.setStaffId(0);
        account.setVp(0);
        account.setDp(0);
        account.setIsActive("1");
        account.setActivation("");
        account.setInvitedBy("");
        account.setInvFriendAcc("");
        account.setRewarded(0);
        account.setFlags(0);
        account.setActiveRealmId(0);
        account.setOnlineMuteTimer(0L);
        account.setActiveMuteId(0);
        account.setVerified(0);
        account.setCash(0);
        account.setIsFree(0);
        account.setIsTemp(0);
        account.setUnbanCount(0);
        account.setAntierror(0);
        account.setAttached(0);
        account.setPasschange(0);
        account.setVoteTime(0L);
        account.setHwid("");
        return accountRepository.save(account);
    }
}
