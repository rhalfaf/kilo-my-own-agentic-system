package pl.softr.editorial.topic.api;

import pl.softr.editorial.persistence.entity.ArticleProjectStatus;
import pl.softr.editorial.persistence.entity.TopicProposalStatus;

import java.util.UUID;

public record TopicSelectionResponse(
        UUID topicProposalId,
        TopicProposalStatus topicStatus,
        UUID articleProjectId,
        ArticleProjectStatus projectStatus) {
}
