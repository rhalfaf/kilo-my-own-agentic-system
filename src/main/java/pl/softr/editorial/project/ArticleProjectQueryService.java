package pl.softr.editorial.project;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.softr.editorial.draft.api.DraftVersionResponse;
import pl.softr.editorial.persistence.entity.ArticleProject;
import pl.softr.editorial.persistence.entity.ArticleProjectStatus;
import pl.softr.editorial.persistence.entity.DraftVersion;
import pl.softr.editorial.persistence.entity.TopicProposal;
import pl.softr.editorial.persistence.entity.WorkflowEvent;
import pl.softr.editorial.persistence.repository.ArticleProjectRepository;
import pl.softr.editorial.persistence.repository.DraftVersionRepository;
import pl.softr.editorial.persistence.repository.TopicProposalRepository;
import pl.softr.editorial.persistence.repository.WorkflowEventRepository;
import pl.softr.editorial.project.api.ArticleProjectDetailResponse;
import pl.softr.editorial.project.api.ArticleProjectPageResponse;
import pl.softr.editorial.project.api.ArticleProjectSummaryResponse;
import pl.softr.editorial.project.api.DraftVersionSummaryResponse;
import pl.softr.editorial.project.api.WorkflowEventResponse;
import pl.softr.editorial.review.ReviewService;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ArticleProjectQueryService {
    private final ArticleProjectRepository articleProjectRepository;
    private final TopicProposalRepository topicProposalRepository;
    private final DraftVersionRepository draftVersionRepository;
    private final WorkflowEventRepository workflowEventRepository;
    private final ReviewService reviewService;

    public ArticleProjectQueryService(
            ArticleProjectRepository articleProjectRepository,
            TopicProposalRepository topicProposalRepository,
            DraftVersionRepository draftVersionRepository,
            WorkflowEventRepository workflowEventRepository,
            ReviewService reviewService) {
        this.articleProjectRepository = articleProjectRepository;
        this.topicProposalRepository = topicProposalRepository;
        this.draftVersionRepository = draftVersionRepository;
        this.workflowEventRepository = workflowEventRepository;
        this.reviewService = reviewService;
    }

    @Transactional(readOnly = true)
    public ArticleProjectPageResponse findProjects(ArticleProjectStatus status, Pageable pageable) {
        Page<ArticleProject> projects = status == null
                ? articleProjectRepository.findAll(pageable)
                : articleProjectRepository.findAllByStatus(status, pageable);
        List<UUID> proposalIds = projects.getContent().stream()
                .map(ArticleProject::getTopicProposalId)
                .toList();
        Map<UUID, String> topics = topicProposalRepository.findAllById(proposalIds).stream()
                .collect(Collectors.toMap(TopicProposal::getId, TopicProposal::getTopic));

        List<ArticleProjectSummaryResponse> content = projects.getContent().stream()
                .map(project -> toSummary(project, topics.get(project.getTopicProposalId())))
                .toList();
        return new ArticleProjectPageResponse(
                content,
                projects.getNumber(),
                projects.getSize(),
                projects.getTotalElements(),
                projects.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ArticleProjectDetailResponse findProject(UUID articleProjectId) {
        ArticleProject project = findProjectEntity(articleProjectId);
        String topic = topicProposalRepository.findById(project.getTopicProposalId())
                .map(TopicProposal::getTopic)
                .orElse(null);
        List<DraftVersionSummaryResponse> draftVersions = draftVersionRepository
                .findAllByArticleProjectIdOrderByVersionNumberDesc(project.getId()).stream()
                .map(ArticleProjectQueryService::toDraftVersionSummary)
                .toList();
        List<WorkflowEventResponse> workflowEvents = workflowEventRepository
                .findAllByArticleProjectIdOrderByCreatedAtDesc(project.getId()).stream()
                .map(ArticleProjectQueryService::toWorkflowEvent)
                .toList();

        return new ArticleProjectDetailResponse(
                project.getId(),
                project.getTopicProposalId(),
                topic,
                project.getStatus(),
                project.getCurrentDraftVersionId(),
                project.getCreatedAt(),
                project.getUpdatedAt(),
                draftVersions,
                reviewService.findReviews(project.getId()),
                workflowEvents);
    }

    @Transactional(readOnly = true)
    public DraftVersionResponse findDraftVersion(UUID articleProjectId, UUID draftVersionId) {
        ArticleProject project = findProjectEntity(articleProjectId);
        DraftVersion draftVersion = draftVersionRepository
                .findByIdAndArticleProjectId(draftVersionId, project.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Draft version not found"));
        return new DraftVersionResponse(
                draftVersion.getId(),
                draftVersion.getArticleProjectId(),
                draftVersion.getVersionNumber(),
                draftVersion.getContentMarkdown(),
                draftVersion.getCreatorType(),
                draftVersion.isSimulated(),
                project.getStatus(),
                draftVersion.getCreatedAt());
    }

    private ArticleProject findProjectEntity(UUID articleProjectId) {
        return articleProjectRepository.findById(articleProjectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Article project not found"));
    }

    private static ArticleProjectSummaryResponse toSummary(
            ArticleProject project,
            String topic) {
        return new ArticleProjectSummaryResponse(
                project.getId(),
                project.getTopicProposalId(),
                topic,
                project.getStatus(),
                project.getCurrentDraftVersionId(),
                project.getCreatedAt(),
                project.getUpdatedAt());
    }

    private static DraftVersionSummaryResponse toDraftVersionSummary(DraftVersion draftVersion) {
        return new DraftVersionSummaryResponse(
                draftVersion.getId(),
                draftVersion.getVersionNumber(),
                draftVersion.getCreatorType(),
                draftVersion.isSimulated(),
                draftVersion.getCreatedAt());
    }

    private static WorkflowEventResponse toWorkflowEvent(WorkflowEvent event) {
        return new WorkflowEventResponse(
                event.getId(),
                event.getTopicProposalId(),
                event.getArticleProjectId(),
                event.getDraftVersionId(),
                event.getActorName(),
                event.getAction(),
                event.getComment(),
                event.getCreatedAt());
    }
}
