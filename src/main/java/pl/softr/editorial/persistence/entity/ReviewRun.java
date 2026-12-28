package pl.softr.editorial.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "review_runs", uniqueConstraints = {
        @UniqueConstraint(
                name = "uq_review_runs_project_version_type",
                columnNames = {"article_project_id", "draft_version_id", "review_type"})
})
public class ReviewRun {
    @Id
    private UUID id;

    @Column(name = "article_project_id", nullable = false)
    private UUID articleProjectId;

    @Column(name = "draft_version_id", nullable = false)
    private UUID draftVersionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "review_type", nullable = false, length = 16)
    private ReviewType reviewType;

    @Column(name = "status", nullable = false, length = 24)
    private String status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "report", columnDefinition = "jsonb")
    private Map<String, Object> report;

    @Column(name = "simulated", nullable = false)
    private boolean simulated;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ReviewRun() {
    }

    public ReviewRun(
            UUID id,
            UUID articleProjectId,
            UUID draftVersionId,
            ReviewType reviewType,
            String status,
            Map<String, Object> report,
            boolean simulated) {
        this.id = id;
        this.articleProjectId = articleProjectId;
        this.draftVersionId = draftVersionId;
        this.reviewType = reviewType;
        this.status = status;
        this.report = report;
        this.simulated = simulated;
    }

    public UUID getId() {
        return id;
    }

    public UUID getArticleProjectId() {
        return articleProjectId;
    }

    public UUID getDraftVersionId() {
        return draftVersionId;
    }

    public ReviewType getReviewType() {
        return reviewType;
    }

    public String getStatus() {
        return status;
    }

    public Map<String, Object> getReport() {
        return report;
    }

    public boolean isSimulated() {
        return simulated;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
