package pl.softr.editorial.draft;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;
import pl.softr.editorial.draft.api.DraftVersionResponse;
import pl.softr.editorial.persistence.entity.ArticleProject;
import pl.softr.editorial.persistence.entity.ArticleProjectStatus;
import pl.softr.editorial.persistence.entity.DraftCreatorType;
import pl.softr.editorial.persistence.entity.DraftVersion;
import pl.softr.editorial.persistence.entity.WorkflowEvent;
import pl.softr.editorial.persistence.repository.ArticleProjectRepository;
import pl.softr.editorial.persistence.repository.DraftVersionRepository;
import pl.softr.editorial.persistence.repository.WorkflowEventRepository;

import java.util.UUID;

@Service
public class DraftRevisionService {
    private static final String CHANGES_REQUESTED = "CHANGES_REQUESTED";

    private final DraftAuthor draftAuthor;
    private final ArticleProjectRepository articleProjectRepository;
    private final DraftVersionRepository draftVersionRepository;
    private final WorkflowEventRepository workflowEventRepository;

    public DraftRevisionService(
            DraftAuthor draftAuthor,
            ArticleProjectRepository articleProjectRepository,
            DraftVersionRepository draftVersionRepository,
            WorkflowEventRepository workflowEventRepository) {
        this.draftAuthor = draftAuthor;
        this.articleProjectRepository = articleProjectRepository;
        this.draftVersionRepository = draftVersionRepository;
        this.workflowEventRepository = workflowEventRepository;
    }

    @Transactional
    public DraftVersionResponse reviseCurrentDraft(UUID articleProjectId, String actorName) {
        ArticleProject project = articleProjectRepository.findByIdForUpdate(articleProjectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Article project not found"));
        if (project.getStatus() != ArticleProjectStatus.CHANGES_REQUESTED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "The project has no pending change request");
        }

        UUID currentDraftVersionId = project.getCurrentDraftVersionId();
        if (currentDraftVersionId == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "The project does not have a current draft");
        }
        DraftVersion currentDraft = draftVersionRepository
                .findByIdAndArticleProjectId(currentDraftVersionId, project.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "The current draft version was not found"));
        WorkflowEvent feedbackEvent = workflowEventRepository
                .findFirstByArticleProjectIdAndDraftVersionIdAndActionOrderByCreatedAtDesc(
                        project.getId(), currentDraftVersionId, CHANGES_REQUESTED)
                .filter(event -> StringUtils.hasText(event.getComment()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "Human feedback for the current draft was not found"));

        int nextVersionNumber = draftVersionRepository
                .findAllByArticleProjectIdOrderByVersionNumberDesc(project.getId())
                .stream()
                .mapToInt(DraftVersion::getVersionNumber)
                .max()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "The project has no draft versions"))
                + 1;
        DraftContent revisedContent =
                draftAuthor.reviseDraft(currentDraft, feedbackEvent.getComment());
        DraftVersion revisedDraft = draftVersionRepository.saveAndFlush(new DraftVersion(
                UUID.randomUUID(),
                project.getId(),
                nextVersionNumber,
                revisedContent.markdown(),
                DraftCreatorType.AGENT,
                revisedContent.simulated()));

        project.attachRevisedDraftVersion(currentDraftVersionId, revisedDraft.getId());
        workflowEventRepository.save(new WorkflowEvent(
                UUID.randomUUID(),
                project.getTopicProposalId(),
                project.getId(),
                revisedDraft.getId(),
                actorName,
                "DRAFT_REVISED",
                null));

        return new DraftVersionResponse(
                revisedDraft.getId(),
                project.getId(),
                revisedDraft.getVersionNumber(),
                revisedDraft.getContentMarkdown(),
                revisedDraft.getCreatorType(),
                revisedDraft.isSimulated(),
                project.getStatus(),
                revisedDraft.getCreatedAt());
    }
}
