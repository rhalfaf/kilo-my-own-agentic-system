package pl.softr.editorial.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "workflow_events")
public class WorkflowEvent {
    @Id
    private UUID id;

    @Column(name = "topic_proposal_id")
    private UUID topicProposalId;

    @Column(name = "article_project_id")
    private UUID articleProjectId;

    @Column(name = "draft_version_id")
    private UUID draftVersionId;

    @Column(name = "actor_name", nullable = false, length = 128)
    private String actorName;

    @Column(name = "action", nullable = false, length = 64)
    private String action;

    @Column(name = "comment", columnDefinition = "text")
    private String comment;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected WorkflowEvent() {
    }

    public WorkflowEvent(
            UUID id,
            UUID topicProposalId,
            UUID articleProjectId,
            UUID draftVersionId,
            String actorName,
            String action,
            String comment) {
        this.id = id;
        this.topicProposalId = topicProposalId;
        this.articleProjectId = articleProjectId;
        this.draftVersionId = draftVersionId;
        this.actorName = actorName;
        this.action = action;
        this.comment = comment;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTopicProposalId() {
        return topicProposalId;
    }

    public UUID getArticleProjectId() {
        return articleProjectId;
    }

    public UUID getDraftVersionId() {
        return draftVersionId;
    }

    public String getActorName() {
        return actorName;
    }

    public String getAction() {
        return action;
    }

    public String getComment() {
        return comment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
