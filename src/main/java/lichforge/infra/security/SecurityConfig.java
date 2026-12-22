package lichforge.infra.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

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
                .authorizeHttpRequests(authorize -> authorize
                        // Painel de notícias: só GM 2+ (ROLE_ADMIN). Fica ANTES do "/site/**" liberado lá embaixo.
                        .requestMatchers("/site/wotlk/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/auth/login", "/site/wotlk/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/login-desktop").permitAll()
                        // Launcher desktop: info, Armory e World Database são públicos; o resto de /launcher/v1 exige token.
                        .requestMatchers(HttpMethod.GET, "/launcher/v1/info", "/launcher/v1/armory", "/launcher/v1/database",
                                "/launcher/v1/news.json", "/launcher/v1/patchnotes.md").permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/forgot-password", "/site/wotlk/forgot-password").permitAll()
                        .requestMatchers(HttpMethod.GET, "/site/wotlk/account", "/site/wotlk/account/**",
                                "/site/wotlk/referral/me").authenticated()
                        .requestMatchers(HttpMethod.POST, "/site/wotlk/account/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/site/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/site/**").permitAll()
                        .requestMatchers("/webhook/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(
                        (request, response, authException) -> response.sendError(HttpServletResponse.SC_UNAUTHORIZED)))
                .addFilterBefore(securityFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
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
