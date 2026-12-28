package pl.softr;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import pl.softr.editorial.persistence.entity.ArticleProject;
import pl.softr.editorial.persistence.entity.ArticleProjectStatus;
import pl.softr.editorial.persistence.entity.DraftCreatorType;
import pl.softr.editorial.persistence.entity.DraftVersion;
import pl.softr.editorial.persistence.entity.ReviewRun;
import pl.softr.editorial.persistence.entity.TopicProposal;
import pl.softr.editorial.persistence.entity.TopicProposalStatus;
import pl.softr.editorial.persistence.entity.WorkflowEvent;
import pl.softr.editorial.persistence.repository.ArticleProjectRepository;
import pl.softr.editorial.persistence.repository.DraftVersionRepository;
import pl.softr.editorial.persistence.repository.ReviewRunRepository;
import pl.softr.editorial.persistence.repository.TopicProposalRepository;
import pl.softr.editorial.persistence.repository.WorkflowEventRepository;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@SpringBootTest(properties = {
        "EDITORIAL_ADMIN_USERNAME=test-admin",
        "EDITORIAL_ADMIN_PASSWORD=test-password"
})
@AutoConfigureMockMvc
class EditorialStudioApplicationTest {
    private static final String ADMIN_USERNAME = "test-admin";
    private static final String ADMIN_PASSWORD = "test-password";

    @Container
    @ServiceConnection
    private static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:18.7-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TopicProposalRepository topicProposalRepository;

    @Autowired
    private ArticleProjectRepository articleProjectRepository;

    @Autowired
    private DraftVersionRepository draftVersionRepository;

    @Autowired
    private ReviewRunRepository reviewRunRepository;

    @Autowired
    private WorkflowEventRepository workflowEventRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void clearEditorialData() {
        jdbcTemplate.execute("""
                TRUNCATE TABLE workflow_events, review_runs, draft_versions,
                    article_projects, topic_proposals CASCADE
                """);
    }

