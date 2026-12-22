package lichforge.services.news;

import lichforge.domain.auth.Account;
import lichforge.domain.auth.Notice;
import lichforge.repositories.auth.NoticeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Regras das notícias: público (site/launcher) e painel dos GMs. */
@Service
public class NoticiasService {

    public static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");
    private static final long MAX_IMAGEM = 5L * 1024 * 1024;

    private final NoticeRepository repo;
    private final R2Storage r2;
    private final DiscordNoticias discord;
    private final String siteUrl;
    private final String apiUrl;

    public NoticiasService(NoticeRepository repo, R2Storage r2, DiscordNoticias discord,
                           @Value("${noticias.site-url:https://www.lichforge.com.br}") String siteUrl,
                           @Value("${noticias.api-url:https://api.lichforge.com.br}") String apiUrl) {
        this.repo = repo;
        this.r2 = r2;
        this.discord = discord;
        this.siteUrl = siteUrl.replaceAll("/+$", "");
        this.apiUrl = apiUrl.replaceAll("/+$", "");
    }

    public static LocalDateTime agora() {
        return LocalDateTime.now(BRASILIA);
    }

    // ------------------------------------------------------------------ público

    public List<Notice> publicadas(int limite) {
        int n = Math.max(1, Math.min(limite, 50));
        return repo.findPublicadas(agora(), PageRequest.of(0, n));
    }

    /**
     * Notas de atualização do launcher: as notícias publicadas da categoria "Atualização",
     * no formato que o launcher lê ("## Título | AAAA-MM-DD" e o texto em markdown embaixo).
     */
    public String notasDeAtualizacao() {
        StringBuilder md = new StringBuilder("# Notas de atualização\n\n");
        for (Notice n : repo.findPublicadas(agora(), PageRequest.of(0, 50))) {
            if (!ehAtualizacao(n.getCategory())) continue;
            String titulo = n.getTitle() == null ? "Atualização" : n.getTitle().replace('|', '/').replace('\n', ' ').trim();
            md.append("## ").append(titulo);
            if (n.getPublishedAt() != null) md.append(" | ").append(n.getPublishedAt().toLocalDate());
            md.append("\n\n");
            if (n.getSummary() != null && !n.getSummary().isBlank()) md.append(n.getSummary().trim()).append("\n\n");
            if (n.getBody() != null && !n.getBody().isBlank()) {
                // "#"/"##" dentro do texto viram "###" para não quebrar a separação das notas.
                md.append(n.getBody().replace("\r", "").replaceAll("(?m)^#{1,2}[ \t]+", "### ").trim()).append("\n\n");
            }
            md.append("[Ver no site](").append(linkSite(n)).append(")\n\n");
        }
        return md.toString();
    }

