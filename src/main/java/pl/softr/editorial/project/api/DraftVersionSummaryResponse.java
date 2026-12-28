package pl.softr.editorial.project.api;

import pl.softr.editorial.persistence.entity.DraftCreatorType;

import java.time.Instant;
import java.util.UUID;

public record DraftVersionSummaryResponse(
        UUID id,
        int versionNumber,
        DraftCreatorType creatorType,
        boolean simulated,
        Instant createdAt) {
}
