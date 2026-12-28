package pl.softr.editorial.persistence.repository;

import jakarta.persistence.LockModeType;
import pl.softr.editorial.persistence.entity.ArticleProject;
import pl.softr.editorial.persistence.entity.ArticleProjectStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ArticleProjectRepository extends JpaRepository<ArticleProject, UUID> {
    Page<ArticleProject> findAllByStatus(ArticleProjectStatus status, Pageable pageable);

    Optional<ArticleProject> findByTopicProposalId(UUID topicProposalId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select project from ArticleProject project where project.id = :projectId")
    Optional<ArticleProject> findByIdForUpdate(@Param("projectId") UUID projectId);
}
