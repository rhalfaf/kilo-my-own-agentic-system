package pl.softr.editorial.persistence.entity;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

class TopicProposalTest {
    @Test
    void onlyProposedTopicCanBeSelectedOrRejected() {
        TopicProposal selected = proposal(TopicProposalStatus.PROPOSED);
        selected.markSelected();
        Assertions.assertEquals(TopicProposalStatus.SELECTED, selected.getStatus());
        Assertions.assertThrows(IllegalStateException.class, selected::markRejected);

        TopicProposal rejected = proposal(TopicProposalStatus.PROPOSED);
        rejected.markRejected();
        Assertions.assertEquals(TopicProposalStatus.REJECTED, rejected.getStatus());
        Assertions.assertThrows(IllegalStateException.class, rejected::markSelected);

        Assertions.assertThrows(IllegalStateException.class,
                () -> proposal(TopicProposalStatus.SELECTED).markSelected());
    }

    private TopicProposal proposal(TopicProposalStatus status) {
        return new TopicProposal(
                UUID.randomUUID(),
                "Example topic",
                "Example rationale",
                "Example angle",
                List.of(),
                status,
                true);
    }
}
