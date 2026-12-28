package pl.softr.editorial.project.api;

import pl.softr.editorial.persistence.entity.ArticleProjectStatus;
import pl.softr.editorial.review.api.ReviewRunResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ArticleProjectDetailResponse(
        UUID id,
        UUID topicProposalId,
        String topic,
        ArticleProjectStatus status,
        UUID currentDraftVersionId,
        Instant createdAt,
        Instant updatedAt,
        List<DraftVersionSummaryResponse> draftVersions,
        List<ReviewRunResponse> reviews,
        List<WorkflowEventResponse> workflowEvents) {
}
