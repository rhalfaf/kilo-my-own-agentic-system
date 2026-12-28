package pl.softr.editorial.persistence.repository;

import pl.softr.editorial.persistence.entity.WorkflowEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkflowEventRepository extends JpaRepository<WorkflowEvent, UUID> {
    List<WorkflowEvent> findAllByArticleProjectIdOrderByCreatedAtDesc(UUID articleProjectId);

    List<WorkflowEvent> findAllByTopicProposalIdOrderByCreatedAtDesc(UUID topicProposalId);

    Optional<WorkflowEvent>
            findFirstByArticleProjectIdAndDraftVersionIdAndActionOrderByCreatedAtDesc(
                    UUID articleProjectId,
                    UUID draftVersionId,
                    String action);
}
