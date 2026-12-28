package pl.softr.editorial.decision.api;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.softr.editorial.decision.HumanDecisionService;

import java.util.UUID;

@RestController
@RequestMapping("/api/article-projects/{articleProjectId}/decisions")
public class HumanDecisionController {
    private final HumanDecisionService humanDecisionService;

    public HumanDecisionController(HumanDecisionService humanDecisionService) {
        this.humanDecisionService = humanDecisionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HumanDecisionResponse decide(
            @PathVariable UUID articleProjectId,
            @Valid @RequestBody HumanDecisionRequest request,
            Authentication authentication) {
        return humanDecisionService.decide(
                articleProjectId, request, authentication.getName());
    }
}
