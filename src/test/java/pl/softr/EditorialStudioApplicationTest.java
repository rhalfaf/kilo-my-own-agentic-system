package pl.softr;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import pl.softr.editorial.persistence.entity.TopicProposal;
import pl.softr.editorial.persistence.entity.TopicProposalStatus;
import pl.softr.editorial.persistence.repository.TopicProposalRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Testcontainers
@SpringBootTest
class EditorialStudioApplicationTest {
    @Container
    @ServiceConnection
    private static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:18.7-alpine");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TopicProposalRepository topicProposalRepository;

    @Autowired
    private EntityManager entityManager;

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
                "SELECT version FROM flyway_schema_history WHERE success = true",
                String.class);

        Assertions.assertEquals(5, editorialTables);
        Assertions.assertEquals("1", appliedMigration);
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
                TopicProposalStatus.PROPOSED);

        topicProposalRepository.saveAndFlush(proposal);
        entityManager.clear();

        TopicProposal reloaded = topicProposalRepository.findById(proposalId).orElseThrow();
        Assertions.assertEquals("Example editorial topic", reloaded.getTopic());
        Assertions.assertEquals(List.of(source), reloaded.getProposedSources());
        Assertions.assertEquals(TopicProposalStatus.PROPOSED, reloaded.getStatus());
    }
}
