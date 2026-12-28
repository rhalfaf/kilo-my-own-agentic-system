package pl.softr.editorial.draft.api;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.softr.editorial.draft.DraftVersionService;

import java.util.UUID;

@RestController
@RequestMapping("/api/article-projects/{articleProjectId}/draft-versions")
public class DraftVersionController {
    private final DraftVersionService draftVersionService;

    public DraftVersionController(DraftVersionService draftVersionService) {
        this.draftVersionService = draftVersionService;
    }

    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    public DraftVersionResponse generateInitialDraft(
            @PathVariable UUID articleProjectId,
            Authentication authentication) {
        return draftVersionService.generateInitialDraft(
                articleProjectId, authentication.getName());
    }
}
