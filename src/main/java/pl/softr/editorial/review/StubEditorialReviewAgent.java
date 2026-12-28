package pl.softr.editorial.review;

import org.springframework.stereotype.Component;
import pl.softr.editorial.persistence.entity.DraftVersion;
import pl.softr.editorial.persistence.entity.ReviewType;

import java.util.List;
import java.util.Map;

@Component
public class StubEditorialReviewAgent implements ReviewAgent {
    @Override
    public ReviewType reviewType() {
        return ReviewType.EDITORIAL;
    }

    @Override
    public ReviewResult review(DraftVersion draftVersion) {
        Map<String, Object> report = Map.of(
                "summary", "Symulowany przegląd redakcyjny. Raport wymaga oceny człowieka.",
                "findings", List.of(
                        Map.of(
                                "category", "STRUCTURE",
                                "severity", "SUGGESTION",
                                "title", "Doprecyzuj główną tezę",
                                "details", "Sprawdź, czy cel artykułu jest jasno przedstawiony "
                                        + "we wprowadzeniu.",
                                "recommendation", "Sformułuj krótką tezę i powiąż z nią sekcje.",
                                "sourceReferences", List.of()),
                        Map.of(
                                "category", "READABILITY",
                                "severity", "SUGGESTION",
                                "title", "Zweryfikuj płynność tekstu",
                                "details", "Przejrzyj przejścia między sekcjami i usuń "
                                        + "powtórzenia.",
                                "recommendation", "Oceń tekst podczas redakcji z myślą "
                                        + "o docelowym czytelniku.",
                                "sourceReferences", List.of())),
                "reviewedDraftCharacters", draftVersion.getContentMarkdown().length());
        return new ReviewResult(report, true);
    }
}
