package pl.softr.editorial.draft.api;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.softr.editorial.draft.DraftRevisionService;
import pl.softr.editorial.draft.DraftVersionService;
import pl.softr.editorial.project.ArticleProjectQueryService;

import java.util.UUID;

@RestController
@RequestMapping("/api/article-projects/{articleProjectId}/draft-versions")
public class DraftVersionController {
    private final DraftVersionService draftVersionService;
    private final DraftRevisionService draftRevisionService;
    private final ArticleProjectQueryService articleProjectQueryService;

    public DraftVersionController(
            DraftVersionService draftVersionService,
            DraftRevisionService draftRevisionService,
            ArticleProjectQueryService articleProjectQueryService) {
        this.draftVersionService = draftVersionService;
        this.draftRevisionService = draftRevisionService;
        this.articleProjectQueryService = articleProjectQueryService;
    }

    @GetMapping("/{draftVersionId}")
    public DraftVersionResponse getDraftVersion(
            @PathVariable UUID articleProjectId,
            @PathVariable UUID draftVersionId) {
        return articleProjectQueryService.findDraftVersion(articleProjectId, draftVersionId);
    }

    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    public DraftVersionResponse generateInitialDraft(
            @PathVariable UUID articleProjectId,
            Authentication authentication) {
        return draftVersionService.generateInitialDraft(
                articleProjectId, authentication.getName());
    }

    @PostMapping("/revise")
    @ResponseStatus(HttpStatus.CREATED)
    public DraftVersionResponse reviseCurrentDraft(
            @PathVariable UUID articleProjectId,
            Authentication authentication) {
        return draftRevisionService.reviseCurrentDraft(
                articleProjectId, authentication.getName());
    }
}
