package wrathbrasil.infra.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final Map<String, Long> lastRequestTime = new ConcurrentHashMap<>();

//    @Override
//    protected void doFilterInternal(HttpServletRequest request,
//                                    HttpServletResponse response,
//                                    FilterChain filterChain)
//            throws ServletException, IOException {
//
//        String token = request.getHeader("Authorization");
//        String endpoint = request.getRequestURI(); // pega o caminho da requisição
//
//        long now = System.currentTimeMillis();
//
//        if (token != null) {
//
//            String key = token + ":" + request.getMethod() + ":" + endpoint;
//
//            Long lastTime = lastRequestTime.get(key);
//
//            if (lastTime != null && (now - lastTime) < 3000) {
//                response.setStatus(429);
//                response.getWriter().write("Muitas requisições para este endpoint.");
//                return;
//            }
//
//            lastRequestTime.put(key, now);
//        }
//
//        filterChain.doFilter(request, response);
//    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        if (!request.getRequestURI().equals("/api/players/register")) {
            filterChain.doFilter(request, response);
            return;
        }

        String ip = request.getHeader("CF-Connecting-IP");

        if (ip == null) {
            ip = request.getHeader("X-Forwarded-For");
        }

        if (ip == null) {
            ip = request.getRemoteAddr();
        }

        long now = System.currentTimeMillis();

        Long lastTime = lastRequestTime.get(ip);

        if (lastTime != null && (now - lastTime) < 10000) {

            response.setStatus(429);

            response.setContentType("application/json");

            response.getWriter().write("""
            {
              "message":"Aguarde alguns segundos antes de criar outra conta."
            }
        """);

            return;
        }

        lastRequestTime.put(ip, now);

        filterChain.doFilter(request, response);
    }
}
