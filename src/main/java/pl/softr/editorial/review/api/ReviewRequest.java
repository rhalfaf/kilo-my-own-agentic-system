package pl.softr.editorial.review.api;

import jakarta.validation.constraints.NotNull;
import pl.softr.editorial.persistence.entity.ReviewType;

public record ReviewRequest(@NotNull ReviewType reviewType) {
}
