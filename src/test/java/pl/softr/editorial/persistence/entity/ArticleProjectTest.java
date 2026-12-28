package pl.softr.editorial.persistence.entity;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.UUID;

class ArticleProjectTest {
    private final UUID projectId = UUID.randomUUID();
    private final UUID firstDraftId = UUID.randomUUID();
    private final UUID secondDraftId = UUID.randomUUID();

    @Test
    void initialDraftCanBeAttachedOnlyToProjectWithoutDraft() {
        ArticleProject project = project(ArticleProjectStatus.TOPIC_SELECTED, null);

        project.attachInitialDraftVersion(firstDraftId);

        Assertions.assertEquals(ArticleProjectStatus.DRAFT_READY, project.getStatus());
        Assertions.assertEquals(firstDraftId, project.getCurrentDraftVersionId());
        Assertions.assertThrows(IllegalStateException.class,
                () -> project.attachInitialDraftVersion(secondDraftId));
        Assertions.assertThrows(IllegalStateException.class,
                () -> project(ArticleProjectStatus.TOPIC_SELECTED, firstDraftId)
                        .attachInitialDraftVersion(secondDraftId));
    }

    @Test
    void reviewStartsOnlyForCurrentDraftOfDraftReadyOrInReviewProject() {
        ArticleProject project = project(ArticleProjectStatus.DRAFT_READY, firstDraftId);

        project.startReviewForCurrentDraft(firstDraftId);
        Assertions.assertEquals(ArticleProjectStatus.IN_REVIEW, project.getStatus());

        project.startReviewForCurrentDraft(firstDraftId);
        Assertions.assertEquals(ArticleProjectStatus.IN_REVIEW, project.getStatus());

        Assertions.assertThrows(IllegalStateException.class,
                () -> project.startReviewForCurrentDraft(secondDraftId));
        Assertions.assertThrows(IllegalStateException.class,
                () -> project(ArticleProjectStatus.TOPIC_SELECTED, null)
                        .startReviewForCurrentDraft(firstDraftId));
        Assertions.assertThrows(IllegalStateException.class,
                () -> project(ArticleProjectStatus.APPROVED, firstDraftId)
                        .startReviewForCurrentDraft(firstDraftId));
    }

    @Test
    void awaitingHumanReviewIsSetOnlyFromInReviewState() {
        ArticleProject project = project(ArticleProjectStatus.IN_REVIEW, firstDraftId);

        project.markAwaitingHumanReview(firstDraftId);

        Assertions.assertEquals(ArticleProjectStatus.AWAITING_HUMAN_REVIEW, project.getStatus());
        Assertions.assertThrows(IllegalStateException.class,
                () -> project.markAwaitingHumanReview(firstDraftId));
        Assertions.assertThrows(IllegalStateException.class,
                () -> project(ArticleProjectStatus.DRAFT_READY, firstDraftId)
                        .markAwaitingHumanReview(firstDraftId));
        Assertions.assertThrows(IllegalStateException.class,
                () -> project(ArticleProjectStatus.IN_REVIEW, firstDraftId)
                        .markAwaitingHumanReview(secondDraftId));
    }

    @Test
    void approvalAndRejectionRequireAwaitingHumanReview() {
        ArticleProject approved = project(ArticleProjectStatus.AWAITING_HUMAN_REVIEW, firstDraftId);
        approved.approveCurrentDraft(firstDraftId);
        Assertions.assertEquals(ArticleProjectStatus.APPROVED, approved.getStatus());

        ArticleProject rejected = project(ArticleProjectStatus.AWAITING_HUMAN_REVIEW, firstDraftId);
        rejected.rejectCurrentDraft(firstDraftId);
        Assertions.assertEquals(ArticleProjectStatus.REJECTED, rejected.getStatus());

        Assertions.assertThrows(IllegalStateException.class,
                () -> approved.approveCurrentDraft(firstDraftId));
        Assertions.assertThrows(IllegalStateException.class,
                () -> project(ArticleProjectStatus.DRAFT_READY, firstDraftId)
                        .approveCurrentDraft(firstDraftId));
        Assertions.assertThrows(IllegalStateException.class,
                () -> project(ArticleProjectStatus.AWAITING_HUMAN_REVIEW, firstDraftId)
                        .rejectCurrentDraft(secondDraftId));
    }

    @Test
    void changesCanBeRequestedWhileAwaitingReviewOrAfterApproval() {
        ArticleProject awaiting = project(ArticleProjectStatus.AWAITING_HUMAN_REVIEW, firstDraftId);
        awaiting.requestChangesForCurrentDraft(firstDraftId);
        Assertions.assertEquals(ArticleProjectStatus.CHANGES_REQUESTED, awaiting.getStatus());

        ArticleProject approved = project(ArticleProjectStatus.APPROVED, firstDraftId);
        approved.requestChangesForCurrentDraft(firstDraftId);
        Assertions.assertEquals(ArticleProjectStatus.CHANGES_REQUESTED, approved.getStatus());

        Assertions.assertThrows(IllegalStateException.class,
                () -> project(ArticleProjectStatus.REJECTED, firstDraftId)
                        .requestChangesForCurrentDraft(firstDraftId));
        Assertions.assertThrows(IllegalStateException.class,
                () -> project(ArticleProjectStatus.IN_REVIEW, firstDraftId)
                        .requestChangesForCurrentDraft(firstDraftId));
        Assertions.assertThrows(IllegalStateException.class,
                () -> project(ArticleProjectStatus.APPROVED, firstDraftId)
                        .requestChangesForCurrentDraft(secondDraftId));
    }

    @Test
    void revisedDraftCanBeAttachedOnlyWhenChangesAreRequested() {
        ArticleProject project = project(ArticleProjectStatus.CHANGES_REQUESTED, firstDraftId);

        project.attachRevisedDraftVersion(firstDraftId, secondDraftId);

        Assertions.assertEquals(ArticleProjectStatus.DRAFT_READY, project.getStatus());
        Assertions.assertEquals(secondDraftId, project.getCurrentDraftVersionId());
        Assertions.assertThrows(IllegalStateException.class,
                () -> project.attachRevisedDraftVersion(firstDraftId, secondDraftId));
        Assertions.assertThrows(IllegalStateException.class,
                () -> project(ArticleProjectStatus.AWAITING_HUMAN_REVIEW, firstDraftId)
                        .attachRevisedDraftVersion(firstDraftId, secondDraftId));
    }

    private ArticleProject project(ArticleProjectStatus status, UUID currentDraftVersionId) {
        return new ArticleProject(projectId, UUID.randomUUID(), status, currentDraftVersionId);
    }
}