    private static boolean ehAtualizacao(String categoria) {
        if (categoria == null) return false;
        String c = java.text.Normalizer.normalize(categoria, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(java.util.Locale.ROOT).trim();
        return c.startsWith("atualiza") || c.equals("patch") || c.startsWith("notas");
    }

    public Optional<Notice> publicada(long id) {
        return repo.findById(id).filter(n -> n.isPublicada() && n.getPublishedAt() != null && !n.getPublishedAt().isAfter(agora()));
    }

    public String linkSite(Notice n) {
        return siteUrl + "/noticias?id=" + n.getId();
    }

    /** Link que mostra foto e título no WhatsApp/Discord (página com Open Graph) e leva para o site. */
    public String linkCompartilhar(Notice n) {
        return apiUrl + "/site/wotlk/noticias/" + n.getId() + "/compartilhar";
    }

    public String siteUrl() {
        return siteUrl;
    }

    public static String iso(LocalDateTime t) {
        return t == null ? null : t.atZone(BRASILIA).toOffsetDateTime().toString();
    }

    public Map<String, Object> publico(Notice n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("title", n.getTitle());
        m.put("summary", n.getSummary());
        m.put("body", n.getBody());
        m.put("category", n.getCategory());
        m.put("imageUrl", n.getImagePath());
        m.put("publishedAt", iso(n.getPublishedAt()));
        m.put("url", linkSite(n));
        m.put("shareUrl", linkCompartilhar(n));
        return m;
    }

    public Map<String, Object> admin(Notice n) {
        Map<String, Object> m = publico(n);
        m.put("status", n.isPublicada() ? Notice.PUBLICADA : Notice.RASCUNHO);
        m.put("authorName", n.getAuthorName());
        m.put("updatedAt", iso(n.getUpdatedAt()));
        m.put("discordSentAt", iso(n.getDiscordSentAt()));
        String texto = textoWhatsApp(n);
        m.put("whatsappText", texto);
        m.put("whatsappUrl", "https://wa.me/?text=" + URLEncoder.encode(texto, StandardCharsets.UTF_8).replace("+", "%20"));
        return m;
    }

    public String textoWhatsApp(Notice n) {
        StringBuilder sb = new StringBuilder();
        sb.append("⚔️ *").append(n.getTitle()).append("*");
        if (n.getSummary() != null && !n.getSummary().isBlank()) sb.append("\n\n").append(n.getSummary().trim());
        sb.append("\n\n👉 ").append(linkCompartilhar(n));
        return sb.toString();
    }

    // ------------------------------------------------------------------ painel (GM 2+)

    public List<Notice> todas() {
        return repo.findAllByOrderByIdDesc();
    }

    public record Pedido(String title, String summary, String body, String category, String imageUrl,
                         String status, String publishedAt, Boolean enviarDiscord) {}

    public Notice criar(Pedido p, Account autor) {
        Notice n = new Notice();
        aplicar(n, p);
        n.setAuthorAccountId(autor.getId());
        n.setAuthorName(autor.getUsername());
        n.setUpdatedAt(agora());
        n = repo.save(n);
        talvezDiscord(n, p);
        return n;
    }

    public Notice atualizar(long id, Pedido p, Account autor) {
        Notice n = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Notícia não encontrada"));
        String imagemAntiga = n.getImagePath();
        aplicar(n, p);
        n.setUpdatedAt(agora());
        if (n.getAuthorName() == null) {
            n.setAuthorAccountId(autor.getId());
            n.setAuthorName(autor.getUsername());
        }
        n = repo.save(n);
        if (imagemAntiga != null && !imagemAntiga.equals(n.getImagePath())) apagarImagem(imagemAntiga);
        talvezDiscord(n, p);
        return n;
    }

    public void apagar(long id) {
        repo.findById(id).ifPresent(n -> {
            repo.delete(n);
            apagarImagem(n.getImagePath());
        });
    }

    public boolean reenviarDiscord(long id) {
        Notice n = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Notícia não encontrada"));
        if (!n.isPublicada()) throw new IllegalArgumentException("Publique a notícia antes de enviar ao Discord");
        boolean ok = discord.enviar(n, linkCompartilhar(n));
        if (ok) {
            n.setDiscordSentAt(agora());
            repo.save(n);
        }
        return ok;
    }

    public boolean discordConfigurado() {
        return discord.configurado();
    }

    public boolean r2Configurado() {
        return r2.configurado();
    }

    /** Envia a foto ao R2 e devolve a URL pública. Aceita JPG, PNG, WEBP e GIF de até 5 MB. */
    public String enviarImagem(MultipartFile arquivo) throws Exception {
        if (arquivo == null || arquivo.isEmpty()) throw new IllegalArgumentException("Escolha uma imagem");
        if (arquivo.getSize() > MAX_IMAGEM) throw new IllegalArgumentException("A imagem passa de 5 MB");
        byte[] b = arquivo.getBytes();
        String[] tipo = tipoImagem(b);
        if (tipo == null) throw new IllegalArgumentException("Formato não aceito: use JPG, PNG, WEBP ou GIF");
        String chave = "noticias/" + agora().format(DateTimeFormatter.ofPattern("yyyy/MM")) + "/"
                + UUID.randomUUID().toString().replace("-", "") + "." + tipo[0];
        r2.enviar(chave, b, tipo[1]);
        return r2.urlPublica(chave);
    }

    // ------------------------------------------------------------------ internos

    private void aplicar(Notice n, Pedido p) {
        String titulo = limpar(p.title());
        if (titulo == null) throw new IllegalArgumentException("Informe o título");
        if (titulo.length() > 150) throw new IllegalArgumentException("Título muito longo (máx. 150)");
        String resumo = limpar(p.summary());
        if (resumo != null && resumo.length() > 400) throw new IllegalArgumentException("Resumo muito longo (máx. 400)");
        String corpo = p.body() == null ? null : p.body().strip();
        if (corpo != null && corpo.length() > 20000) throw new IllegalArgumentException("Texto muito longo (máx. 20.000)");
        if ((corpo == null || corpo.isEmpty()) && resumo == null) throw new IllegalArgumentException("Escreva o resumo ou o texto");
        String categoria = limpar(p.category());
        if (categoria != null && categoria.length() > 40) throw new IllegalArgumentException("Categoria muito longa (máx. 40)");
        String imagem = limpar(p.imageUrl());
        if (imagem != null && (!imagem.startsWith("https://") || imagem.length() > 500)) throw new IllegalArgumentException("Imagem inválida");
        String status = Notice.RASCUNHO.equalsIgnoreCase(p.status()) ? Notice.RASCUNHO : Notice.PUBLICADA;

        LocalDateTime data = n.getPublishedAt();
        if (p.publishedAt() != null && !p.publishedAt().isBlank()) {
            try {
                data = LocalDateTime.parse(p.publishedAt().trim().replace(' ', 'T'));
            } catch (Exception e) {
                throw new IllegalArgumentException("Data inválida");
            }
        }
        // ao publicar um rascunho sem data, a data é agora
        if (data == null || (Notice.PUBLICADA.equals(status) && !n.isPublicada() && (p.publishedAt() == null || p.publishedAt().isBlank()))) {
            data = agora().withNano(0);
        }

        n.setTitle(titulo);
        n.setSummary(resumo);
        n.setBody(corpo == null || corpo.isEmpty() ? null : corpo);
        n.setCategory(categoria == null ? "Notícias" : categoria);
        n.setImagePath(imagem);
        n.setStatus(status);
        n.setPublishedAt(data);
    }

    private void talvezDiscord(Notice n, Pedido p) {
        boolean querDiscord = p.enviarDiscord() == null || p.enviarDiscord();
        if (querDiscord && n.isPublicada() && n.getDiscordSentAt() == null
                && n.getPublishedAt() != null && !n.getPublishedAt().isAfter(agora())) {
            if (discord.enviar(n, linkCompartilhar(n))) {
                n.setDiscordSentAt(agora());
                repo.save(n);
            }
        }
    }

    private void apagarImagem(String url) {
        String chave = r2.chaveDaUrl(url);
        if (chave != null && chave.startsWith("noticias/")) r2.apagar(chave);
    }

    private static String limpar(String s) {
        if (s == null) return null;
        String t = s.strip();
        return t.isEmpty() ? null : t;
    }

    /** {extensão, content-type} pelo começo do arquivo, ou null se não for imagem aceita. */
    private static String[] tipoImagem(byte[] b) {
        if (b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return new String[]{"jpg", "image/jpeg"};
        if (b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return new String[]{"png", "image/png"};
        if (b.length > 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return new String[]{"webp", "image/webp"};
        if (b.length > 6 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8') return new String[]{"gif", "image/gif"};
        return null;
    }
}
