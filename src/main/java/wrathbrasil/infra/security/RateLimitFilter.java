//package wrathbrasil.infra.security;
//
//import jakarta.servlet.FilterChain;
//import jakarta.servlet.ServletException;
//import jakarta.servlet.http.HttpServletRequest;
//import jakarta.servlet.http.HttpServletResponse;
//import org.springframework.stereotype.Component;
//import org.springframework.web.filter.OncePerRequestFilter;
//
//import java.io.IOException;
//import java.util.Map;
//import java.util.concurrent.ConcurrentHashMap;
//
//@Component
//public class RateLimitFilter extends OncePerRequestFilter {
//
//    private final Map<String, Long> lastRequestTime = new ConcurrentHashMap<>();
//
//    @Override
//    protected void doFilterInternal(
//            HttpServletRequest request,
//            HttpServletResponse response,
//            FilterChain filterChain)
//            throws ServletException, IOException {
//
//        if (!request.getRequestURI().equals("/api/players/register")) {
//            filterChain.doFilter(request, response);
//            return;
//        }
//
//        String ip = request.getHeader("CF-Connecting-IP");
//
//        if (ip == null) {
//            ip = request.getHeader("X-Forwarded-For");
//        }
//
//        if (ip == null) {
//            ip = request.getRemoteAddr();
//        }
//
//        long now = System.currentTimeMillis();
//
//        Long lastTime = lastRequestTime.get(ip);
//
//        if (lastTime != null && (now - lastTime) < 10000) {
//
//            response.setStatus(429);
//
//            response.setContentType("application/json");
//
//            response.getWriter().write("""
//            {
//              "message":"Aguarde alguns segundos antes de criar outra conta."
//            }
//        """);
//
//            return;
//        }
//
//        lastRequestTime.put(ip, now);
//
//        filterChain.doFilter(request, response);
//    }
//}


package wrathbrasil.infra.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getMethod().equalsIgnoreCase("OPTIONS");
    }

    private final Map<String, Long> lastRequestTime = new ConcurrentHashMap<>();


    private static final Set<String> TEN_SECONDS = Set.of(
            "/api/players/register"
    );

    private static final Set<String> TWO_SECONDS = Set.of(
            "/site/wotlk/hero-stats",
            "/site/mop/hero-stats"
    );

    private static final Set<String> SHOP_ROUTES = Set.of(
            "/api/v1/shop/checkout",
            "/api/v1/shop/direct-checkout",
            "/api/v1/shop/product-checkout",
            "/api/v1/payments/create"
    );


    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        int limitSeconds = getLimit(path);

        // rota sem proteção
        if (limitSeconds == 0) {
            filterChain.doFilter(request, response);
            return;
        }

        String ip = getClientIp(request);

        // separa por rota
        String key = ip + ":" + path;
        long now = System.currentTimeMillis();
        Long lastTime = lastRequestTime.get(key);

        if (lastTime != null &&
                (now - lastTime) < (limitSeconds * 1000L)) {

            response.setStatus(429);
            response.setContentType("application/json");

            response.getWriter().write("""
            {
              "message":"Muitas requisições. Aguarde alguns segundos."
            }
            """);
            return;
        }

        lastRequestTime.put(key, now);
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
        if (path.equals("/api/auth/login")) {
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
}