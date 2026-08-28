package wrathbrasil.infra.security;

import lombok.extern.slf4j.Slf4j;
import wrathbrasil.domain.auth.AccountWrathBrasil;
import wrathbrasil.repositories.auth.AccountWrathBrasilRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

@Slf4j
@Component
public class SecurityFilter extends OncePerRequestFilter {
    @Autowired
    TokenService tokenService;
    @Autowired
    AccountWrathBrasilRepository userRepository;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getMethod().equalsIgnoreCase("OPTIONS");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String uri = request.getRequestURI();
        String authHeader = request.getHeader("Authorization");

        log.info("[SECURITY-FILTER] {} {} | Authorization header presente? {}",
                request.getMethod(), uri, authHeader != null && !authHeader.isBlank());

        var token = this.recoverToken(request);
        var login = tokenService.validateToken(token);

        log.info("[SECURITY-FILTER] {} {} | Token validado. login={}",
                request.getMethod(), uri, login);

        if(login != null){
            AccountWrathBrasil user = userRepository.findByEmail(login).orElseThrow(() -> new RuntimeException("User Not Found"));

            String sessionIdFromToken = tokenService.getSessionIdFromToken(token);
            String sessionIdFromDb = user.getCurrentSessionId();

            log.info("[SECURITY-FILTER] {} {} | Usuário encontrado: email={} id={}. SessionId token={} | SessionId DB={} | IGUAIS? {}",
                    request.getMethod(), uri,
                    user.getEmail(), user.getId(),
                    abrevia(sessionIdFromToken), abrevia(sessionIdFromDb),
                    sessionIdFromToken != null && sessionIdFromToken.equals(sessionIdFromDb));

            if (sessionIdFromToken != null && sessionIdFromToken.equals(sessionIdFromDb)) {
                var authorities = Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"));
                var authentication = new UsernamePasswordAuthenticationToken(user, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
                log.info("[SECURITY-FILTER] {} {} | ✅ Autenticação aplicada com sucesso (ROLE_USER)", request.getMethod(), uri);
            } else {
                SecurityContextHolder.clearContext();
                log.warn("[SECURITY-FILTER] {} {} | ❌ SessionId DIVERGENTE. Autenticação LIMPA (vai dar 401/403)", request.getMethod(), uri);
            }
        } else {
            log.warn("[SECURITY-FILTER] {} {} | ⚠️ Nenhum token válido. Sem autenticação no SecurityContext (vai dar 401/403 se rota for autenticada)", request.getMethod(), uri);
        }

        filterChain.doFilter(request, response);

        log.info("[SECURITY-FILTER] {} {} | Status de resposta: {}", request.getMethod(), uri, response.getStatus());
    }

    private String abrevia(String s) {
        if (s == null) return "NULL";
        return s.length() > 8 ? s.substring(0, 8) + "..." : s;
    }

    private String recoverToken(HttpServletRequest request){
        var authHeader = request.getHeader("Authorization");
        if (authHeader == null || authHeader.isBlank()) {
            return null;
        }
        // Remove TODOS os prefixos "Bearer " (case insensitive), duplicados ou não.
        // Exemplos:
        //   "Bearer eyJ..."              → "eyJ..."
        //   "Bearer Bearer eyJ..."       → "eyJ..."
        //   "Bearer bearer Bearer eyJ..." → "eyJ..."
        //   "eyJ..." (sem prefixo)       → "eyJ..."
        String s = authHeader.trim();
        while (s.length() > 7 && s.substring(0, 7).equalsIgnoreCase("Bearer ")) {
            s = s.substring(7).trim();
        }
        return s;
    }
}