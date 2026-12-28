package pl.softr.editorial.review;

import pl.softr.editorial.persistence.entity.DraftVersion;
import pl.softr.editorial.persistence.entity.ReviewType;

public interface ReviewAgent {
    ReviewType reviewType();

    ReviewResult review(DraftVersion draftVersion);
}
