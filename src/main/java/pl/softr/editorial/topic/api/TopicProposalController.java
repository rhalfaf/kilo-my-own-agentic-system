package pl.softr.editorial.topic.api;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.softr.editorial.persistence.entity.TopicProposalStatus;
import pl.softr.editorial.topic.TopicProposalService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class TopicProposalController {
    private final TopicProposalService topicProposalService;

    public TopicProposalController(TopicProposalService topicProposalService) {
        this.topicProposalService = topicProposalService;
    }

    @GetMapping("/csrf")
    public CsrfTokenResponse csrfToken(CsrfToken csrfToken) {
        return new CsrfTokenResponse(csrfToken.getToken(), csrfToken.getHeaderName());
    }

    @PostMapping("/topic-proposals/generate")
    @ResponseStatus(HttpStatus.CREATED)
    public List<TopicProposalResponse> generateProposals() {
        return topicProposalService.generateProposals();
    }

    @GetMapping("/topic-proposals")
    public TopicProposalPageResponse listProposals(
            @RequestParam(required = false) TopicProposalStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        Page<TopicProposalResponse> proposals =
                topicProposalService.findProposals(status, pageable);
        return new TopicProposalPageResponse(
                proposals.getContent(),
                proposals.getNumber(),
                proposals.getSize(),
                proposals.getTotalElements(),
                proposals.getTotalPages());
    }

    @PostMapping("/topic-proposals/{proposalId}/select")
    @ResponseStatus(HttpStatus.CREATED)
    public TopicSelectionResponse selectProposal(
            @PathVariable UUID proposalId,
            Authentication authentication) {
        return topicProposalService.selectProposal(proposalId, authentication.getName());
    }

    @PostMapping("/topic-proposals/{proposalId}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rejectProposal(
            @PathVariable UUID proposalId,
            @Valid @RequestBody RejectTopicProposalRequest request,
            Authentication authentication) {
        topicProposalService.rejectProposal(
                proposalId, authentication.getName(), request.comment());
    }
}
