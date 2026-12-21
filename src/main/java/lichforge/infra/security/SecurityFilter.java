package lichforge.infra.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lichforge.domain.auth.Account;
import lichforge.repositories.auth.AccountRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

@Component
public class SecurityFilter extends OncePerRequestFilter {
    @Autowired
    TokenService tokenService;
    @Autowired
    AccountRepository accountRepository;
    @Autowired
    AdminAccess adminAccess;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String token = this.recoverToken(request);
        String email = token == null ? null : tokenService.validateToken(token);

        if (email != null) {
            Account account = accountRepository.findByEmailIgnoreCase(email).orElse(null);
            if (account != null) {
                // GM 2+ (account_access) também ganha ROLE_ADMIN: painel de notícias.
                var authorities = adminAccess.isAdmin(account.getId())
                        ? List.of(new SimpleGrantedAuthority("ROLE_USER"), new SimpleGrantedAuthority("ROLE_ADMIN"))
                        : Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"));
                var authentication = new UsernamePasswordAuthenticationToken(account, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } else {
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }

    private String recoverToken(HttpServletRequest request) {
        var authHeader = request.getHeader("Authorization");
        if (authHeader == null || authHeader.isBlank()) {
            return null;
        }
        // Remove TODOS os prefixos "Bearer " (case insensitive), duplicados ou não.
        String s = authHeader.trim();
        while (s.length() > 7 && s.substring(0, 7).equalsIgnoreCase("Bearer ")) {
            s = s.substring(7).trim();
        }
        return s;
    }
}
