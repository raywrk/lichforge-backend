package wrathbrasil.services.authPanda;

import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Base64;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Collectors;

@Service
public class PandaSoapService {

    private final String host = "45.146.81.73";
    private final int port = 7878;
    private final String soapUser = "admin";
    private final String soapPass = "rayfsrwttw";

    public String createAccount(String username, String password, String email) {
        try {
            String command = String.format("account create %s %s %s", username, password, email);
            return executeCommand(command);
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Erro ao criar conta SOAP no Panda: " + e.getMessage(), e);
        }
    }

    public String setAccountEmail(String username, String email) {
        try {
            String command = String.format("account set regmail %s %s", username, email);
            return executeCommand(command);
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Erro ao configurar e-mail SOAP no Panda: " + e.getMessage(), e);
        }
    }

    private String getSoapUrl() {
        return "http://" + host + ":" + port + "/";
    }

    public String sendMultipleItemsToChar(String charName, List<Integer> itemIds) throws Exception {
        String itemsSpaceSeparated = itemIds.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(" "));

        String command = String.format("send items %s \"Loja Wrath Brasil\" \"Obrigado pela sua compra!\" %s",
                charName, itemsSpaceSeparated);

        return executeCommand(command);
    }

    public String sendItemToChar(String charName, Integer itemId) throws Exception {
        String command = String.format("send items %s \"Loja Wrath Brasil\" \"Obrigado pela sua compra!\" %d", charName, itemId);
        return executeCommand(command);
    }

    public String executeCommand(String command) throws Exception {
        String xml = "<SOAP-ENV:Envelope " +
                "xmlns:SOAP-ENV=\"http://schemas.xmlsoap.org/soap/envelope/\" " +
                "xmlns:SOAP-ENC=\"http://schemas.xmlsoap.org/soap/encoding/\" " +
                "xmlns:xsi=\"http://www.w3.org/1999/XMLSchema-instance\" " +
                "xmlns:xsd=\"http://www.w3.org/1999/XMLSchema\" " +
                "xmlns:ns1=\"urn:TC\">" +
                "<SOAP-ENV:Body>" +
                "<ns1:executeCommand>" +
                "<command>" + command + " </command>" +
                "</ns1:executeCommand>" +
                "</SOAP-ENV:Body>" +
                "</SOAP-ENV:Envelope>";

        URL url = new URL(getSoapUrl());
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);

        conn.setRequestMethod("POST");
        conn.setDoOutput(true);

        String auth = soapUser + ":" + soapPass;
        String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes());
        conn.setRequestProperty("Authorization", "Basic " + encodedAuth);
        conn.setRequestProperty("Content-Type", "application/xml");

        try (OutputStream os = conn.getOutputStream()) {
            os.write(xml.getBytes());
        }

        if (conn.getResponseCode() != 200) {
            String errBody;
            try (Scanner s = new Scanner(conn.getErrorStream()).useDelimiter("\\A")) {
                errBody = s.hasNext() ? s.next() : "";
            }
            throw new RuntimeException("Falha na conexão SOAP (Panda): " + conn.getResponseMessage()
                    + " | Body: " + errBody);
        }

        String fullResponse;
        try (Scanner s = new Scanner(conn.getInputStream()).useDelimiter("\\A")) {
            fullResponse = s.hasNext() ? s.next() : "";
        }

        String cleanResult = extractSoapResult(fullResponse);

        if (cleanResult.toLowerCase().contains("player not found") || cleanResult.toLowerCase().contains("error")) {
            throw new RuntimeException("Erro no servidor de jogo (Panda): " + cleanResult);
        }

        return cleanResult;
    }

    private String extractSoapResult(String xml) {
        if (xml != null && xml.contains("<result>") && xml.contains("</result>")) {
            return xml.substring(xml.indexOf("<result>") + 8, xml.indexOf("</result>"));
        }
        return xml;
    }
}