    @Test
    void applicationStartsAndFlywayCreatesEditorialSchema() {
        Integer editorialTables = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name IN (
                    'topic_proposals',
                    'article_projects',
                    'draft_versions',
                    'review_runs',
                    'workflow_events'
                  )
                """, Integer.class);
        String appliedMigration = jdbcTemplate.queryForObject(
                "SELECT MAX(version) FROM flyway_schema_history WHERE success = true",
                String.class);

        Assertions.assertEquals(5, editorialTables);
        Assertions.assertEquals("4", appliedMigration);
    }

    @Test
    void persistsAndLoadsTopicProposalIncludingJsonSources() {
        UUID proposalId = UUID.randomUUID();
        Map<String, Object> source = Map.of(
                "title", "Example source",
                "url", "https://example.org/source");
        TopicProposal proposal = new TopicProposal(
                proposalId,
                "Example editorial topic",
                "Why this topic matters",
                "A practical angle",
                List.of(source),
                TopicProposalStatus.PROPOSED,
                true);

        topicProposalRepository.saveAndFlush(proposal);
        entityManager.clear();

        TopicProposal reloaded = topicProposalRepository.findById(proposalId).orElseThrow();
        Assertions.assertEquals("Example editorial topic", reloaded.getTopic());
        Assertions.assertEquals(List.of(source), reloaded.getProposedSources());
        Assertions.assertEquals(TopicProposalStatus.PROPOSED, reloaded.getStatus());
        Assertions.assertTrue(reloaded.isSimulated());
    }

    @Test
    void topicProposalApiRequiresAdminAuthentication() throws Exception {
        mockMvc.perform(get("/api/topic-proposals"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedAdminCanFetchCsrfTokenForStateChangingRequests() throws Exception {
        mockMvc.perform(get("/api/csrf").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"));
    }

    @Test
    void stateChangingRequestWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/api/topic-proposals/generate").with(admin()))
                .andExpect(status().isForbidden());
        Assertions.assertEquals(0, topicProposalRepository.count());
    }

    @Test
    void generatesClearlyMarkedProposalsAndCanFilterThem() throws Exception {
        mockMvc.perform(post("/api/topic-proposals/generate")
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].simulated").value(true));

        Assertions.assertEquals(3L, topicProposalRepository.count());
        Assertions.assertTrue(topicProposalRepository.findAll().stream()
                .allMatch(TopicProposal::isSimulated));

        mockMvc.perform(get("/api/topic-proposals")
                        .param("status", "PROPOSED")
                        .with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));

        mockMvc.perform(post("/api/topic-proposals/generate")
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(0));
        Assertions.assertEquals(3L, topicProposalRepository.count());
    }

    @Test
    void humanSelectionCreatesProjectAndAuditEvent() throws Exception {
        generateProposals();
        TopicProposal proposal = topicProposalRepository.findAll().getFirst();

        mockMvc.perform(post("/api/topic-proposals/{proposalId}/select", proposal.getId())
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.topicProposalId").value(proposal.getId().toString()))
                .andExpect(jsonPath("$.projectStatus").value("TOPIC_SELECTED"));

        ArticleProject project = articleProjectRepository
                .findByTopicProposalId(proposal.getId()).orElseThrow();
        Assertions.assertEquals(ArticleProjectStatus.TOPIC_SELECTED, project.getStatus());
        Assertions.assertEquals(TopicProposalStatus.SELECTED,
                topicProposalRepository.findById(proposal.getId()).orElseThrow().getStatus());

        List<WorkflowEvent> events =
                workflowEventRepository.findAllByArticleProjectIdOrderByCreatedAtDesc(
                        project.getId());
        Assertions.assertEquals(1, events.size());
        Assertions.assertEquals("test-admin", events.getFirst().getActorName());
        Assertions.assertEquals("TOPIC_SELECTED", events.getFirst().getAction());

        mockMvc.perform(post("/api/topic-proposals/{proposalId}/select", proposal.getId())
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    void humanCanRejectProposalAndTheDecisionIsAudited() throws Exception {
        generateProposals();
        TopicProposal proposal = topicProposalRepository.findAll().getFirst();

        mockMvc.perform(post("/api/topic-proposals/{proposalId}/reject", proposal.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {"comment":"Poza zakresem na ten moment"}
                                """))
                .andExpect(status().isNoContent());

        Assertions.assertEquals(TopicProposalStatus.REJECTED,
                topicProposalRepository.findById(proposal.getId()).orElseThrow().getStatus());
        List<WorkflowEvent> events =
                workflowEventRepository.findAllByTopicProposalIdOrderByCreatedAtDesc(
                        proposal.getId());
        Assertions.assertEquals(1, events.size());
        Assertions.assertEquals("test-admin", events.getFirst().getActorName());
        Assertions.assertEquals("TOPIC_REJECTED", events.getFirst().getAction());
        Assertions.assertEquals("Poza zakresem na ten moment", events.getFirst().getComment());
    }

    @Test
    void generatesFirstDraftAndMovesProjectToDraftReady() throws Exception {
        ArticleProject project = selectFirstProposal();

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/draft-versions/generate",
                        project.getId())
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.articleProjectId").value(project.getId().toString()))
                .andExpect(jsonPath("$.versionNumber").value(1))
                .andExpect(jsonPath("$.creatorType").value("AGENT"))
                .andExpect(jsonPath("$.simulated").value(true))
                .andExpect(jsonPath("$.projectStatus").value("DRAFT_READY"));

        ArticleProject updatedProject =
                articleProjectRepository.findById(project.getId()).orElseThrow();
        Assertions.assertEquals(ArticleProjectStatus.DRAFT_READY, updatedProject.getStatus());
        Assertions.assertNotNull(updatedProject.getCurrentDraftVersionId());

        DraftVersion draft = draftVersionRepository
                .findById(updatedProject.getCurrentDraftVersionId()).orElseThrow();
        Assertions.assertEquals(1, draft.getVersionNumber());
        Assertions.assertEquals(DraftCreatorType.AGENT, draft.getCreatorType());
        Assertions.assertTrue(draft.isSimulated());
        Assertions.assertTrue(draft.getContentMarkdown().contains("Szkic demonstracyjny"));

        List<WorkflowEvent> events =
                workflowEventRepository.findAllByArticleProjectIdOrderByCreatedAtDesc(
                        project.getId());
        Assertions.assertEquals(2, events.size());
        Assertions.assertTrue(events.stream().anyMatch(event ->
                event.getAction().equals("DRAFT_GENERATED")
                        && event.getActorName().equals(ADMIN_USERNAME)
                        && draft.getId().equals(event.getDraftVersionId())));

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/draft-versions/generate",
                        project.getId())
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().isConflict());
        Assertions.assertEquals(1, draftVersionRepository
                .findAllByArticleProjectIdOrderByVersionNumberDesc(project.getId()).size());
    }

    @Test
    void completesEditorialAndFactCheckReviewsBeforeHumanReview() throws Exception {
        ArticleProject project = createProjectWithDraft();
        UUID draftVersionId = project.getCurrentDraftVersionId();

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/reviews", project.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {"reviewType":"EDITORIAL"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reviewType").value("EDITORIAL"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.simulated").value(true))
                .andExpect(jsonPath("$.report.summary").isNotEmpty())
                .andExpect(jsonPath("$.report.findings").isArray())
                .andExpect(jsonPath("$.projectStatus").value("IN_REVIEW"));

        Assertions.assertEquals(ArticleProjectStatus.IN_REVIEW,
                articleProjectRepository.findById(project.getId()).orElseThrow().getStatus());

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/reviews", project.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {"reviewType":"FACT_CHECK"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reviewType").value("FACT_CHECK"))
                .andExpect(jsonPath("$.simulated").value(true))
                .andExpect(jsonPath("$.report.summary").value(
                        org.hamcrest.Matchers.containsString("nie zweryfikowała")))
                .andExpect(jsonPath("$.report.findings[0].status").value("NOT_VERIFIED"))
                .andExpect(jsonPath("$.projectStatus").value("AWAITING_HUMAN_REVIEW"));

        List<ReviewRun> reviewRuns =
                reviewRunRepository.findAllByArticleProjectIdAndDraftVersionIdOrderByCreatedAtDesc(
                        project.getId(), draftVersionId);
        Assertions.assertEquals(2, reviewRuns.size());
        Assertions.assertTrue(reviewRuns.stream().allMatch(ReviewRun::isSimulated));
        Assertions.assertTrue(reviewRuns.stream()
                .allMatch(run -> run.getDraftVersionId().equals(draftVersionId)));

        List<WorkflowEvent> events =
                workflowEventRepository.findAllByArticleProjectIdOrderByCreatedAtDesc(
                        project.getId());
        Assertions.assertTrue(events.stream().anyMatch(event ->
                event.getAction().equals("EDITORIAL_REVIEW_COMPLETED")
                        && event.getActorName().equals(ADMIN_USERNAME)
                        && event.getDraftVersionId().equals(draftVersionId)));
        Assertions.assertTrue(events.stream().anyMatch(event ->
                event.getAction().equals("FACT_CHECK_REVIEW_COMPLETED")
                        && event.getActorName().equals(ADMIN_USERNAME)
                        && event.getDraftVersionId().equals(draftVersionId)));

        mockMvc.perform(get("/api/article-projects/{projectId}/reviews", project.getId())
                        .with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void reviewsCannotRunBeforeDraftAndCannotBeRepeatedForSameVersion() throws Exception {
        ArticleProject project = selectFirstProposal();

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/reviews", project.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {"reviewType":"EDITORIAL"}
                                """))
                .andExpect(status().isConflict());
        Assertions.assertEquals(0, reviewRunRepository.count());

        project = createDraftForProject(project);
        ArticleProject projectWithDraft = project;
        var editorialRequest = post(
                "/api/article-projects/{projectId}/reviews", projectWithDraft.getId())
                .with(admin())
                .with(csrf())
                .contentType("application/json")
                .content("""
                        {"reviewType":"EDITORIAL"}
                        """);
        mockMvc.perform(editorialRequest).andExpect(status().isCreated());

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/reviews", projectWithDraft.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {"reviewType":"EDITORIAL"}
                                """))
                .andExpect(status().isConflict());
        Assertions.assertEquals(1, reviewRunRepository.count());
    }

    @Test
    void humanCanApproveReviewedCurrentVersionAndDecisionIsAudited() throws Exception {
        ArticleProject project = createProjectWithCompletedReviews();
        UUID draftVersionId = project.getCurrentDraftVersionId();
        String decisionBody = """
                {
                  "draftVersionId": "%s",
                  "decision": "APPROVE",
                  "comment": "Zatwierdzam tę wersję."
                }
                """.formatted(draftVersionId);

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/decisions", project.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content(decisionBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.draftVersionId").value(draftVersionId.toString()))
                .andExpect(jsonPath("$.decision").value("APPROVE"))
                .andExpect(jsonPath("$.projectStatus").value("APPROVED"))
                .andExpect(jsonPath("$.actorName").value(ADMIN_USERNAME))
                .andExpect(jsonPath("$.comment").value("Zatwierdzam tę wersję."));

        Assertions.assertEquals(ArticleProjectStatus.APPROVED,
                articleProjectRepository.findById(project.getId()).orElseThrow().getStatus());
        List<WorkflowEvent> events =
                workflowEventRepository.findAllByArticleProjectIdOrderByCreatedAtDesc(
                        project.getId());
        WorkflowEvent decisionEvent = events.stream()
                .filter(event -> event.getAction().equals("ARTICLE_APPROVED"))
                .findFirst()
                .orElseThrow();
        Assertions.assertEquals(ADMIN_USERNAME, decisionEvent.getActorName());
        Assertions.assertEquals(draftVersionId, decisionEvent.getDraftVersionId());
        Assertions.assertEquals("Zatwierdzam tę wersję.", decisionEvent.getComment());

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/decisions", project.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content(decisionBody))
                .andExpect(status().isConflict());
    }

    @Test
    void humanCanRejectArticleOrRequestChanges() throws Exception {
        ArticleProject rejectedProject = createProjectWithCompletedReviews();
        UUID rejectedDraftId = rejectedProject.getCurrentDraftVersionId();
        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/decisions", rejectedProject.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {
                                  "draftVersionId": "%s",
                                  "decision": "REJECT",
                                  "comment": "Artykuł nie pasuje do kierunku publikacji."
                                }
                                """.formatted(rejectedDraftId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectStatus").value("REJECTED"))
                .andExpect(jsonPath("$.decision").value("REJECT"));

        ArticleProject changesProject = createProjectWithCompletedReviews();
        UUID changesDraftId = changesProject.getCurrentDraftVersionId();
        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/decisions", changesProject.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {
                                  "draftVersionId": "%s",
                                  "decision": "REQUEST_CHANGES",
                                  "comment": "Uzupełnij przykłady i doprecyzuj wprowadzenie."
                                }
                                """.formatted(changesDraftId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectStatus").value("CHANGES_REQUESTED"))
                .andExpect(jsonPath("$.decision").value("REQUEST_CHANGES"));

        Assertions.assertEquals(ArticleProjectStatus.REJECTED,
                articleProjectRepository.findById(rejectedProject.getId()).orElseThrow()
                        .getStatus());
        Assertions.assertEquals(ArticleProjectStatus.CHANGES_REQUESTED,
                articleProjectRepository.findById(changesProject.getId()).orElseThrow()
                        .getStatus());
    }

    @Test
    void humanDecisionRequiresBothReviewsCurrentVersionAndChangeComment() throws Exception {
        ArticleProject project = createProjectWithDraft();
        UUID currentDraftVersionId = project.getCurrentDraftVersionId();

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/decisions", project.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {
                                  "draftVersionId": "%s",
                                  "decision": "APPROVE"
                                }
                                """.formatted(currentDraftVersionId)))
                .andExpect(status().isConflict());

        submitReview(project.getId(), "EDITORIAL");
        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/decisions", project.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {
                                  "draftVersionId": "%s",
                                  "decision": "APPROVE"
                                }
                                """.formatted(currentDraftVersionId)))
                .andExpect(status().isConflict());

        submitReview(project.getId(), "FACT_CHECK");
        String staleVersionDecision = """
                {
                  "draftVersionId": "%s",
                  "decision": "APPROVE"
                }
                """.formatted(UUID.randomUUID());
        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/decisions", project.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content(staleVersionDecision))
                .andExpect(status().isConflict());

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/decisions", project.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {
                                  "draftVersionId": "%s",
                                  "decision": "REQUEST_CHANGES"
                                }
                                """.formatted(currentDraftVersionId)))
                .andExpect(status().isBadRequest());

        Assertions.assertEquals(ArticleProjectStatus.AWAITING_HUMAN_REVIEW,
                articleProjectRepository.findById(project.getId()).orElseThrow().getStatus());
        Assertions.assertTrue(workflowEventRepository
                .findAllByArticleProjectIdOrderByCreatedAtDesc(project.getId())
                .stream()
                .noneMatch(event -> event.getAction().equals("ARTICLE_APPROVED")
                        || event.getAction().equals("ARTICLE_REJECTED")
                        || event.getAction().equals("CHANGES_REQUESTED")));
    }

    @Test
    void humanFeedbackCreatesNewDraftVersionAndOlderReviewsDoNotCarryOver() throws Exception {
        ArticleProject project = createProjectWithCompletedReviews();
        UUID previousDraftId = project.getCurrentDraftVersionId();
        DraftVersion previousDraft = draftVersionRepository.findById(previousDraftId).orElseThrow();
        String originalContent = previousDraft.getContentMarkdown();
        String feedback = "Dodaj przykłady i uprość wprowadzenie.";

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/draft-versions/revise",
                        project.getId())
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().isConflict());
        Assertions.assertEquals(1, draftVersionRepository
                .findAllByArticleProjectIdOrderByVersionNumberDesc(project.getId()).size());

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/decisions", project.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {
                                  "draftVersionId": "%s",
                                  "decision": "REQUEST_CHANGES",
                                  "comment": "%s"
                                }
                                """.formatted(previousDraftId, feedback)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectStatus").value("CHANGES_REQUESTED"));

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/draft-versions/revise",
                        project.getId())
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.versionNumber").value(2))
                .andExpect(jsonPath("$.creatorType").value("AGENT"))
                .andExpect(jsonPath("$.simulated").value(true))
                .andExpect(jsonPath("$.projectStatus").value("DRAFT_READY"))
                .andExpect(jsonPath("$.contentMarkdown").value(
                        org.hamcrest.Matchers.containsString("Symulowana rewizja")))
                .andExpect(jsonPath("$.contentMarkdown").value(
                        org.hamcrest.Matchers.containsString(feedback)));

        ArticleProject revisedProject =
                articleProjectRepository.findById(project.getId()).orElseThrow();
        UUID revisedDraftId = revisedProject.getCurrentDraftVersionId();
        Assertions.assertNotEquals(previousDraftId, revisedDraftId);
        Assertions.assertEquals(ArticleProjectStatus.DRAFT_READY, revisedProject.getStatus());
        Assertions.assertEquals(originalContent,
                draftVersionRepository.findById(previousDraftId).orElseThrow()
                        .getContentMarkdown());

        DraftVersion revisedDraft = draftVersionRepository.findById(revisedDraftId).orElseThrow();
        Assertions.assertEquals(2, revisedDraft.getVersionNumber());
        Assertions.assertTrue(revisedDraft.isSimulated());
        Assertions.assertEquals(2, reviewRunRepository
                .findAllByArticleProjectIdAndDraftVersionIdOrderByCreatedAtDesc(
                        project.getId(), previousDraftId).size());
        Assertions.assertTrue(reviewRunRepository
                .findAllByArticleProjectIdAndDraftVersionIdOrderByCreatedAtDesc(
                        project.getId(), revisedDraftId).isEmpty());

        List<WorkflowEvent> events =
                workflowEventRepository.findAllByArticleProjectIdOrderByCreatedAtDesc(
                        project.getId());
        Assertions.assertTrue(events.stream().anyMatch(event ->
                event.getAction().equals("CHANGES_REQUESTED")
                        && event.getDraftVersionId().equals(previousDraftId)
                        && event.getComment().equals(feedback)));
        Assertions.assertTrue(events.stream().anyMatch(event ->
                event.getAction().equals("DRAFT_REVISED")
                        && event.getDraftVersionId().equals(revisedDraftId)
                        && event.getActorName().equals(ADMIN_USERNAME)));

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/draft-versions/revise",
                        project.getId())
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().isConflict());

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/reviews", project.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {"reviewType":"EDITORIAL"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.draftVersionId").value(revisedDraftId.toString()))
                .andExpect(jsonPath("$.projectStatus").value("IN_REVIEW"));
    }

    @Test
    void exportRequiresApprovedVersionAndWorkCanBeResumedAfterApproval() throws Exception {
        ArticleProject project = createProjectWithCompletedReviews();
        UUID approvedDraftId = project.getCurrentDraftVersionId();

        mockMvc.perform(post("/api/article-projects/{projectId}/exports", project.getId())
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().isConflict());

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/decisions", project.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {"draftVersionId":"%s","decision":"APPROVE"}
                                """.formatted(approvedDraftId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectStatus").value("APPROVED"));

        mockMvc.perform(post("/api/article-projects/{projectId}/exports", project.getId())
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/markdown;charset=UTF-8"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        org.hamcrest.Matchers.containsString("attachment")))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("Szkic demonstracyjny")));

        List<WorkflowEvent> exportEvents = workflowEventRepository
                .findAllByArticleProjectIdOrderByCreatedAtDesc(project.getId()).stream()
                .filter(event -> event.getAction().equals("ARTICLE_EXPORTED"))
                .toList();
        Assertions.assertEquals(1, exportEvents.size());
        Assertions.assertEquals(approvedDraftId, exportEvents.getFirst().getDraftVersionId());
        Assertions.assertEquals(ADMIN_USERNAME, exportEvents.getFirst().getActorName());
        Assertions.assertNull(exportEvents.getFirst().getComment());

        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/decisions", project.getId())
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {
                                  "draftVersionId": "%s",
                                  "decision": "REQUEST_CHANGES",
                                  "comment": "Popraw zakończenie."
                                }
                                """.formatted(approvedDraftId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectStatus").value("CHANGES_REQUESTED"));

        mockMvc.perform(post("/api/article-projects/{projectId}/exports", project.getId())
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    void projectDetailsListVersionsReviewsHistoryAndDraftContent() throws Exception {
        ArticleProject project = createProjectWithCompletedReviews();
        UUID draftVersionId = project.getCurrentDraftVersionId();

        mockMvc.perform(get("/api/article-projects").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(project.getId().toString()))
                .andExpect(jsonPath("$.content[0].status").value("AWAITING_HUMAN_REVIEW"))
                .andExpect(jsonPath("$.content[0].topic").isNotEmpty());

        mockMvc.perform(get("/api/article-projects").param("status", "APPROVED").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/article-projects/{projectId}", project.getId())
                        .with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(project.getId().toString()))
                .andExpect(jsonPath("$.status").value("AWAITING_HUMAN_REVIEW"))
                .andExpect(jsonPath("$.currentDraftVersionId").value(draftVersionId.toString()))
                .andExpect(jsonPath("$.draftVersions.length()").value(1))
                .andExpect(jsonPath("$.draftVersions[0].id").value(draftVersionId.toString()))
                .andExpect(jsonPath("$.reviews.length()").value(2))
                .andExpect(jsonPath("$.workflowEvents.length()").value(4));

        mockMvc.perform(get(
                        "/api/article-projects/{projectId}/draft-versions/{draftVersionId}",
                        project.getId(), draftVersionId)
                        .with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(draftVersionId.toString()))
                .andExpect(jsonPath("$.versionNumber").value(1))
                .andExpect(jsonPath("$.contentMarkdown").value(
                        org.hamcrest.Matchers.containsString("Szkic demonstracyjny")))
                .andExpect(jsonPath("$.projectStatus").value("AWAITING_HUMAN_REVIEW"));

        mockMvc.perform(get(
                        "/api/article-projects/{projectId}/draft-versions/{draftVersionId}",
                        project.getId(), UUID.randomUUID())
                        .with(admin()))
                .andExpect(status().isNotFound());
    }

    private ArticleProject createProjectWithDraft() throws Exception {
        return createDraftForProject(selectFirstProposal());
    }

    private ArticleProject createProjectWithCompletedReviews() throws Exception {
        ArticleProject project = createProjectWithDraft();
        submitReview(project.getId(), "EDITORIAL");
        submitReview(project.getId(), "FACT_CHECK");
        return articleProjectRepository.findById(project.getId()).orElseThrow();
    }

    private void submitReview(UUID projectId, String reviewType) throws Exception {
        mockMvc.perform(post("/api/article-projects/{projectId}/reviews", projectId)
                        .with(admin())
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {"reviewType":"%s"}
                                """.formatted(reviewType)))
                .andExpect(status().isCreated());
    }

    private ArticleProject createDraftForProject(ArticleProject project) throws Exception {
        mockMvc.perform(post(
                        "/api/article-projects/{projectId}/draft-versions/generate",
                        project.getId())
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().isCreated());
        return articleProjectRepository.findById(project.getId()).orElseThrow();
    }

    private void generateProposals() throws Exception {
        mockMvc.perform(post("/api/topic-proposals/generate")
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().isCreated());
    }

    private ArticleProject selectFirstProposal() throws Exception {
        generateProposals();
        TopicProposal proposal = topicProposalRepository.findAll().getFirst();
        mockMvc.perform(post("/api/topic-proposals/{proposalId}/select", proposal.getId())
                        .with(admin())
                        .with(csrf()))
                .andExpect(status().isCreated());
        return articleProjectRepository.findByTopicProposalId(proposal.getId()).orElseThrow();
    }

    private RequestPostProcessor admin() {
        return httpBasic(ADMIN_USERNAME, ADMIN_PASSWORD);
    }
}
