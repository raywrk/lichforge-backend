package lichforge.services.auth;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Scanner;

/**
 * Ponte SOAP com o AzerothCore. Mantido apenas para recarregar o VIP;
 * criação de conta e entrega de itens são feitas diretamente no banco.
 */
@Slf4j
@Service
public class AzerothSoapService {

    @Value("${soap.host:45.146.81.105}")
    private String host;

    @Value("${soap.port:7879}")
    private int port;

    @Value("${soap.user:admin}")
    private String soapUser;

    @Value("${soap.password:rayfsrwttw19}")
    private String soapPass;

    /** Comando do servidor que relê a tabela de VIP (no jogo: .vip reload; pelo SOAP vai sem o ponto). */
    public static final String VIP_RELOAD = "vip reload";

    public String reloadVip() throws Exception {
        return executeCommand(VIP_RELOAD);
    }

    public String executeCommand(String command) throws Exception {
        if (command == null || command.isBlank()) {
            throw new IllegalArgumentException("Comando SOAP vazio.");
        }

        String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<SOAP-ENV:Envelope xmlns:SOAP-ENV=\"http://schemas.xmlsoap.org/soap/envelope/\" "
                + "xmlns:ns1=\"urn:AC\">"
                + "<SOAP-ENV:Body><ns1:executeCommand><command>"
                + escapeXml(command)
                + "</command></ns1:executeCommand></SOAP-ENV:Body>"
                + "</SOAP-ENV:Envelope>";

        HttpURLConnection conn = (HttpURLConnection) new URL(getSoapUrl()).openConnection();
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);

        String auth = soapUser + ":" + soapPass;
        String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
        conn.setRequestProperty("Authorization", "Basic " + encodedAuth);
        conn.setRequestProperty("Content-Type", "text/xml; charset=UTF-8");

        try (OutputStream os = conn.getOutputStream()) {
            os.write(xml.getBytes(StandardCharsets.UTF_8));
        }

        if (conn.getResponseCode() != 200) {
            throw new RuntimeException("Falha na conexão SOAP: " + conn.getResponseMessage());
        }

        String fullResponse;
        try (Scanner scanner = new Scanner(conn.getInputStream(), StandardCharsets.UTF_8).useDelimiter("\\A")) {
            fullResponse = scanner.hasNext() ? scanner.next() : "";
        }

        log.info("Comando SOAP executado: {}", command);
        return extractSoapResult(fullResponse);
    }

    private String getSoapUrl() {
        return "http://" + host + ":" + port + "/";
    }

    private static String escapeXml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private static String extractSoapResult(String xml) {
        if (xml != null && xml.contains("<result>") && xml.contains("</result>")) {
            return xml.substring(xml.indexOf("<result>") + 8, xml.indexOf("</result>"));
        }
        return xml == null ? "" : xml;
    }
}
