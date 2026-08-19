package wrathbrasil.services.auth;
import org.springframework.stereotype.Service;
import wrathbrasil.domain.auth.ShopProduct;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Base64;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Collectors;

@Service
public class AzerothSoapService {

    private final String host = "45.146.81.105"; // IP da VPS 45.146.81.105
    private final int port = 7879;              // porta SOAP
    private final String soapUser = "admin";    // usuário GM
    private final String soapPass = "rayfsrwttw19";    // senha GM rayfsrwttw19

//    private final String host = "127.0.0.1"; // IP da VPS 212.38.89.79
//    private final int port = 7878;              // porta SOAP
//    private final String soapUser = "admin";    // usuário GM
//    private final String soapPass = "rayfsrwttw19";    // senha GM

    public String createAccount(String username, String password) {

        try {
            String xml = "<SOAP-ENV:Envelope " +
                    "xmlns:SOAP-ENV=\"http://schemas.xmlsoap.org/soap/envelope/\" " +
                    "xmlns:SOAP-ENC=\"http://schemas.xmlsoap.org/soap/encoding/\" " +
                    "xmlns:xsi=\"http://www.w3.org/1999/XMLSchema-instance\" " +
                    "xmlns:xsd=\"http://www.w3.org/1999/XMLSchema\" " +
                    "xmlns:ns1=\"urn:AC\">" +
                    "<SOAP-ENV:Body>" +
                    "<ns1:executeCommand>" +
                    "<command>account create " + username + " " + password + "</command>" +
                    "</ns1:executeCommand>" +
                    "</SOAP-ENV:Body>" +
                    "</SOAP-ENV:Envelope>";

            URL url = new URL("http://" + host + ":" + port + "/");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);

            String auth = soapUser + ":" + soapPass;
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes());
            conn.setRequestProperty("Authorization", "Basic " + encodedAuth);
            conn.setRequestProperty("Content-Type", "application/xml");

            try (OutputStream os = conn.getOutputStream()) {
                os.write(xml.getBytes());
            }

            java.util.Scanner s = new java.util.Scanner(conn.getInputStream()).useDelimiter("\\A");
            String response = s.hasNext() ? s.next() : "";
            s.close();

            return response;

        } catch (Exception e) {
            e.printStackTrace();
            return "Erro: " + e.getMessage();
        }
    }

    private String getSoapUrl() {
        return "http://" + host + ":" + port + "/";
    }

    public String sendMultipleItemsToChar(String charName, List<Integer> itemIds) throws Exception {
        // CORREÇÃO: Alterado de ShopProduct para java.util.stream.Collectors
        String itemsSpaceSeparated = itemIds.stream()
                .map(String::valueOf)
                .collect(java.util.stream.Collectors.joining(" "));

        // Comando final executado no console do server:
        String command = String.format("send items %s \"Loja Wrath Brasil\" \"Obrigado pela sua compra!\" %s",
                charName, itemsSpaceSeparated);

        return executeCommand(command);
    }


    public String sendItemToChar(String charName, Integer itemId) throws Exception {
        // Comando do AC: .send items <nome> "Assunto" "Mensagem" <itemid>
        String command = String.format("send items %s \"Loja Wrath Brasil\" \"Obrigado pela sua compra!\" %d", charName, itemId);
        var result = executeCommand(command);
        return result;
    }

    public String executeCommand(String command) throws Exception {
        String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
                "<SOAP-ENV:Envelope xmlns:SOAP-ENV=\"http://schemas.xmlsoap.org/soap/envelope/\" " +
                "xmlns:ns1=\"urn:AC\">" +
                "<SOAP-ENV:Body><ns1:executeCommand><command>" + command + "</command></ns1:executeCommand></SOAP-ENV:Body>" +
                "</SOAP-ENV:Envelope>";

        URL url = new URL(getSoapUrl());
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        // Configurações de segurança para a API não ficar pendurada
        conn.setConnectTimeout(5000); // 5 segundos para conectar
        conn.setReadTimeout(5000);    // 5 segundos para o AC responder

        conn.setRequestMethod("POST");
        conn.setDoOutput(true);

        String auth = soapUser + ":" + soapPass;
        String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes());
        conn.setRequestProperty("Authorization", "Basic " + encodedAuth);
        conn.setRequestProperty("Content-Type", "text/xml");

        try (OutputStream os = conn.getOutputStream()) {
            os.write(xml.getBytes());
        }

        if (conn.getResponseCode() != 200) {
            throw new RuntimeException("Falha na conexão SOAP: " + conn.getResponseMessage());
        }

        String fullResponse;
        try (Scanner s = new Scanner(conn.getInputStream()).useDelimiter("\\A")) {
            fullResponse = s.hasNext() ? s.next() : "";
        }

        // EXTRAÇÃO DO RESULTADO: O AC responde dentro de <result>...</result>
        String cleanResult = extractSoapResult(fullResponse);

        // VALIDAÇÃO: Se o console disse que o player não existe, a gente barra aqui!
        if (cleanResult.toLowerCase().contains("player not found") || cleanResult.toLowerCase().contains("error")) {
            throw new RuntimeException("Erro no servidor de jogo: " + cleanResult);
        }

        return cleanResult;
    }

    private String extractSoapResult(String xml) {
        if (xml != null && xml.contains("<result>") && xml.contains("</result>")) {
            return xml.substring(xml.indexOf("<result>") + 8, xml.indexOf("</result>"));
        }
        return xml; // Retorna o bruto se falhar na extração
    }

//    public String executeCommand(String command) throws Exception {
//        String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
//                "<SOAP-ENV:Envelope xmlns:SOAP-ENV=\"http://schemas.xmlsoap.org/soap/envelope/\" " +
//                "xmlns:ns1=\"urn:AC\">" +
//                "<SOAP-ENV:Body><ns1:executeCommand><command>" + command + "</command></ns1:executeCommand></SOAP-ENV:Body>" +
//                "</SOAP-ENV:Envelope>";
//
//        // Gerando a URL dinamicamente
//        URL url = new URL(getSoapUrl());
//
//        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
//        conn.setRequestMethod("POST");
//        conn.setDoOutput(true);
//
//        String auth = soapUser + ":" + soapPass;
//        String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes());
//        conn.setRequestProperty("Authorization", "Basic " + encodedAuth);
//        conn.setRequestProperty("Content-Type", "text/xml");
//
//        try (OutputStream os = conn.getOutputStream()) {
//            os.write(xml.getBytes());
//        }
//
//        if (conn.getResponseCode() != 200) {
//            throw new RuntimeException("Falha no SOAP: " + conn.getResponseMessage());
//        }
//
//        try (Scanner s = new Scanner(conn.getInputStream()).useDelimiter("\\A")) {
//            return s.hasNext() ? s.next() : "";
//        }
//    }

}