package pl.softr.editorial.project.api;

import pl.softr.editorial.persistence.entity.ArticleProjectStatus;

import java.time.Instant;
import java.util.UUID;

public record ArticleProjectSummaryResponse(
        UUID id,
        UUID topicProposalId,
        String topic,
        ArticleProjectStatus status,
        UUID currentDraftVersionId,
        Instant createdAt,
        Instant updatedAt) {
}
