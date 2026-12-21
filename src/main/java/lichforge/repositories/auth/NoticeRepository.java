package lichforge.repositories.auth;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import lichforge.domain.auth.Notice;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NoticeRepository extends JpaRepository<Notice, Long> {
    List<Notice> findAllByOrderByPublishedAtDesc();

    /** Só as publicadas e já liberadas (data de publicação no passado). Linhas antigas sem status contam como publicadas. */
    @Query("SELECT n FROM Notice n WHERE (n.status IS NULL OR n.status = 'PUBLICADA') AND n.publishedAt <= :agora ORDER BY n.publishedAt DESC")
    List<Notice> findPublicadas(@Param("agora") LocalDateTime agora, Pageable pageable);

    List<Notice> findAllByOrderByIdDesc();
}
