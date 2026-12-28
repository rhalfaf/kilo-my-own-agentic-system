package pl.softr.editorial.review.api;

import pl.softr.editorial.persistence.entity.ArticleProjectStatus;
import pl.softr.editorial.persistence.entity.ReviewType;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ReviewRunResponse(
        UUID id,
        UUID articleProjectId,
        UUID draftVersionId,
        ReviewType reviewType,
        String status,
        Map<String, Object> report,
        boolean simulated,
        ArticleProjectStatus projectStatus,
        Instant createdAt) {
}
