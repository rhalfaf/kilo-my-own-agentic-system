package pl.softr.editorial.decision.api;

import pl.softr.editorial.decision.HumanDecision;
import pl.softr.editorial.persistence.entity.ArticleProjectStatus;

import java.time.Instant;
import java.util.UUID;

public record HumanDecisionResponse(
        UUID workflowEventId,
        UUID articleProjectId,
        UUID draftVersionId,
        HumanDecision decision,
        ArticleProjectStatus projectStatus,
        String actorName,
        String comment,
        Instant decidedAt) {
}
