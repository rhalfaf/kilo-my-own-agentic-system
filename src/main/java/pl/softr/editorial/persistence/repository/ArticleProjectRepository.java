package pl.softr.editorial.persistence.repository;

import pl.softr.editorial.persistence.entity.ArticleProject;
import pl.softr.editorial.persistence.entity.ArticleProjectStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ArticleProjectRepository extends JpaRepository<ArticleProject, UUID> {
    Page<ArticleProject> findAllByStatus(ArticleProjectStatus status, Pageable pageable);

    Optional<ArticleProject> findByTopicProposalId(UUID topicProposalId);
}
