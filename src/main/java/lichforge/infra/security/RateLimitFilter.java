package lichforge.infra.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getMethod().equalsIgnoreCase("OPTIONS");
    }

    // ===== Configurações =====
    // Janela de observação (últimos X ms) para contar requisições do IP + rota
    private static final long STRIKE_WINDOW_MS = 60_000L;  // 1 minuto

    // Quantidade máxima de requests dentro da janela, antes de bloquear
    private static final int  STRIKE_MAX_REQUESTS = 3;

    // Tempo de bloqueio (ban temporário) após ultrapassar o limite de strikes
    private static final long BAN_DURATION_MS    = 10 * 60_000L; // 10 minutos

    // ===== Grupos de rotas =====
    private static final Set<String> TEN_SECONDS = Set.of(
            "/api/players/register",
            "/auth/forgot-password"
    );

    private static final Set<String> TWO_SECONDS = Set.of(
            "/api/v1/characters/hero-stats",
            "/api/v1/characters/online/count"
    );

    private static final Set<String> SHOP_ROUTES = Set.of(
            "/api/v1/shop/checkout",
            "/api/v1/shop/direct-checkout",
            "/api/v1/shop/product-checkout",
            "/api/v1/payments/create"
    );

    // ===== Estado em memória =====
    // key = "ip:path"  →  últimas N requisições (strikes) dentro da janela
    private final Map<String, Deque<Long>> requestWindows = new ConcurrentHashMap<>();

    // key = "ip:path"  →  timestamp (ms) em que o banimento acaba
    private final Map<String, Long> banExpirations  = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        int minIntervalSeconds = getLimit(path);

        // rota sem proteção
        if (minIntervalSeconds == 0) {
            filterChain.doFilter(request, response);
            return;
        }

        String ip = getClientIp(request);
        String key = ip + ":" + path;
        long now = System.currentTimeMillis();

        // 1) Verifica se IP + rota está BANIDO
        Long banEnds = banExpirations.get(key);
        if (banEnds != null && now < banEnds) {
            long minutesLeft = (banEnds - now + 59_999L) / 60_000L;
            write429(response, String.format(
                    "Você foi bloqueado temporariamente por excesso de requisições.",
                    minutesLeft
            ));
            return;
        }
        if (banEnds != null && now >= banEnds) {
            banExpirations.remove(key);
        }

        // 2) Intervalo mínimo ENTRE requisições (mantém o comportamento anterior)
        Deque<Long> window = requestWindows.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (window) {
            // Remove timestamps FORA da janela de 1 minuto
            while (!window.isEmpty() && (now - window.peekFirst()) > STRIKE_WINDOW_MS) {
                window.pollFirst();
            }

            Long lastTime = window.peekLast();
            if (lastTime != null && (now - lastTime) < (minIntervalSeconds * 1000L)) {
                write429(response, "Muitas requisições. Aguarde alguns segundos.");
                return;
            }

            // 3) Verifica limite de requisições DENTRO da janela (3x por minuto)
            if (window.size() >= STRIKE_MAX_REQUESTS) {
                // BLOQUEIA POR 10 MINUTOS
                banExpirations.put(key, now + BAN_DURATION_MS);
                window.clear();
                write429(response, String.format(
                        "Você fez mais de %d requisições em pouco tempo.",
                        STRIKE_MAX_REQUESTS
                ));
                return;
            }

            // 4) Tudo certo → registra o horário da requisição e deixa passar
            window.addLast(now);
        }

        filterChain.doFilter(request, response);
    }

    private int getLimit(String path) {
        // cadastro
        if (TEN_SECONDS.contains(path)) {
            return 10;
        }
        // stats / consulta pública
        if (TWO_SECONDS.contains(path)) {
            return 2;
        }
        // shop
        if (SHOP_ROUTES.contains(path)) {
            return 3;
        }
        // login
        // /auth/login-desktop (launcher) não tem captcha: o limite é a única proteção contra tentativa de senha.
        if (path.equals("/api/auth/login") || path.equals("/auth/login-desktop")) {
            return 5;
        }
        return 0;
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("CF-Connecting-IP");
        if (ip == null) {
            ip = request.getHeader("X-Forwarded-For");
        }
        if (ip == null) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }

    private void write429(HttpServletResponse response, String message) throws IOException {
        response.setStatus(429);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String json = "{\"message\":\"" + message.replace("\"", "'") + "\"}";
        response.getWriter().write(json);
    }
}
