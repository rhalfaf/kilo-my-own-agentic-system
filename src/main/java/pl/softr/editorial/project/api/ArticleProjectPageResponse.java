package pl.softr.editorial.project.api;

import java.util.List;

public record ArticleProjectPageResponse(
        List<ArticleProjectSummaryResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}
