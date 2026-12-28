package pl.softr.editorial.review;

import org.springframework.stereotype.Component;
import pl.softr.editorial.persistence.entity.DraftVersion;
import pl.softr.editorial.persistence.entity.ReviewType;

import java.util.List;
import java.util.Map;

@Component
public class StubFactCheckAgent implements ReviewAgent {
    @Override
    public ReviewType reviewType() {
        return ReviewType.FACT_CHECK;
    }

    @Override
    public ReviewResult review(DraftVersion draftVersion) {
        Map<String, Object> report = Map.of(
                "summary", "Atrapa fact-checku nie zweryfikowała faktów ani źródeł. "
                        + "Treść wymaga rzeczywistej weryfikacji przez człowieka.",
                "findings", List.of(Map.of(
                        "category", "VERIFICATION_REQUIRED",
                        "severity", "CAUTION",
                        "status", "NOT_VERIFIED",
                        "title", "Brak rzeczywistej weryfikacji",
                        "details", "Nie sprawdzono twierdzeń ani wiarygodności źródeł.",
                        "recommendation", "Zweryfikuj każde twierdzenie na podstawie "
                                + "wiarygodnych źródeł.",
                        "sourceReferences", List.of())),
                "verifiedClaims", 0);
        return new ReviewResult(report, true);
    }
}
