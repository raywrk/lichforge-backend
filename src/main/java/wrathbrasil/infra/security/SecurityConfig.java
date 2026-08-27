package wrathbrasil.infra.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.cors.CorsConfigurationSource;
import wrathbrasil.infra.cors.CorsConfig;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Map;

@Slf4j
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private CustomUserDetailsService userDetailsService;

    @Autowired
    SecurityFilter securityFilter;

    @Autowired
    RateLimitFilter rateLimitFilter;

    @Autowired
    private CorsConfigurationSource corsConfigurationSource;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf.disable())
                .headers(headers -> headers.frameOptions(frame -> frame.disable()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint())
                        .accessDeniedHandler(accessDeniedHandler())
                )
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/login-desktop").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/players/register").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/players/confirm").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/characters/hero-stats").permitAll()
                        .requestMatchers("/webhook/**").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(securityFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint() {
        return (request, response, authException) -> {
            String uri = request.getRequestURI();
            String method = request.getMethod();
            String authHeader = request.getHeader("Authorization");

            StringWriter sw = new StringWriter();
            authException.printStackTrace(new PrintWriter(sw));

            log.error("""
                    ⛔ [401 - UNAUTHORIZED / AuthenticationEntryPoint]
                    Método:        {}
                    URI:           {}
                    Auth Header:   {}
                    Exceção:       {}
                    Stack:         {}
                    """,
                    method,
                    uri,
                    authHeader != null && !authHeader.isBlank() ? "Bearer " + authHeader.substring(0, Math.min(10, authHeader.length())) + "..." : "AUSENTE/VAZIO",
                    authException.getClass().getSimpleName() + ": " + authException.getMessage(),
                    sw.toString().lines().limit(5).toList()
            );

            response.setStatus(401);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("""
                {"error":"Não autenticado","detalhe":"%s","uri":"%s"}
                """.formatted(
                    authException.getMessage() != null ? authException.getMessage() : "Token ausente, inválido ou sessão expirada",
                    uri
                ));
        };
    }

    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            String uri = request.getRequestURI();
            String method = request.getMethod();
            boolean isAutenticado = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication() != null
                    && org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().isAuthenticated()
                    && !(org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication()
                            instanceof org.springframework.security.authentication.AnonymousAuthenticationToken);

            String authorities = "N/A";
            Object principal = "N/A";
            var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth != null) {
                authorities = auth.getAuthorities().toString();
                principal = auth.getPrincipal() != null ? auth.getPrincipal().toString() : "null";
            }

            StringWriter sw = new StringWriter();
            accessDeniedException.printStackTrace(new PrintWriter(sw));

            log.error("""
                    🚫 [403 - FORBIDDEN / AccessDeniedHandler]
                    Método:           {}
                    URI:              {}
                    Está autenticado? {}
                    Authorities:      {}
                    Principal:        {}
                    Exceção:          {}
                    """,
                    method,
                    uri,
                    isAutenticado,
                    authorities,
                    principal instanceof String && ((String) principal).length() > 60 ? ((String) principal).substring(0, 60) + "..." : principal,
                    accessDeniedException.getClass().getSimpleName() + ": " + accessDeniedException.getMessage()
            );

            response.setStatus(403);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("""
                {"error":"Acesso negado","detalhe":"%s","uri":"%s","autenticado":%b,"authorities":"%s"}
                """.formatted(
                    accessDeniedException.getMessage() != null ? accessDeniedException.getMessage() : "Sem permissão para acessar este recurso",
                    uri,
                    isAutenticado,
                    authorities
                ));
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
}
