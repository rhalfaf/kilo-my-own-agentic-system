package pl.softr.editorial.decision.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pl.softr.editorial.decision.HumanDecision;

import java.util.UUID;

public record HumanDecisionRequest(
        @NotNull UUID draftVersionId,
        @NotNull HumanDecision decision,
        @Size(max = 2000) String comment) {
}
