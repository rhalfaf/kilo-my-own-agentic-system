package pl.softr.editorial.draft.api;

import pl.softr.editorial.persistence.entity.ArticleProjectStatus;
import pl.softr.editorial.persistence.entity.DraftCreatorType;

import java.time.Instant;
import java.util.UUID;

public record DraftVersionResponse(
        UUID id,
        UUID articleProjectId,
        int versionNumber,
        String contentMarkdown,
        DraftCreatorType creatorType,
        boolean simulated,
        ArticleProjectStatus projectStatus,
        Instant createdAt) {
}
