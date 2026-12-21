package lichforge.infra.security;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Nível de GM da conta (tabela account_access do AzerothCore, banco auth).
 * GM 2 ou mais = administrador do painel de notícias.
 * Guarda o resultado por 60 segundos para não consultar o banco a cada requisição.
 */
@Component
public class AdminAccess {

    private static final long CACHE_MS = 60_000L;

    private final JdbcTemplate jdbc;
    private final int nivelMinimo;
    private final Map<Long, long[]> cache = new ConcurrentHashMap<>();   // accountId -> {gmlevel, expira}

    public AdminAccess(@Qualifier("authDataSource") DataSource authDataSource,
                       @Value("${noticias.gm-nivel-minimo:2}") int nivelMinimo) {
        this.jdbc = new JdbcTemplate(authDataSource);
        this.nivelMinimo = nivelMinimo;
    }

    public int gmLevel(Long accountId) {
        if (accountId == null) return 0;
        long agora = System.currentTimeMillis();
        long[] c = cache.get(accountId);
        if (c != null && c[1] > agora) return (int) c[0];
        int nivel = 0;
        try {
            Integer v = jdbc.queryForObject(
                    "SELECT COALESCE(MAX(gmlevel), 0) FROM account_access WHERE id = ?", Integer.class, accountId);
            nivel = v == null ? 0 : v;
        } catch (Exception e) {
            nivel = 0;   // na dúvida, não é admin
        }
        cache.put(accountId, new long[]{nivel, agora + CACHE_MS});
        return nivel;
    }

    public boolean isAdmin(Long accountId) {
        return gmLevel(accountId) >= nivelMinimo;
    }

    public int nivelMinimo() {
        return nivelMinimo;
    }
}
