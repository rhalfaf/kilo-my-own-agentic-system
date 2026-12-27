package pl.softr.editorial.topic.api;

import jakarta.validation.constraints.Size;

public record RejectTopicProposalRequest(@Size(max = 2000) String comment) {
}
