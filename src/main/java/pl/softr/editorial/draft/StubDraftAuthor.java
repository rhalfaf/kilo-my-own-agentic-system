package pl.softr.editorial.draft;

import org.springframework.stereotype.Component;
import pl.softr.editorial.persistence.entity.DraftVersion;
import pl.softr.editorial.persistence.entity.TopicProposal;

import java.util.Arrays;
import java.util.stream.Collectors;

@Component
public class StubDraftAuthor implements DraftAuthor {
    @Override
    public DraftContent createDraft(TopicProposal topicProposal) {
        String markdown = """
                # %s

                > **Szkic demonstracyjny — treść wygenerowana przez atrapę autora.**
                > Nie jest to zweryfikowany ani gotowy do publikacji artykuł.

                ## Wprowadzenie

                Ten szkic przedstawia możliwy sposób rozwinięcia wybranego tematu.
                Jego celem jest sprawdzenie przepływu redakcyjnego, a nie dostarczenie
                zweryfikowanych informacji.

                ## Proponowany punkt widzenia

                %s

                ## Pytania do dalszego opracowania

                - Jakie przykłady najlepiej objaśnią temat czytelnikowi?
                - Które stwierdzenia wymagają sprawdzenia i wiarygodnych źródeł?
                - Jakie praktyczne wnioski powinny znaleźć się w zakończeniu?

                ## Podsumowanie

                Przed publikacją człowiek powinien uzupełnić szkic, zweryfikować
                wszystkie fakty i przeprowadzić wymagane przeglądy.
                """.formatted(topicProposal.getTopic(), topicProposal.getAngle());
        return new DraftContent(markdown, true);
    }

    @Override
    public DraftContent reviseDraft(DraftVersion currentDraft, String humanFeedback) {
        String quotedFeedback = Arrays.stream(humanFeedback.strip().split("\\R"))
                .map(line -> "> " + line)
                .collect(Collectors.joining("\n"));
        String revisionMarker = """

                ## Symulowana rewizja

                Atrapa autora otrzymała uwagi człowieka i utworzyła nową wersję
                do ponownego przeglądu. Ta atrapa nie wprowadza rzeczywistych
                zmian merytorycznych; tekst nadal wymaga pracy i weryfikacji.

                ### Uwagi przekazane do rewizji

                %s
                """.formatted(quotedFeedback);
        String markdown = currentDraft.getContentMarkdown() + revisionMarker;
        return new DraftContent(markdown, true);
    }
}
