package pl.softr.editorial.topic.api;

import java.util.List;

public record TopicProposalPageResponse(
        List<TopicProposalResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}
