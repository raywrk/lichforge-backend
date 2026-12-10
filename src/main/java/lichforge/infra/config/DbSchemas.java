package lichforge.infra.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Nomes dos três bancos, para as consultas que cruzam de um banco para outro
 * (ex.: personagens + auth.account). Em produção são auth/characters/world; no local, acore_*.
 *
 * Por padrão o nome sai da própria URL de conexão (jdbc:mysql://host:porta/NOME?...), então
 * trocar URL1/URL2/URL3 já basta. Para forçar outro nome: db.schema.auth / .characters / .world.
 * Já vem entre crases, pronto para usar no SQL: `auth`.account
 */
@Component
public class DbSchemas {

    private static final Pattern NOME_NA_URL = Pattern.compile("^jdbc:[a-z]+://[^/]+/([^?;/]+)");
    private static final Pattern NOME_VALIDO = Pattern.compile("[A-Za-z0-9_$]+");

    private final String auth;
    private final String characters;
    private final String world;

    public DbSchemas(@Value("${db.schema.auth:}") String auth,
                     @Value("${db.schema.characters:}") String characters,
                     @Value("${db.schema.world:}") String world,
                     @Value("${db1.datasource.jdbc-url:}") String url1,
                     @Value("${db2.datasource.jdbc-url:}") String url2,
                     @Value("${db3.datasource.jdbc-url:}") String url3) {
        this.auth = escolher("auth", auth, url1);
        this.characters = escolher("characters", characters, url2);
        this.world = escolher("world", world, url3);
    }

    /** `auth` (ou o nome configurado), entre crases */
    public String auth() {
        return auth;
    }

    public String characters() {
        return characters;
    }

    public String world() {
        return world;
    }

    static String doUrl(String url) {
        if (url == null) return null;
        Matcher m = NOME_NA_URL.matcher(url.trim());
        return m.find() ? m.group(1) : null;
    }

    private static String escolher(String padrao, String forcado, String url) {
        String nome = forcado != null && !forcado.isBlank() ? forcado.trim() : doUrl(url);
        if (nome == null || nome.isBlank()) nome = padrao;
        if (!NOME_VALIDO.matcher(nome).matches()) {
            throw new IllegalStateException("Nome de banco inválido: " + nome);
        }
        return "`" + nome + "`";
    }
}
