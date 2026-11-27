package lichforge.services.auth;

import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${mail.from.name}")
    private String fromName;

    @Value("${mail.from.email}")
    private String fromEmail;

    @Value("${site.confirm.url:http://localhost:4200/confirmar-conta}")
    private String confirmUrl;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendConfirmation(String toEmail, String username, String token) {
        String link = confirmUrl + "?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
        String html = buildConfirmationHtml(username, link);
        sendHtml(toEmail, "Confirme sua conta - LichForge", html);
    }

    public void sendPasswordReset(String toEmail, String username, String newPassword) {
        String subject = "Recuperação de senha - LichForge";
        String htmlBody = buildResetPasswordHtml(username, newPassword);
        sendHtml(toEmail, subject, htmlBody);
    }

    private void sendHtml(String to, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(new InternetAddress(fromEmail, fromName));
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);

            mailSender.send(message);
        } catch (Exception e) {
            throw new RuntimeException("Erro ao enviar e-mail: " + e.getMessage(), e);
        }
    }

    private String buildConfirmationHtml(String username, String link) {
        String u = escapeHtml(username);
        String l = escapeHtml(link);
        return """
            <div style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
                        max-width: 600px; margin: 0 auto;
                        background-color: #0b0d12; border-radius: 14px; overflow: hidden;
                        border: 1px solid #1e2230;">
              <div style="padding: 32px 28px;
                          background: linear-gradient(135deg, #0e1426 0%%, #111a36 100%%);">
                <h1 style="margin: 0 0 6px 0; color: #fefefe; font-size: 26px; letter-spacing: .4px;">
                  ✨ Confirme sua conta
                </h1>
                <p style="margin: 0; color: #c9cfe0; font-size: 14px;">
                  LichForge — falta pouco para entrar no jogo.
                </p>
              </div>

              <div style="padding: 28px; color: #e7eaf5; font-size: 15px; line-height: 1.6;">
                <p>Olá, <strong style="color: #ffd968;">{username}</strong>!</p>

                <p>Seu cadastro foi recebido. Para criar a conta e liberar o login no jogo, confirme seu e-mail.</p>

                <p style="text-align: center; margin: 26px 0;">
                  <a href="{link}" style="display: inline-block; padding: 13px 28px;
                     background: #ffd968; color: #12151f; text-decoration: none;
                     border-radius: 8px; font-weight: 700;">
                    Confirmar conta
                  </a>
                </p>

                <p style="color: #9aa3bf; font-size: 13px;">
                  O link vale por 24 horas. Se você não fez esse cadastro, ignore este e-mail.
                </p>

                <p style="color: #7a819a; font-size: 12px; word-break: break-all;">
                  Se o botão não funcionar, copie este endereço no navegador:<br />
                  {link}
                </p>

                <div style="margin-top: 28px;
                            border-top: 1px solid #1c233a;
                            padding-top: 16px;
                            font-size: 12px;
                            color: #7a819a;">
                  <strong style="color: #cfd6ee;">LichForge</strong> &mdash; este e-mail foi enviado automaticamente,
                  por favor não responda esta mensagem.
                </div>
              </div>
            </div>
        """
        .replace("{username}", u)
        .replace("{link}", l);
    }

    private String buildResetPasswordHtml(String username, String newPassword) {
        String u = escapeHtml(username);
        String p = escapeHtml(newPassword);
        return """
            <div style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
                        max-width: 600px; margin: 0 auto;
                        background-color: #0b0d12; border-radius: 14px; overflow: hidden;
                        border: 1px solid #1e2230;">
              <div style="padding: 32px 28px;
                          background: linear-gradient(135deg, #0e1426 0%%, #111a36 100%%);">
                <h1 style="margin: 0 0 6px 0; color: #fefefe; font-size: 26px; letter-spacing: .4px;">
                  🔑 Recuperação de senha
                </h1>
                <p style="margin: 0; color: #c9cfe0; font-size: 14px;">
                  LichForge — sua senha temporária está abaixo.
                </p>
              </div>

              <div style="padding: 28px; color: #e7eaf5; font-size: 15px; line-height: 1.6;">
                <p>Olá, <strong style="color: #ffd968;">{username}</strong>!</p>

                <p>Você solicitou a redefinição da sua senha. Segue sua nova senha temporária:</p>

                <div style="margin: 20px 0; padding: 18px 22px;
                            background: #0f1529;
                            border: 1px dashed #2d3a63; border-radius: 10px;
                            text-align: center;">
                  <span style="font-size: 12px; color: #93a0c2; text-transform: uppercase;
                               letter-spacing: 1.2px;">Sua nova senha</span>
                  <div style="margin-top: 8px; font-size: 26px; font-weight: 700;
                              color: #79d28f; letter-spacing: 2px;">
                    {password}
                  </div>
                </div>

                <p style="color: #9aa3bf; font-size: 13px; margin-top: 24px;">
                  Se você não solicitou essa recuperação, ignore este e-mail e sua senha
                  permanecerá inalterada.
                </p>

                <div style="margin-top: 28px;
                            border-top: 1px solid #1c233a;
                            padding-top: 16px;
                            font-size: 12px;
                            color: #7a819a;">
                  <strong style="color: #cfd6ee;">LichForge</strong> &mdash; o email foi enviado automaticamente,
                  por favor não responda esta mensagem.
                </div>
              </div>
            </div>
        """
        .replace("{username}", u)
        .replace("{password}", p);
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
