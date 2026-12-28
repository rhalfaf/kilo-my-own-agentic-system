package pl.softr.editorial.persistence.repository;

import pl.softr.editorial.persistence.entity.ReviewRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReviewRunRepository extends JpaRepository<ReviewRun, UUID> {
    List<ReviewRun> findAllByArticleProjectIdAndDraftVersionIdOrderByCreatedAtDesc(
            UUID articleProjectId,
            UUID draftVersionId);

    List<ReviewRun> findAllByArticleProjectIdOrderByCreatedAtDesc(UUID articleProjectId);
}
