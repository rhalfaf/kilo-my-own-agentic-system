package pl.softr.editorial.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "draft_versions", uniqueConstraints = {
        @UniqueConstraint(
                name = "uq_draft_versions_project_number",
                columnNames = {"article_project_id", "version_number"})
})
public class DraftVersion {
    @Id
    private UUID id;

    @Column(name = "article_project_id", nullable = false)
    private UUID articleProjectId;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Column(name = "content_markdown", nullable = false, columnDefinition = "text")
    private String contentMarkdown;

    @Enumerated(EnumType.STRING)
    @Column(name = "creator_type", nullable = false, length = 8)
    private DraftCreatorType creatorType;

    @Column(name = "simulated", nullable = false)
    private boolean simulated;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected DraftVersion() {
    }

    public DraftVersion(
            UUID id,
            UUID articleProjectId,
            int versionNumber,
            String contentMarkdown,
            DraftCreatorType creatorType,
            boolean simulated) {
        this.id = id;
        this.articleProjectId = articleProjectId;
        this.versionNumber = versionNumber;
        this.contentMarkdown = contentMarkdown;
        this.creatorType = creatorType;
        this.simulated = simulated;
    }

    public UUID getId() {
        return id;
    }

    public UUID getArticleProjectId() {
        return articleProjectId;
    }

    public int getVersionNumber() {
        return versionNumber;
    }

    public String getContentMarkdown() {
        return contentMarkdown;
    }

    public DraftCreatorType getCreatorType() {
        return creatorType;
    }

    public boolean isSimulated() {
        return simulated;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
