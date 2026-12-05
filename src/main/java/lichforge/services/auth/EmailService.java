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

    /** Endereço do site, sem barra no fim: logo e botões dos e-mails. */
    @Value("${site.url:https://www.lichforge.com.br}")
    private String siteUrl;

    /** Cliente web do jogo, para o "Jogar agora" do e-mail de boas-vindas. */
    @Value("${site.play.url:https://play.lichforge.com.br/}")
    private String playUrl;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /** Depois da confirmação: a conta já existe no jogo e o login está liberado. */
    public void sendWelcome(String toEmail, String username, int vipDays) {
        sendHtml(toEmail, "Sua conta está pronta - LichForge", buildWelcomeHtml(username, vipDays));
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
            // {siteUrl} aparece no logo e nos botões de todos os modelos
            helper.setText(htmlBody.replace("{siteUrl}", escapeHtml(stripSlash(siteUrl))), true);

            mailSender.send(message);
        } catch (Exception e) {
            throw new RuntimeException("Erro ao enviar e-mail: " + e.getMessage(), e);
        }
    }

    private String buildConfirmationHtml(String username, String link) {
        String u = escapeHtml(username);
        String l = escapeHtml(link);
        return """
            <!-- LichForge · e-mail de confirmação de conta. Campos entre chaves: username, link (aparece duas vezes) e siteUrl (endereço do site, sem barra no fim). -->
                    <link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Alegreya+Sans:wght@500;700;800&amp;family=New+Rocker&amp;display=swap">
                    <div lang="pt-BR" style="margin:0; padding:32px 12px; background-color:#0a0d11;">
                      <!--[if mso]><table role="presentation" width="600" align="center" cellpadding="0" cellspacing="0" border="0"><tr><td><![endif]-->
                      <div style="max-width:600px; margin:0 auto; background-color:#12171c; border:1px solid #05070a; font-family:'Alegreya Sans', 'Segoe UI', Arial, Helvetica, sans-serif;">
                
                        <!-- topo: o logo do site sobre o ferro, com a linha de brasa da forja embaixo -->
                        <div style="padding:26px 16px 22px; text-align:center; background-color:#0e1317; border-bottom:3px solid #b9420c;">
                          <a href="{siteUrl}" style="text-decoration:none;"><img src="https://www.lichforge.com.br/arte/logo-720.avif" width="296" height="104" alt="LichForge" style="display:inline-block; width:296px; height:104px; border:0; outline:none; color:#f1c768; font-family:Georgia, 'Times New Roman', serif; font-size:30px; font-weight:bold; line-height:104px;"></a>
                        </div>
                
                        <div style="padding:30px 28px 4px; color:#e9e1cf; font-size:17px; line-height:26px;">
                          <h1 style="margin:0 0 18px; font-family:'New Rocker', Georgia, 'Times New Roman', serif; font-size:31px; line-height:38px; font-weight:normal; color:#f1c768;">Confirme sua conta</h1>
                
                          <p style="margin:0 0 18px;">Falta pouco para entrar no jogo. Seu cadastro foi recebido e este é o seu login:</p>
                
                          <!-- o login gravado na plaqueta de aço, como na tela de conta criada do site -->
                          <div style="margin:0 0 22px; padding:3px; background-color:#05070a;">
                            <div style="padding:16px 14px 14px; text-align:center; background-color:#1c242a; border:1px solid #4a5761;">
                              <span style="font-family:'New Rocker', Georgia, 'Times New Roman', serif; font-size:30px; line-height:36px; font-weight:bold; letter-spacing:3px; text-transform:uppercase; color:#dceaf2;">{username}</span>
                            </div>
                          </div>
                
                          <p style="margin:0 0 22px;">Para criar a conta e liberar a entrada no jogo, confirme o seu e-mail:</p>
                
                          <!-- botão dourado, como as abas abertas do site -->
                          <div style="margin:0 0 28px; text-align:center;">
                            <a href="{link}" style="display:inline-block; padding:14px 34px 12px; background-color:#e0a645; border:1px solid #05070a; border-bottom:4px solid #a9691f; border-radius:3px; color:#2a1605; font-size:17px; line-height:22px; font-weight:bold; text-decoration:none;">Confirmar conta</a>
                          </div>
                
                          <!-- aviso na chapa fria do site -->
                          <div style="margin:0 0 22px; padding:13px 16px; background-color:#10222d; border:1px solid #3f7f9e; color:#dcf2fb; font-size:15px; line-height:22px;">
                            Se você não fez esse cadastro, é só ignorar este e-mail: nenhuma conta será criada.
                          </div>
                
                          <!-- o endereço inteiro, para quem não consegue clicar no botão -->
                          <p style="margin:0 0 8px; color:#a3afb8; font-size:14px; line-height:20px;">Se o botão não funcionar, copie este endereço no navegador:</p>
                          <div style="margin:0 0 28px; padding:10px 12px; background-color:#080b0e; border:1px solid #05070a; border-bottom:2px solid #44515b; font-family:Consolas, Menlo, 'Courier New', monospace; font-size:13px; line-height:19px; color:#ffd48a; word-break:break-all; overflow-wrap:anywhere;">{link}</div>
                        </div>
                
                        <div style="padding:16px 28px 22px; border-top:1px solid #232b32; color:#8d9aa4; font-size:13px; line-height:19px;">
                          <strong style="color:#cfc6b3;">LichForge</strong> &middot; e-mail automático, não precisa responder.
                        </div>
                      </div>
                      <!--[if mso]></td></tr></table><![endif]-->
                    </div>
        """
        .replace("{username}", u)
        .replace("{link}", l);
    }

    private String buildResetPasswordHtml(String username, String newPassword) {
        String u = escapeHtml(username);
        String p = escapeHtml(newPassword);
//        return """
//            <div style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
//                        max-width: 600px; margin: 0 auto;
//                        background-color: #0b0d12; border-radius: 14px; overflow: hidden;
//                        border: 1px solid #1e2230;">
//              <div style="padding: 32px 28px;
//                          background: linear-gradient(135deg, #0e1426 0%%, #111a36 100%%);">
//                <h1 style="margin: 0 0 6px 0; color: #fefefe; font-size: 26px; letter-spacing: .4px;">
//                  🔑 Recuperação de senha
//                </h1>
//                <p style="margin: 0; color: #c9cfe0; font-size: 14px;">
//                  LichForge — sua senha temporária está abaixo.
//                </p>
//              </div>
//
//              <div style="padding: 28px; color: #e7eaf5; font-size: 15px; line-height: 1.6;">
//                <p>Olá, <strong style="color: #ffd968;">{username}</strong>!</p>
//
//                <p>Você solicitou a redefinição da sua senha. Segue sua nova senha temporária:</p>
//
//                <div style="margin: 20px 0; padding: 18px 22px;
//                            background: #0f1529;
//                            border: 1px dashed #2d3a63; border-radius: 10px;
//                            text-align: center;">
//                  <span style="font-size: 12px; color: #93a0c2; text-transform: uppercase;
//                               letter-spacing: 1.2px;">Sua nova senha</span>
//                  <div style="margin-top: 8px; font-size: 26px; font-weight: 700;
//                              color: #79d28f; letter-spacing: 2px;">
//                    {password}
//                  </div>
//                </div>
//
//                <p style="color: #9aa3bf; font-size: 13px; margin-top: 24px;">
//                  Se você não solicitou essa recuperação, ignore este e-mail e sua senha
//                  permanecerá inalterada.
//                </p>
//
//                <div style="margin-top: 28px;
//                            border-top: 1px solid #1c233a;
//                            padding-top: 16px;
//                            font-size: 12px;
//                            color: #7a819a;">
//                  <strong style="color: #cfd6ee;">LichForge</strong> &mdash; o email foi enviado automaticamente,
//                  por favor não responda esta mensagem.
//                </div>
//              </div>
//            </div>
//        """
        return """
                <!-- LichForge · e-mail de recuperação de senha. Campos entre chaves: username, password e siteUrl (endereço do site, sem barra no fim). -->
                <link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Alegreya+Sans:wght@500;700;800&amp;family=New+Rocker&amp;display=swap">
                <div lang="pt-BR" style="margin:0; padding:32px 12px; background-color:#0a0d11;">
                  <!--[if mso]><table role="presentation" width="600" align="center" cellpadding="0" cellspacing="0" border="0"><tr><td><![endif]-->
                  <div style="max-width:600px; margin:0 auto; background-color:#12171c; border:1px solid #05070a; font-family:'Alegreya Sans', 'Segoe UI', Arial, Helvetica, sans-serif;">
                
                    <!-- topo: o logo do site sobre o ferro, com a linha de brasa da forja embaixo -->
                    <div style="padding:26px 16px 22px; text-align:center; background-color:#0e1317; border-bottom:3px solid #b9420c;">
                      <a href="{siteUrl}" style="text-decoration:none;"><img src="https://www.lichforge.com.br/arte/logo-720.avif" width="296" height="104" alt="LichForge" style="display:inline-block; width:296px; height:104px; border:0; outline:none; color:#f1c768; font-family:Georgia, 'Times New Roman', serif; font-size:30px; font-weight:bold; line-height:104px;"></a>
                    </div>
                
                    <div style="padding:30px 28px 4px; color:#e9e1cf; font-size:17px; line-height:26px;">
                      <h1 style="margin:0 0 18px; font-family:'New Rocker', Georgia, 'Times New Roman', serif; font-size:31px; line-height:38px; font-weight:normal; color:#f1c768;">Recuperação de senha</h1>
                
                      <p style="margin:0 0 14px;">Olá, <strong style="color:#ffffff;">{username}</strong>.</p>
                      <p style="margin:0 0 18px;">Recebemos o pedido para recuperar a senha da sua conta. Entre com esta senha temporária:</p>
                
                      <!-- a senha, na mesma caixa funda do comando de realmlist do site -->
                      <div style="margin:0 0 24px; padding:18px 16px 16px; text-align:center; background-color:#080b0e; border:1px solid #05070a; border-bottom:2px solid #44515b;">
                        <span style="font-family:Consolas, Menlo, 'Courier New', monospace; font-size:28px; line-height:36px; font-weight:bold; letter-spacing:3px; color:#ffd48a;">{password}</span>
                      </div>
                
                      <p style="margin:0 0 22px;">Depois de entrar, troque por uma senha só sua em <strong style="color:#ffffff;">Minha conta &rsaquo; Segurança</strong>. A mesma senha vale no navegador, no celular e no PC.</p>
                
                      <!-- botão dourado, como as abas abertas do site -->
                      <div style="margin:0 0 28px; text-align:center;">
                        <a href="{siteUrl}/conta?aba=seguranca" style="display:inline-block; padding:14px 30px 12px; background-color:#e0a645; border:1px solid #05070a; border-bottom:4px solid #a9691f; border-radius:3px; color:#2a1605; font-size:17px; line-height:22px; font-weight:bold; text-decoration:none;">Trocar minha senha</a>
                      </div>
                
                      <!-- aviso na chapa fria do site -->
                      <div style="margin:0 0 28px; padding:13px 16px; background-color:#10222d; border:1px solid #3f7f9e; color:#dcf2fb; font-size:15px; line-height:22px;">
                        Não pediu essa recuperação? Entre com a senha acima e troque por uma nova assim mesmo. A equipe do LichForge nunca pede a sua senha.
                      </div>
                    </div>
                
                    <div style="padding:16px 28px 22px; border-top:1px solid #232b32; color:#8d9aa4; font-size:13px; line-height:19px;">
                      <strong style="color:#cfc6b3;">LichForge</strong> &middot; e-mail automático, não precisa responder.
                    </div>
                  </div>
                  <!--[if mso]></td></tr></table><![endif]-->
                </div>
                """
        .replace("{username}", u)
        .replace("{password}", p);
    }

    private String buildWelcomeHtml(String username, int vipDays) {
        return """
                <!-- LichForge · e-mail de boas-vindas, enviado quando a conta é confirmada. Campos entre chaves: username, playUrl e siteUrl. -->
                <link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Alegreya+Sans:wght@500;700;800&amp;family=New+Rocker&amp;display=swap">
                <div lang="pt-BR" style="margin:0; padding:32px 12px; background-color:#0a0d11;">
                  <!--[if mso]><table role="presentation" width="600" align="center" cellpadding="0" cellspacing="0" border="0"><tr><td><![endif]-->
                  <div style="max-width:600px; margin:0 auto; background-color:#12171c; border:1px solid #05070a; font-family:'Alegreya Sans', 'Segoe UI', Arial, Helvetica, sans-serif;">

                    <div style="padding:26px 16px 22px; text-align:center; background-color:#0e1317; border-bottom:3px solid #b9420c;">
                      <a href="{siteUrl}" style="text-decoration:none;"><img src="https://www.lichforge.com.br/arte/logo-720.avif" width="296" height="104" alt="LichForge" style="display:inline-block; width:296px; height:104px; border:0; outline:none; color:#f1c768; font-family:Georgia, 'Times New Roman', serif; font-size:30px; font-weight:bold; line-height:104px;"></a>
                    </div>

                    <div style="padding:30px 28px 4px; color:#e9e1cf; font-size:17px; line-height:26px;">
                      <h1 style="margin:0 0 18px; font-family:'New Rocker', Georgia, 'Times New Roman', serif; font-size:31px; line-height:38px; font-weight:normal; color:#f1c768;">Sua conta está pronta!</h1>

                      <p style="margin:0 0 18px;">E-mail confirmado. A sua conta já existe no LichForge e você já pode entrar no jogo com este login:</p>

                      <!-- o login na plaqueta de aço, igual ao e-mail de confirmação -->
                      <div style="margin:0 0 22px; padding:3px; background-color:#05070a;">
                        <div style="padding:16px 14px 14px; text-align:center; background-color:#1c242a; border:1px solid #4a5761;">
                          <span style="font-family:'New Rocker', Georgia, 'Times New Roman', serif; font-size:30px; line-height:36px; font-weight:bold; letter-spacing:3px; text-transform:uppercase; color:#dceaf2;">{username}</span>
                        </div>
                      </div>

                      <p style="margin:0 0 22px;">A senha é a mesma que você escolheu no cadastro, e vale no navegador, no celular e no PC.</p>
{vipBonus}
                      <div style="margin:0 0 14px; text-align:center;">
                        <a href="{playUrl}" style="display:inline-block; padding:14px 34px 12px; background-color:#e0a645; border:1px solid #05070a; border-bottom:4px solid #a9691f; border-radius:3px; color:#2a1605; font-size:17px; line-height:22px; font-weight:bold; text-decoration:none;">Jogar agora</a>
                      </div>
                      <p style="margin:0 0 28px; text-align:center; font-size:15px; line-height:22px;">
                        Prefere instalar? <a href="{siteUrl}/download" style="color:#ffd48a; font-weight:bold;">Baixe o jogo para PC ou celular</a>.
                      </p>

                      <div style="margin:0 0 28px; padding:13px 16px; background-color:#10222d; border:1px solid #3f7f9e; color:#dcf2fb; font-size:15px; line-height:22px;">
                        Seus dados, personagens e dias de VIP ficam em <a href="{siteUrl}/conta" style="color:#ffffff; font-weight:bold;">Minha conta</a>. A equipe do LichForge nunca pede a sua senha.
                      </div>
                    </div>

                    <div style="padding:16px 28px 22px; border-top:1px solid #232b32; color:#8d9aa4; font-size:13px; line-height:19px;">
                      <strong style="color:#cfc6b3;">LichForge</strong> &middot; e-mail automático, não precisa responder.
                    </div>
                  </div>
                  <!--[if mso]></td></tr></table><![endif]-->
                </div>
                """
        .replace("{vipBonus}", vipDays > 0 ? welcomeVipHtml(vipDays) : "")
        .replace("{username}", escapeHtml(username))
        .replace("{playUrl}", escapeHtml(playUrl));
    }

    /** Faixa dourada do presente de boas-vindas, só quando a conta ganhou dias de VIP. */
    private static String welcomeVipHtml(int vipDays) {
        String dias = vipDays == 1 ? "1 dia" : vipDays + " dias";
        return """
                      <div style="margin:0 0 24px; padding:14px 16px; background-color:#2a1f0c; border:1px solid #a9691f; color:#ffe6a0; font-size:16px; line-height:23px; text-align:center;">
                        <strong style="color:#f1c768;">Presente de boas-vindas:</strong> sua conta já começa com <strong style="color:#ffffff;">%s de VIP</strong>, por nossa conta.
                      </div>
                """.formatted(dias);
    }

    private static String stripSlash(String url) {
        return url == null ? "" : url.replaceAll("/+$", "");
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
