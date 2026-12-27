package pl.softr.editorial.topic;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class StubTopicProposalGenerator implements TopicProposalGenerator {
    @Override
    public List<TopicProposalSuggestion> generate() {
        return List.of(
                new TopicProposalSuggestion(
                        "Jak planować długie projekty w małych zespołach",
                        "Temat dotyczy częstego problemu organizacyjnego i pozwala przedstawić "
                                + "praktyczne metody pracy.",
                        "Skupić się na prostych rytuałach planowania, a nie na konkretnym narzędziu.",
                        List.of()),
                new TopicProposalSuggestion(
                        "Co zrobić, gdy projekt utknął mimo regularnych spotkań",
                        "Propozycja rozwija temat komunikacji zespołowej przez pryzmat "
                                + "rozpoznawania blokad.",
                        "Pokazać sygnały ostrzegawcze i przykładową rozmowę o przeszkodach.",
                        List.of()),
                new TopicProposalSuggestion(
                        "Dokumentacja, która pomaga zespołowi zamiast spowalniać pracę",
                        "Temat łączy praktyczne wskazówki z decyzjami o tym, co warto "
                                + "zapisywać.",
                        "Porównać krótkie zapisy decyzji z rozbudowaną dokumentacją procesu.",
                        List.of()));
    }
}
