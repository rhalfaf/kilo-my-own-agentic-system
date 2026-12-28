package pl.softr.editorial.project.api;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.softr.editorial.persistence.entity.ArticleProjectStatus;
import pl.softr.editorial.project.ArticleProjectQueryService;

import java.util.UUID;

@RestController
@RequestMapping("/api/article-projects")
public class ArticleProjectController {
    private final ArticleProjectQueryService articleProjectQueryService;

    public ArticleProjectController(ArticleProjectQueryService articleProjectQueryService) {
        this.articleProjectQueryService = articleProjectQueryService;
    }

    @GetMapping
    public ArticleProjectPageResponse listProjects(
            @RequestParam(required = false) ArticleProjectStatus status,
            @PageableDefault(size = 20, sort = "updatedAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return articleProjectQueryService.findProjects(status, pageable);
    }

    @GetMapping("/{articleProjectId}")
    public ArticleProjectDetailResponse getProject(@PathVariable UUID articleProjectId) {
        return articleProjectQueryService.findProject(articleProjectId);
    }
}
