package lichforge.services.news;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;

/**
 * Envia e apaga arquivos no Cloudflare R2 pela API compatível com S3 (assinatura AWS SigV4 feita aqui,
 * sem SDK). Configuração por variáveis de ambiente na Railway:
 *   R2_ACCOUNT_ID, R2_ACCESS_KEY_ID, R2_SECRET_ACCESS_KEY, R2_BUCKET, R2_PUBLIC_URL
 */
@Service
public class R2Storage {

    private static final DateTimeFormatter AMZ_DATA_HORA = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");
    private static final DateTimeFormatter AMZ_DATA = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String REGIAO = "auto";

    private final String accountId;
    private final String accessKey;
    private final String secretKey;
    private final String bucket;
    private final String publicUrl;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public R2Storage(@Value("${r2.account-id:}") String accountId,
                     @Value("${r2.access-key:}") String accessKey,
                     @Value("${r2.secret-key:}") String secretKey,
                     @Value("${r2.bucket:}") String bucket,
                     @Value("${r2.public-url:}") String publicUrl) {
        this.accountId = accountId.trim();
        this.accessKey = accessKey.trim();
        this.secretKey = secretKey.trim();
        this.bucket = bucket.trim();
        this.publicUrl = publicUrl.trim().replaceAll("/+$", "");
    }

    public boolean configurado() {
        return !accountId.isEmpty() && !accessKey.isEmpty() && !secretKey.isEmpty() && !bucket.isEmpty() && !publicUrl.isEmpty();
    }

    /** URL pública do arquivo (ex.: https://cdn.lichforge.com.br/noticias/2026/12/abc.jpg). */
    public String urlPublica(String chave) {
        return publicUrl + "/" + chave;
    }

    /** Devolve a chave (caminho dentro do bucket) se a URL for deste R2; senão null. */
    public String chaveDaUrl(String url) {
        if (url == null || publicUrl.isEmpty() || !url.startsWith(publicUrl + "/")) return null;
        return url.substring(publicUrl.length() + 1);
    }

    public void enviar(String chave, byte[] conteudo, String contentType) throws Exception {
        HttpResponse<String> r = executar("PUT", chave, conteudo, contentType, "public, max-age=31536000, immutable");
        if (r.statusCode() / 100 != 2) {
            throw new IllegalStateException("R2 recusou o envio (HTTP " + r.statusCode() + ")");
        }
    }

    public void apagar(String chave) {
        try {
            executar("DELETE", chave, new byte[0], null, null);
        } catch (Exception ignored) {
            // apagar a imagem antiga é só limpeza; se falhar, a notícia continua apagada
        }
    }

    private HttpResponse<String> executar(String metodo, String chave, byte[] corpo, String contentType,
                                          String cacheControl) throws Exception {
        if (!configurado()) throw new IllegalStateException("R2 não configurado (variáveis R2_* na Railway)");
        if (!chave.matches("[A-Za-z0-9/_.-]+")) throw new IllegalArgumentException("chave inválida");

        String host = accountId + ".r2.cloudflarestorage.com";
        String caminho = "/" + bucket + "/" + chave;
        ZonedDateTime agora = ZonedDateTime.now(ZoneOffset.UTC);
        String amzData = agora.format(AMZ_DATA_HORA);
        String data = agora.format(AMZ_DATA);
        String hashCorpo = hex(sha256(corpo));

        // cabeçalhos assinados, em ordem alfabética
        StringBuilder canon = new StringBuilder();
        StringBuilder nomes = new StringBuilder();
        if (cacheControl != null) { canon.append("cache-control:").append(cacheControl).append('\n'); nomes.append("cache-control;"); }
        if (contentType != null) { canon.append("content-type:").append(contentType).append('\n'); nomes.append("content-type;"); }
        canon.append("host:").append(host).append('\n');
        canon.append("x-amz-content-sha256:").append(hashCorpo).append('\n');
        canon.append("x-amz-date:").append(amzData).append('\n');
        nomes.append("host;x-amz-content-sha256;x-amz-date");
        String assinados = nomes.toString();

        String requisicaoCanonica = metodo + "\n" + caminho + "\n" + "" + "\n" + canon + "\n" + assinados + "\n" + hashCorpo;
        String escopo = data + "/" + REGIAO + "/s3/aws4_request";
        String paraAssinar = "AWS4-HMAC-SHA256\n" + amzData + "\n" + escopo + "\n"
                + hex(sha256(requisicaoCanonica.getBytes(StandardCharsets.UTF_8)));

        byte[] k = hmac(("AWS4" + secretKey).getBytes(StandardCharsets.UTF_8), data);
        k = hmac(k, REGIAO);
        k = hmac(k, "s3");
        k = hmac(k, "aws4_request");
        String assinatura = hex(hmac(k, paraAssinar));

        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("https://" + host + caminho))
                .timeout(Duration.ofSeconds(30))
                .header("x-amz-content-sha256", hashCorpo)
                .header("x-amz-date", amzData)
                .header("Authorization", "AWS4-HMAC-SHA256 Credential=" + accessKey + "/" + escopo
                        + ", SignedHeaders=" + assinados + ", Signature=" + assinatura);
        if (contentType != null) b.header("Content-Type", contentType);
        if (cacheControl != null) b.header("Cache-Control", cacheControl);
        b.method(metodo, corpo.length == 0 ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(corpo));
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static byte[] sha256(byte[] d) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(d);
    }

    private static byte[] hmac(byte[] chave, String texto) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(chave, "HmacSHA256"));
        return mac.doFinal(texto.getBytes(StandardCharsets.UTF_8));
    }

    private static String hex(byte[] b) {
        return HexFormat.of().formatHex(b);
    }
}
