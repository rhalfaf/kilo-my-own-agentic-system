package pl.softr.editorial.project.api;

import java.time.Instant;
import java.util.UUID;

public record WorkflowEventResponse(
        UUID id,
        UUID topicProposalId,
        UUID articleProjectId,
        UUID draftVersionId,
        String actorName,
        String action,
        String comment,
        Instant createdAt) {
}
