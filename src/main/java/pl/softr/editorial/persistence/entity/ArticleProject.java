package pl.softr.editorial.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "article_projects")
public class ArticleProject {
    @Id
    private UUID id;

    @Column(name = "topic_proposal_id", nullable = false, unique = true)
    private UUID topicProposalId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private ArticleProjectStatus status;

    @Column(name = "current_draft_version_id")
    private UUID currentDraftVersionId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ArticleProject() {
    }

    public ArticleProject(
            UUID id,
            UUID topicProposalId,
            ArticleProjectStatus status,
            UUID currentDraftVersionId) {
        this.id = id;
        this.topicProposalId = topicProposalId;
        this.status = status;
        this.currentDraftVersionId = currentDraftVersionId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTopicProposalId() {
        return topicProposalId;
    }

    public ArticleProjectStatus getStatus() {
        return status;
    }

    public UUID getCurrentDraftVersionId() {
        return currentDraftVersionId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void attachInitialDraftVersion(UUID draftVersionId) {
        if (status != ArticleProjectStatus.TOPIC_SELECTED || currentDraftVersionId != null) {
            throw new IllegalStateException(
                    "An initial draft can only be attached to a project without a draft");
        }
        this.currentDraftVersionId = draftVersionId;
        this.status = ArticleProjectStatus.DRAFT_READY;
    }

    public void startReviewForCurrentDraft(UUID draftVersionId) {
        requireCurrentDraft(draftVersionId);
        if (status == ArticleProjectStatus.DRAFT_READY) {
            status = ArticleProjectStatus.IN_REVIEW;
        } else if (status != ArticleProjectStatus.IN_REVIEW) {
            throw new IllegalStateException("Project is not available for review");
        }
    }

    public void markAwaitingHumanReview(UUID draftVersionId) {
        requireCurrentDraft(draftVersionId);
        if (status != ArticleProjectStatus.IN_REVIEW) {
            throw new IllegalStateException("Project is not currently in review");
        }
        status = ArticleProjectStatus.AWAITING_HUMAN_REVIEW;
    }

    public void approveCurrentDraft(UUID draftVersionId) {
        completeHumanReview(draftVersionId, ArticleProjectStatus.APPROVED);
    }

    public void rejectCurrentDraft(UUID draftVersionId) {
        completeHumanReview(draftVersionId, ArticleProjectStatus.REJECTED);
    }

    public void requestChangesForCurrentDraft(UUID draftVersionId) {
        requireCurrentDraft(draftVersionId);
        if (status != ArticleProjectStatus.AWAITING_HUMAN_REVIEW
                && status != ArticleProjectStatus.APPROVED) {
            throw new IllegalStateException(
                    "Changes can only be requested while awaiting human review or after approval");
        }
        status = ArticleProjectStatus.CHANGES_REQUESTED;
    }

    public void attachRevisedDraftVersion(UUID previousDraftVersionId, UUID newDraftVersionId) {
        requireCurrentDraft(previousDraftVersionId);
        if (status != ArticleProjectStatus.CHANGES_REQUESTED) {
            throw new IllegalStateException("Project is not awaiting a requested revision");
        }
        this.currentDraftVersionId = newDraftVersionId;
        this.status = ArticleProjectStatus.DRAFT_READY;
    }

    private void completeHumanReview(
            UUID draftVersionId,
            ArticleProjectStatus decisionStatus) {
        requireCurrentDraft(draftVersionId);
        if (status != ArticleProjectStatus.AWAITING_HUMAN_REVIEW) {
            throw new IllegalStateException("Project is not awaiting human review");
        }
        this.status = decisionStatus;
    }

    private void requireCurrentDraft(UUID draftVersionId) {
        if (currentDraftVersionId == null || !currentDraftVersionId.equals(draftVersionId)) {
            throw new IllegalStateException("Operation must target the current draft version");
        }
    }
}
