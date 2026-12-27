package pl.softr;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
class EditorialStudioApplicationTest {
    @Container
    @ServiceConnection
    private static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:18.7-alpine");

    @Autowired
    private JdbcTemplate jdbcTemplate;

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
}
