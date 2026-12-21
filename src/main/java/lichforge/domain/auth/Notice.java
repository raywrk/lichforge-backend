package lichforge.domain.auth;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Notícia do site/launcher (tabela lf_noticias do banco auth; a antiga wb_noticias não é mais usada).
 * Sem Lombok de propósito: os getters/setters ficam explícitos.
 * A tabela é criada pelo SQL 01_auth_noticias.sql (rodar na mão).
 */
@Entity
@Table(name = "lf_noticias")
public class Notice {

    public static final String PUBLICADA = "PUBLICADA";
    public static final String RASCUNHO = "RASCUNHO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private String summary;

    @Column(columnDefinition = "TEXT")
    private String body;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    private String category;

    @Column(name = "image_path")
    private String imagePath;

    /** PUBLICADA ou RASCUNHO */
    @Column(name = "status")
    private String status;

    @Column(name = "author_account_id")
    private Long authorAccountId;

    @Column(name = "author_name")
    private String authorName;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /** Quando foi enviada ao Discord (null = ainda não foi). */
    @Column(name = "discord_sent_at")
    private LocalDateTime discordSentAt;

    public boolean isPublicada() {
        return status == null || PUBLICADA.equals(status);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getAuthorAccountId() { return authorAccountId; }
    public void setAuthorAccountId(Long authorAccountId) { this.authorAccountId = authorAccountId; }
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getDiscordSentAt() { return discordSentAt; }
    public void setDiscordSentAt(LocalDateTime discordSentAt) { this.discordSentAt = discordSentAt; }
}
