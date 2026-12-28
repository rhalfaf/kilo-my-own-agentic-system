package pl.softr;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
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

    private ArticleProject createProjectWithDraft() throws Exception {
        return createDraftForProject(selectFirstProposal());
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
