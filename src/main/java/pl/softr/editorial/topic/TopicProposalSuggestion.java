package pl.softr.editorial.topic;

import java.util.List;
import java.util.Map;

public record TopicProposalSuggestion(
        String topic,
        String rationale,
        String angle,
        List<Map<String, Object>> proposedSources) {
}
