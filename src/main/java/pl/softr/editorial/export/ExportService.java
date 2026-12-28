package pl.softr.editorial.export;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.softr.editorial.persistence.entity.ArticleProject;
import pl.softr.editorial.persistence.entity.ArticleProjectStatus;
import pl.softr.editorial.persistence.entity.DraftVersion;
import pl.softr.editorial.persistence.entity.WorkflowEvent;
import pl.softr.editorial.persistence.repository.ArticleProjectRepository;
import pl.softr.editorial.persistence.repository.DraftVersionRepository;
import pl.softr.editorial.persistence.repository.WorkflowEventRepository;

import java.util.UUID;

@Service
public class ExportService {
    private final ArticleProjectRepository articleProjectRepository;
    private final DraftVersionRepository draftVersionRepository;
    private final WorkflowEventRepository workflowEventRepository;

    public ExportService(
            ArticleProjectRepository articleProjectRepository,
            DraftVersionRepository draftVersionRepository,
            WorkflowEventRepository workflowEventRepository) {
        this.articleProjectRepository = articleProjectRepository;
        this.draftVersionRepository = draftVersionRepository;
        this.workflowEventRepository = workflowEventRepository;
    }

    @Transactional
    public ExportedDraft exportApprovedDraft(UUID articleProjectId, String actorName) {
        ArticleProject project = articleProjectRepository.findByIdForUpdate(articleProjectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Article project not found"));
        if (project.getStatus() != ArticleProjectStatus.APPROVED
                || project.getCurrentDraftVersionId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Only an approved article can be exported");
        }
        DraftVersion draftVersion = draftVersionRepository
                .findByIdAndArticleProjectId(project.getCurrentDraftVersionId(), project.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "The approved draft version was not found"));

        workflowEventRepository.save(new WorkflowEvent(
                UUID.randomUUID(),
                project.getTopicProposalId(),
                project.getId(),
                draftVersion.getId(),
                actorName,
                "ARTICLE_EXPORTED",
                null));

        return new ExportedDraft(
                "article-" + project.getId() + "-v" + draftVersion.getVersionNumber() + ".md",
                draftVersion.getContentMarkdown());
    }
}
