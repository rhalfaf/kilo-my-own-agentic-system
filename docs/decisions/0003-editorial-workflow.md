# ADR 0003: Workflow, model danych i API fazy pierwszej

- **Status:** Superseded
- **Data:** 2026-12-27
- **Zastąpiony przez:** [ADR 0004](0004-feedback-driven-revisions.md) w zakresie
  sposobu wprowadzania poprawek, pobierania i odczytu wersji oraz powiązanych
  endpointów API. Pozostała treść (statusy, model danych, pozostałe niezmienniki)
  pozostaje aktualna.

## Kontekst

Zakres MVP i stos technologiczny są przyjęte w ADR 0001 i ADR 0002. Faza
pierwsza używa atrap agentów, ale powinna już wymuszać pełny proces redakcyjny,
zachowywać historię wersji i decyzji oraz umożliwiać eksport Markdown dopiero po
akceptacji człowieka.

## Workflow

### Propozycja tematu

Propozycja tematu ma status:

- `PROPOSED` — oczekuje na decyzję człowieka;
- `SELECTED` — wybrana przez człowieka;
- `REJECTED` — odrzucona przez człowieka.

Wybranie propozycji tworzy odrębny projekt artykułu (`ArticleProject`).
Agent nie może sam zmienić statusu propozycji na `SELECTED`.

### Artykuł

Status projektu artykułu:

- `TOPIC_SELECTED` — temat wybrano, nie ma jeszcze szkicu;
- `DRAFT_READY` — istnieje aktualna wersja szkicu;
- `IN_REVIEW` — trwa przegląd redakcyjny lub fact-check;
- `AWAITING_HUMAN_REVIEW` — oba wymagane raporty istnieją dla aktualnej wersji;
- `CHANGES_REQUESTED` — człowiek zażądał poprawek;
- `APPROVED` — człowiek zaakceptował konkretną wersję;
- `REJECTED` — człowiek odrzucił artykuł.

Przejścia:

1. Człowiek wybiera temat — powstaje `ArticleProject` w stanie `TOPIC_SELECTED`.
2. Atrapa autora tworzy szkic — zapisywana jest nowa, niezmienna
   `DraftVersion`, a projekt przechodzi do `DRAFT_READY`. Panel nie udostępnia
   edytora Markdown.
3. Atrapy przeglądu redakcyjnego i fact-checku tworzą osobne raporty przypięte
   do konkretnej wersji projektu. Podczas pracy co najmniej jednego przeglądu
   status wynosi `IN_REVIEW`.
4. Po ukończeniu obu przeglądów projekt przechodzi do `AWAITING_HUMAN_REVIEW`.
   Wyniki przeglądów są wskazówkami; to człowiek decyduje, czy wymagają zmian.
5. Człowiek może zaakceptować wersję, odrzucić artykuł lub zażądać poprawek.
6. Poprawki są wprowadzane poza panelem. Człowiek przekazuje poprawiony plik
   Markdown do importu; import zawsze tworzy nową wersję. Wymaga ona ponownego
   wykonania obu przeglądów, a raporty dla poprzedniej wersji nie są uznawane za
   aktualne.
7. Eksport aktualnej, zaakceptowanej wersji jest pobraniem pliku Markdown.
   Aplikacja nie przechowuje osobnej kopii eksportu i nie publikuje artykułu.

Jeżeli człowiek chce zmienić tekst po akceptacji, musi jawnie wznowić pracę.
Poprawiony plik jest importowany jako nowa wersja, unieważnia poprzednią
akceptację i wymaga ponownych przeglądów.

### Oznaczenie atrap

Każdy wynik atrapowego agenta musi być wyraźnie oznaczony jako symulowany.
Raport fact-checku z atrap nie może sugerować, że fakty zostały sprawdzone ani
że wskazane źródła są rzeczywistym dowodem. Atrapy służą do sprawdzania
interfejsu i przejść procesu.

## Model danych

Identyfikatory mogą być UUID, a daty i czasy przechowywane w UTC.

