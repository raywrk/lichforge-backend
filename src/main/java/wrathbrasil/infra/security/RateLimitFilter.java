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

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String token = request.getHeader("Authorization");

        long now = System.currentTimeMillis();

        if (token != null) {
            Long lastTime = lastRequestTime.get(token);

            if (lastTime != null && (now - lastTime) < 1000) {
                response.setStatus(429);
                response.getWriter().write("Muitas requisições.");
                return;
            }

            lastRequestTime.put(token, now);
        }

        filterChain.doFilter(request, response);
    }
}