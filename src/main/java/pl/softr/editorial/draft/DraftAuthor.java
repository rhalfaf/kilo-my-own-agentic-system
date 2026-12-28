package pl.softr.editorial.draft;

import pl.softr.editorial.persistence.entity.TopicProposal;

public interface DraftAuthor {
    DraftContent createDraft(TopicProposal topicProposal);
}
