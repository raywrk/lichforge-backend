package wrathbrasil.infra.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import org.springframework.transaction.annotation.Transactional;
import wrathbrasil.domain.auth.AccountWrathBrasil;
import wrathbrasil.repositories.auth.AccountWrathBrasilRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
public class TokenService {
    @Autowired private AccountWrathBrasilRepository userRepository;

    @Value("${api.security.token.secret}")
    private String secret;

    public String getSessionIdFromToken(String token){
        try {
            Algorithm algorithm = Algorithm.HMAC256(secret);
            return JWT.require(algorithm)
                    .withIssuer("login-auth-api")
                    .build()
                    .verify(token)
                    .getClaim("sessionId").asString();
        } catch (JWTVerificationException exception) {
            return null;
        }
    }

    @Transactional("authTransactionManager")
    public String generateToken(AccountWrathBrasil user){
        try {
            Algorithm algorithm = Algorithm.HMAC256(secret);

            // Gerar um novo sessionId e armazenar no usuário
            String sessionId = UUID.randomUUID().toString();
            user.setCurrentSessionId(sessionId);
            userRepository.save(user);  // Salva o novo sessionId no banco

            // Incluir o sessionId no JWT
            String token = JWT.create()
                    .withIssuer("login-auth-api")
                    .withSubject(user.getEmail())
                    .withClaim("sessionId", sessionId)
                    .withExpiresAt(this.generateExpirationDate())
                    .sign(algorithm);

            return token;
        } catch (JWTCreationException exception){
            throw new RuntimeException("Error while authenticating");
        }
    }


    public String validateToken(String token){
        try {
            Algorithm algorithm = Algorithm.HMAC256(secret);
            return JWT.require(algorithm)
                    .withIssuer("login-auth-api")
                    .build()
                    .verify(token)
                    .getSubject();
        } catch (JWTVerificationException exception) {
            return null;
        }
    }

    private Instant generateExpirationDate(){
        return LocalDateTime.now().plusHours(2).toInstant(ZoneOffset.of("-03:00"));
    }
}
