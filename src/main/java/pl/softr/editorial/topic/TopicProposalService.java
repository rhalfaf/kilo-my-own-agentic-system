package pl.softr.editorial.topic;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.softr.editorial.persistence.entity.ArticleProject;
import pl.softr.editorial.persistence.entity.ArticleProjectStatus;
import pl.softr.editorial.persistence.entity.TopicProposal;
import pl.softr.editorial.persistence.entity.TopicProposalStatus;
import pl.softr.editorial.persistence.entity.WorkflowEvent;
import pl.softr.editorial.persistence.repository.ArticleProjectRepository;
import pl.softr.editorial.persistence.repository.TopicProposalRepository;
import pl.softr.editorial.persistence.repository.WorkflowEventRepository;
import pl.softr.editorial.topic.api.TopicProposalResponse;
import pl.softr.editorial.topic.api.TopicSelectionResponse;

import java.util.List;
import java.util.UUID;

@Service
public class TopicProposalService {
    private final TopicProposalGenerator generator;
    private final TopicProposalRepository topicProposalRepository;
    private final ArticleProjectRepository articleProjectRepository;
    private final WorkflowEventRepository workflowEventRepository;

    public TopicProposalService(
            TopicProposalGenerator generator,
            TopicProposalRepository topicProposalRepository,
            ArticleProjectRepository articleProjectRepository,
            WorkflowEventRepository workflowEventRepository) {
        this.generator = generator;
        this.topicProposalRepository = topicProposalRepository;
        this.articleProjectRepository = articleProjectRepository;
        this.workflowEventRepository = workflowEventRepository;
    }

    @Transactional
    public List<TopicProposalResponse> generateProposals() {
        List<TopicProposal> proposals = generator.generate().stream()
                .filter(suggestion -> !topicProposalRepository.existsByTopic(suggestion.topic()))
                .map(suggestion -> new TopicProposal(
                        UUID.randomUUID(),
                        suggestion.topic(),
                        suggestion.rationale(),
                        suggestion.angle(),
                        suggestion.proposedSources(),
                        TopicProposalStatus.PROPOSED,
                        true))
                .toList();

        return topicProposalRepository.saveAll(proposals).stream()
                .map(TopicProposalService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<TopicProposalResponse> findProposals(
            TopicProposalStatus status,
            Pageable pageable) {
        Page<TopicProposal> proposals = status == null
                ? topicProposalRepository.findAll(pageable)
                : topicProposalRepository.findAllByStatus(status, pageable);
        return proposals.map(TopicProposalService::toResponse);
    }

    @Transactional
    public TopicSelectionResponse selectProposal(UUID proposalId, String actorName) {
        TopicProposal proposal = findProposal(proposalId);
        requireProposed(proposal);
        proposal.markSelected();

        ArticleProject project = new ArticleProject(
                UUID.randomUUID(),
                proposal.getId(),
                ArticleProjectStatus.TOPIC_SELECTED,
                null);
        articleProjectRepository.save(project);
        workflowEventRepository.save(new WorkflowEvent(
                UUID.randomUUID(),
                proposal.getId(),
                project.getId(),
                null,
                actorName,
                "TOPIC_SELECTED",
                null));

        return new TopicSelectionResponse(
                proposal.getId(),
                proposal.getStatus(),
                project.getId(),
                project.getStatus());
    }

    @Transactional
    public void rejectProposal(UUID proposalId, String actorName, String comment) {
        TopicProposal proposal = findProposal(proposalId);
        requireProposed(proposal);
        proposal.markRejected();
        workflowEventRepository.save(new WorkflowEvent(
                UUID.randomUUID(),
                proposal.getId(),
                null,
                null,
                actorName,
                "TOPIC_REJECTED",
                comment));
    }

    private TopicProposal findProposal(UUID proposalId) {
        return topicProposalRepository.findByIdForUpdate(proposalId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Topic proposal not found"));
    }

    private void requireProposed(TopicProposal proposal) {
        if (proposal.getStatus() != TopicProposalStatus.PROPOSED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Only a proposed topic can be selected or rejected");
        }
    }

    private static TopicProposalResponse toResponse(TopicProposal proposal) {
        return new TopicProposalResponse(
                proposal.getId(),
                proposal.getTopic(),
                proposal.getRationale(),
                proposal.getAngle(),
                proposal.getProposedSources(),
                proposal.getStatus(),
                proposal.isSimulated(),
                proposal.getCreatedAt());
    }
}
