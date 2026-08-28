package wrathbrasil.infra.security;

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

@Component
public class SecurityFilter extends OncePerRequestFilter {
    @Autowired
    TokenService tokenService;
    @Autowired
    AccountWrathBrasilRepository userRepository;

    // @Override
    // protected boolean shouldNotFilter(HttpServletRequest request) {
    //     return request.getMethod().equalsIgnoreCase("OPTIONS");
    // }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        var token = this.recoverToken(request);
        var login = tokenService.validateToken(token);

//        String origin = request.getHeader("Origin");
//
//        if (origin != null &&
//                !origin.contains("wrathbrasil.com.br") &&
//                !origin.contains("wrathbrasil.shop")) {
//
//            response.setStatus(403);
//            return;
//        }

        if(login != null){
            AccountWrathBrasil user = userRepository.findByEmail(login).orElseThrow(() -> new RuntimeException("User Not Found"));

            // Recupera o sessionId do token
            String sessionIdFromToken = tokenService.getSessionIdFromToken(token);

            // Verifica se o sessionId do token é igual ao sessionId do banco de dados
            if (sessionIdFromToken != null && sessionIdFromToken.equals(user.getCurrentSessionId())) {
                var authorities = Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"));
                var authentication = new UsernamePasswordAuthenticationToken(user, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } else {
                // Se os sessionId forem diferentes, o token é considerado inválido
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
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
