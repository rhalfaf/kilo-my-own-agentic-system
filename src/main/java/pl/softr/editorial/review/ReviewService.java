package pl.softr.editorial.review;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.softr.editorial.persistence.entity.ArticleProject;
import pl.softr.editorial.persistence.entity.ArticleProjectStatus;
import pl.softr.editorial.persistence.entity.DraftVersion;
import pl.softr.editorial.persistence.entity.ReviewRun;
import pl.softr.editorial.persistence.entity.ReviewType;
import pl.softr.editorial.persistence.entity.WorkflowEvent;
import pl.softr.editorial.persistence.repository.ArticleProjectRepository;
import pl.softr.editorial.persistence.repository.DraftVersionRepository;
import pl.softr.editorial.persistence.repository.ReviewRunRepository;
import pl.softr.editorial.persistence.repository.WorkflowEventRepository;
import pl.softr.editorial.review.api.ReviewRunResponse;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ReviewService {
    private static final String COMPLETED = "COMPLETED";

    private final Map<ReviewType, ReviewAgent> reviewAgents;
    private final ArticleProjectRepository articleProjectRepository;
    private final DraftVersionRepository draftVersionRepository;
    private final ReviewRunRepository reviewRunRepository;
    private final WorkflowEventRepository workflowEventRepository;

    public ReviewService(
            List<ReviewAgent> reviewAgents,
            ArticleProjectRepository articleProjectRepository,
            DraftVersionRepository draftVersionRepository,
            ReviewRunRepository reviewRunRepository,
            WorkflowEventRepository workflowEventRepository) {
        EnumMap<ReviewType, ReviewAgent> agentsByType = new EnumMap<>(ReviewType.class);
        for (ReviewAgent agent : reviewAgents) {
            if (agentsByType.putIfAbsent(agent.reviewType(), agent) != null) {
                throw new IllegalStateException(
                        "More than one review agent is registered for " + agent.reviewType());
            }
        }
        if (!agentsByType.keySet().containsAll(EnumSet.allOf(ReviewType.class))) {
            throw new IllegalStateException("A review agent must be registered for every review type");
        }
        this.reviewAgents = Map.copyOf(agentsByType);
        this.articleProjectRepository = articleProjectRepository;
        this.draftVersionRepository = draftVersionRepository;
        this.reviewRunRepository = reviewRunRepository;
        this.workflowEventRepository = workflowEventRepository;
    }

    @Transactional
    public ReviewRunResponse runReview(
            UUID articleProjectId,
            ReviewType reviewType,
            String actorName) {
        ArticleProject project = articleProjectRepository.findByIdForUpdate(articleProjectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Article project not found"));
        if (project.getStatus() != ArticleProjectStatus.DRAFT_READY
                && project.getStatus() != ArticleProjectStatus.IN_REVIEW) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "The project is not available for review");
        }

        UUID draftVersionId = project.getCurrentDraftVersionId();
        if (draftVersionId == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "The project does not have a current draft");
        }
        DraftVersion draftVersion = draftVersionRepository
                .findByIdAndArticleProjectId(draftVersionId, project.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "The current draft version was not found"));

        List<ReviewRun> existingRuns = reviewRunRepository
                .findAllByArticleProjectIdAndDraftVersionIdOrderByCreatedAtDesc(
                        project.getId(), draftVersionId);
        if (existingRuns.stream().anyMatch(run -> run.getReviewType() == reviewType)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This review type has already run for the current draft");
        }

        project.startReviewForCurrentDraft(draftVersionId);
        ReviewResult result = reviewAgents.get(reviewType).review(draftVersion);
        ReviewRun reviewRun = reviewRunRepository.saveAndFlush(new ReviewRun(
                UUID.randomUUID(),
                project.getId(),
                draftVersionId,
                reviewType,
                COMPLETED,
                result.report(),
                result.simulated()));
        workflowEventRepository.save(new WorkflowEvent(
                UUID.randomUUID(),
                project.getTopicProposalId(),
                project.getId(),
                draftVersionId,
                actorName,
                reviewCompletedAction(reviewType),
                null));

        List<ReviewRun> completedRuns = reviewRunRepository
                .findAllByArticleProjectIdAndDraftVersionIdOrderByCreatedAtDesc(
                        project.getId(), draftVersionId);
        if (hasAllCompletedReviewTypes(completedRuns)) {
            project.markAwaitingHumanReview(draftVersionId);
        }

        return toResponse(reviewRun, project.getStatus());
    }

    @Transactional(readOnly = true)
    public List<ReviewRunResponse> findReviews(UUID articleProjectId) {
        ArticleProject project = articleProjectRepository.findById(articleProjectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Article project not found"));
        return reviewRunRepository.findAllByArticleProjectIdOrderByCreatedAtDesc(articleProjectId)
                .stream()
                .map(reviewRun -> toResponse(reviewRun, project.getStatus()))
                .toList();
    }

    private static boolean hasAllCompletedReviewTypes(List<ReviewRun> reviewRuns) {
        Set<ReviewType> completedTypes = reviewRuns.stream()
                .filter(run -> COMPLETED.equals(run.getStatus()))
                .map(ReviewRun::getReviewType)
                .collect(Collectors.toSet());
        return completedTypes.containsAll(EnumSet.allOf(ReviewType.class));
    }

    private static String reviewCompletedAction(ReviewType reviewType) {
        return switch (reviewType) {
            case EDITORIAL -> "EDITORIAL_REVIEW_COMPLETED";
            case FACT_CHECK -> "FACT_CHECK_REVIEW_COMPLETED";
        };
    }

    private static ReviewRunResponse toResponse(
            ReviewRun reviewRun,
            ArticleProjectStatus projectStatus) {
        return new ReviewRunResponse(
                reviewRun.getId(),
                reviewRun.getArticleProjectId(),
                reviewRun.getDraftVersionId(),
                reviewRun.getReviewType(),
                reviewRun.getStatus(),
                reviewRun.getReport(),
                reviewRun.isSimulated(),
                projectStatus,
                reviewRun.getCreatedAt());
    }
}
