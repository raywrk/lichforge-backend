package wrathbrasil.domain.auth;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "wb_noticias")
@Data
public class Notice {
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

    private String url;

    @Column(name = "tags_display")
    private String tagsDisplay;
}