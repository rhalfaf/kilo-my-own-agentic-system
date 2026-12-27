package pl.softr.editorial.topic.api;

import pl.softr.editorial.persistence.entity.TopicProposalStatus;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record TopicProposalResponse(
        UUID id,
        String topic,
        String rationale,
        String angle,
        List<Map<String, Object>> proposedSources,
        TopicProposalStatus status,
        boolean simulated,
        Instant createdAt) {
}