| Encja | Odpowiedzialność i kluczowe dane |
| --- | --- |
| `TopicProposal` | temat, uzasadnienie, kąt ujęcia, propozycje źródeł, status i czas utworzenia |
| `ArticleProject` | wybrana propozycja, status procesu, aktualna wersja szkicu i daty utworzenia/zmiany |
| `DraftVersion` | numer wersji, treść Markdown, `creatorType` (`HUMAN` lub `AGENT`) i czas utworzenia; treść wersji jest niezmienna |
| `ReviewRun` | rodzaj przeglądu (`EDITORIAL` lub `FACT_CHECK`), wskazana wersja, status, ustrukturyzowany raport i znacznik `simulated` |
| `WorkflowEvent` | historia wyboru tematu, decyzji człowieka, wznowień pracy i eksportów; aktor, czas, akcja, komentarz i opcjonalny identyfikator wersji |

Raport `ReviewRun` zawiera podsumowanie i listę zera lub większej liczby
ustrukturyzowanych ustaleń. Każde ustalenie może zawierać zero lub więcej
odniesień do źródeł. Ustalenia i źródła są częścią struktury raportu, a nie
osobnymi encjami w modelu fazy pierwszej. Raport i decyzja człowieka wskazują
konkretną `DraftVersion`.

## API

Endpointy są prywatne i wymagają uwierzytelnienia. Operacje, które zmieniają
stan, dodatkowo sprawdzają uprawnienia i aktualny stan procesu po stronie
backendu.

| Metoda | Endpoint | Działanie |
| --- | --- | --- |
| `POST` | `/api/topic-proposals/generate` | uruchamia atrapę tworzącą propozycje |
| `GET` | `/api/topic-proposals` | listuje i filtruje propozycje |
| `POST` | `/api/topic-proposals/{id}/select` | człowiek wybiera temat i tworzy projekt artykułu |
| `POST` | `/api/topic-proposals/{id}/reject` | człowiek odrzuca propozycję |
| `GET` | `/api/article-projects` | listuje projekty artykułów |
| `GET` | `/api/article-projects/{id}` | zwraca projekt, wersje, raporty i historię zdarzeń |
| `POST` | `/api/article-projects/{id}/draft-versions/import` | importuje plik Markdown poprawiony poza panelem i tworzy nową wersję |
| `POST` | `/api/article-projects/{id}/draft-versions/generate` | uruchamia atrapę autora i zapisuje nową wersję |
| `POST` | `/api/article-projects/{id}/reviews` | uruchamia wskazany przegląd dla aktualnej wersji |
| `POST` | `/api/article-projects/{id}/decisions` | człowiek akceptuje, odrzuca lub żąda poprawek dla wskazanej wersji |
| `POST` | `/api/article-projects/{id}/exports` | pobiera Markdown wyłącznie dla zaakceptowanej wersji; zapisuje tylko metadane zdarzenia, nie kopię pliku |

Żądania i odpowiedzi używają DTO, a nie bezpośrednio encji JPA. Panel umożliwia
podgląd i pobieranie wersji, ale nie edycję treści.

## Niezmienniki

- Artykuł nie może powstać przed ludzkim wyborem tematu.
- Tylko człowiek może wybrać lub odrzucić temat oraz zaakceptować albo odrzucić
  artykuł.
- Akceptacja wskazuje konkretny identyfikator wersji.
- Do akceptacji wymagane są oba rodzaje raportu dla tej samej aktualnej wersji.
- Nowa wersja unieważnia raporty i akceptację starszej wersji.
- Eksport wymaga akceptacji aktualnej wersji.
- Każda ludzka decyzja i zdarzenie pobrania są zapisywane w historii; historia
  eksportu nie przechowuje kopii Markdown.
- Reguły te egzekwuje backend; ukrycie przycisku w interfejsie nie jest kontrolą
  dostępu ani walidacją procesu.

## Testowanie

- Testy jednostkowe dla dozwolonych i niedozwolonych przejść statusów.
- Testy dla niezmienników wersjonowania, przeglądów, akceptacji i eksportu.
- Testy importu poprawionego pliku Markdown oraz braku edycji w panelu.
- Testy integracyjne z PostgreSQL i Flyway.
- Testy API potwierdzające, że nieautoryzowany klient i atrapa agenta nie mogą
  wykonać decyzji zarezerwowanych dla człowieka.
- Testy frontendu dla widoczności statusów i dostępnych akcji.

## Otwarte kwestie

1. Jaki identyfikator aktora zapisujemy w `WorkflowEvent`, biorąc pod uwagę, że
   mechanizm logowania pozostaje do ustalenia?
