package lichforge.services.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
public class TurnstileService {

    @Value("0x4AAAAAADd5i2J_VFAQIEnrxqNH0yRzOjw")
    private String secret;

    /** Desligado só no teste local; o padrão true mantém a validação em produção. */
    @Value("${cloudflare.turnstile.enabled:true}")
    private boolean enabled;

    private final RestTemplate restTemplate = new RestTemplate();

    public boolean validate(String token) {

        if (!enabled) return true;

        Map<String, String> body = new HashMap<>();
        body.put("secret", secret);
        body.put("response", token);

        ResponseEntity<Map> response =
                restTemplate.postForEntity(
                        "https://challenges.cloudflare.com/turnstile/v0/siteverify",
                        body,
                        Map.class
                );

        return Boolean.TRUE.equals(response.getBody().get("success"));
    }
}