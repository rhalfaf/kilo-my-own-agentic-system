package pl.softr.editorial.decision;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;
import pl.softr.editorial.decision.api.HumanDecisionRequest;
import pl.softr.editorial.decision.api.HumanDecisionResponse;
import pl.softr.editorial.persistence.entity.ArticleProject;
import pl.softr.editorial.persistence.entity.ArticleProjectStatus;
import pl.softr.editorial.persistence.entity.ReviewRun;
import pl.softr.editorial.persistence.entity.ReviewType;
import pl.softr.editorial.persistence.entity.WorkflowEvent;
import pl.softr.editorial.persistence.repository.ArticleProjectRepository;
import pl.softr.editorial.persistence.repository.DraftVersionRepository;
import pl.softr.editorial.persistence.repository.ReviewRunRepository;
import pl.softr.editorial.persistence.repository.WorkflowEventRepository;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class HumanDecisionService {
    private static final String REVIEW_COMPLETED = "COMPLETED";

    private final ArticleProjectRepository articleProjectRepository;
    private final DraftVersionRepository draftVersionRepository;
    private final ReviewRunRepository reviewRunRepository;
    private final WorkflowEventRepository workflowEventRepository;

    public HumanDecisionService(
            ArticleProjectRepository articleProjectRepository,
            DraftVersionRepository draftVersionRepository,
            ReviewRunRepository reviewRunRepository,
            WorkflowEventRepository workflowEventRepository) {
        this.articleProjectRepository = articleProjectRepository;
        this.draftVersionRepository = draftVersionRepository;
        this.reviewRunRepository = reviewRunRepository;
        this.workflowEventRepository = workflowEventRepository;
    }

    @Transactional
    public HumanDecisionResponse decide(
            UUID articleProjectId,
            HumanDecisionRequest request,
            String actorName) {
        ArticleProject project = articleProjectRepository.findByIdForUpdate(articleProjectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Article project not found"));
        boolean awaitingHumanReview =
                project.getStatus() == ArticleProjectStatus.AWAITING_HUMAN_REVIEW;
        boolean resumingApprovedArticle = project.getStatus() == ArticleProjectStatus.APPROVED
                && request.decision() == HumanDecision.REQUEST_CHANGES;
        if (!awaitingHumanReview && !resumingApprovedArticle) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A decision requires a project awaiting human review; "
                            + "only a change request can resume an approved article");
        }

        UUID currentDraftVersionId = project.getCurrentDraftVersionId();
        if (currentDraftVersionId == null
                || !currentDraftVersionId.equals(request.draftVersionId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "The decision must target the current draft version");
        }
        if (draftVersionRepository
                .findByIdAndArticleProjectId(currentDraftVersionId, project.getId())
                .isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "The current draft version was not found");
        }
        ensureRequiredReviewsCompleted(project.getId(), currentDraftVersionId);
        if (request.decision() == HumanDecision.REQUEST_CHANGES
                && !StringUtils.hasText(request.comment())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "A comment is required when requesting changes");
        }

        switch (request.decision()) {
            case APPROVE -> project.approveCurrentDraft(currentDraftVersionId);
            case REJECT -> project.rejectCurrentDraft(currentDraftVersionId);
            case REQUEST_CHANGES -> project.requestChangesForCurrentDraft(currentDraftVersionId);
        }
        WorkflowEvent event = workflowEventRepository.saveAndFlush(new WorkflowEvent(
                UUID.randomUUID(),
                project.getTopicProposalId(),
                project.getId(),
                currentDraftVersionId,
                actorName,
                eventAction(request.decision()),
                request.comment()));

        return new HumanDecisionResponse(
                event.getId(),
                project.getId(),
                currentDraftVersionId,
                request.decision(),
                project.getStatus(),
                event.getActorName(),
                event.getComment(),
                event.getCreatedAt());
    }

    private void ensureRequiredReviewsCompleted(UUID articleProjectId, UUID draftVersionId) {
        List<ReviewRun> reviewRuns = reviewRunRepository
                .findAllByArticleProjectIdAndDraftVersionIdOrderByCreatedAtDesc(
                        articleProjectId, draftVersionId);
        Set<ReviewType> completedTypes = reviewRuns.stream()
                .filter(run -> REVIEW_COMPLETED.equals(run.getStatus()))
                .map(ReviewRun::getReviewType)
                .collect(Collectors.toSet());
        if (!completedTypes.containsAll(EnumSet.allOf(ReviewType.class))) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Both completed reviews are required for the current draft version");
        }
    }

    private static String eventAction(HumanDecision decision) {
        return switch (decision) {
            case APPROVE -> "ARTICLE_APPROVED";
            case REJECT -> "ARTICLE_REJECTED";
            case REQUEST_CHANGES -> "CHANGES_REQUESTED";
        };
    }
}
