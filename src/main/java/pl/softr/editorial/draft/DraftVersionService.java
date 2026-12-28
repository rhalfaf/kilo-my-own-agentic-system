package pl.softr.editorial.draft;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.softr.editorial.draft.api.DraftVersionResponse;
import pl.softr.editorial.persistence.entity.ArticleProject;
import pl.softr.editorial.persistence.entity.ArticleProjectStatus;
import pl.softr.editorial.persistence.entity.DraftCreatorType;
import pl.softr.editorial.persistence.entity.DraftVersion;
import pl.softr.editorial.persistence.entity.TopicProposal;
import pl.softr.editorial.persistence.entity.TopicProposalStatus;
import pl.softr.editorial.persistence.entity.WorkflowEvent;
import pl.softr.editorial.persistence.repository.ArticleProjectRepository;
import pl.softr.editorial.persistence.repository.DraftVersionRepository;
import pl.softr.editorial.persistence.repository.TopicProposalRepository;
import pl.softr.editorial.persistence.repository.WorkflowEventRepository;

import java.util.UUID;

@Service
public class DraftVersionService {
    private final DraftAuthor draftAuthor;
    private final ArticleProjectRepository articleProjectRepository;
    private final TopicProposalRepository topicProposalRepository;
    private final DraftVersionRepository draftVersionRepository;
    private final WorkflowEventRepository workflowEventRepository;

    public DraftVersionService(
            DraftAuthor draftAuthor,
            ArticleProjectRepository articleProjectRepository,
            TopicProposalRepository topicProposalRepository,
            DraftVersionRepository draftVersionRepository,
            WorkflowEventRepository workflowEventRepository) {
        this.draftAuthor = draftAuthor;
        this.articleProjectRepository = articleProjectRepository;
        this.topicProposalRepository = topicProposalRepository;
        this.draftVersionRepository = draftVersionRepository;
        this.workflowEventRepository = workflowEventRepository;
    }

    @Transactional
    public DraftVersionResponse generateInitialDraft(UUID articleProjectId, String actorName) {
        ArticleProject project = articleProjectRepository.findByIdForUpdate(articleProjectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Article project not found"));
        if (project.getStatus() != ArticleProjectStatus.TOPIC_SELECTED
                || project.getCurrentDraftVersionId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "An initial draft can only be generated once");
        }

        TopicProposal proposal = topicProposalRepository.findById(project.getTopicProposalId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "The selected topic proposal no longer exists"));
        if (proposal.getStatus() != TopicProposalStatus.SELECTED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "The topic proposal has not been selected");
        }

        DraftContent content = draftAuthor.createDraft(proposal);
        DraftVersion draftVersion = new DraftVersion(
                UUID.randomUUID(),
                project.getId(),
                1,
                content.markdown(),
                DraftCreatorType.AGENT,
                content.simulated());
        draftVersion = draftVersionRepository.saveAndFlush(draftVersion);

        project.attachInitialDraftVersion(draftVersion.getId());
        workflowEventRepository.save(new WorkflowEvent(
                UUID.randomUUID(),
                proposal.getId(),
                project.getId(),
                draftVersion.getId(),
                actorName,
                "DRAFT_GENERATED",
                null));

        return new DraftVersionResponse(
                draftVersion.getId(),
                project.getId(),
                draftVersion.getVersionNumber(),
                draftVersion.getContentMarkdown(),
                draftVersion.getCreatorType(),
                draftVersion.isSimulated(),
                project.getStatus(),
                draftVersion.getCreatedAt());
    }
}
