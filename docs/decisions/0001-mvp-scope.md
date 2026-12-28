# ADR 0001: Zakres MVP systemu redakcyjnego

- **Status:** Superseded
- **Data:** 2026-12-27
- **Zastąpiony przez:** [ADR 0004](0004-feedback-driven-revisions.md) w zakresie
  punktu 5 procesu: człowiek nie wprowadza poprawek samodzielnie, tylko przekazuje
  uwagi, na podstawie których agent tworzy nową wersję. Pozostały zakres MVP
  pozostaje aktualny.

## Kontekst

System redakcyjny powstaje jako osobna aplikacja, niezależna od bloga
napoboczu.pl. Ma wspierać przygotowywanie artykułów z pomocą agentów AI, ale
ostateczna kontrola nad tematami i publikacją ma pozostać po stronie człowieka.

## Decyzja

MVP obejmuje następujący proces:

1. Agent proponuje tematy artykułów wraz z uzasadnieniem i możliwymi źródłami.
2. Człowiek wybiera temat. Dopiero po tym wyborze system może rozpocząć
   generowanie artykułu.
3. Agent autorski przygotowuje szkic.
4. Szkic przechodzi przez dwa oddzielne etapy:
   - przegląd redakcyjny, obejmujący konstrukcję, zrozumiałość, powtórzenia,
     neutralność tonu i poprawność językową;
   - fact-check, sprawdzający istotne daty, nazwy, liczby i twierdzenia oraz
     wskazujący bezpośrednie źródła i nierozstrzygnięte wątpliwości.
5. Człowiek przegląda tekst i wyniki weryfikacji, wprowadza poprawki oraz
   podejmuje ostateczną decyzję o akceptacji albo odrzuceniu.
6. Zaakceptowany tekst można wyeksportować jako plik Markdown. Publikacja
   następuje poza systemem redakcyjnym, przez zwykły proces zmian i wdrożenia
   bloga.

Agent nie może samodzielnie wybierać tematu, zatwierdzać tekstu, scalać zmian ani
publikować artykułu. Wynik fact-checku jest materiałem pomocniczym, a nie
gwarancją prawdziwości.

Eksportowany artykuł ma być napisany własnymi słowami, zawierać wymagane
metadane (`slug`, `title`, `excerpt`, `publishedAt`, `updatedAt`) oraz sekcję
`## Źródła i dalsza lektura` z bezpośrednimi linkami do wykorzystanych
materiałów.

## Poza zakresem MVP

- Automatyczna publikacja albo wdrażanie artykułów.
- Automatyczne scalanie pull requestów.
- Bezpośredni zapis agentów do produkcyjnej bazy lub katalogu publikowanych
  wpisów bloga.
- Pełna automatyzacja procesu bez decyzji człowieka.

Tworzenie pull requestów może zostać rozważone później, ale nie może omijać
akceptacji człowieka ani automatycznie scalać zmian.

## Konsekwencje

- System musi wymuszać wybór tematu i końcową akceptację jako osobne decyzje
  człowieka.
- Wynik każdego etapu powinien być widoczny do sprawdzenia; weryfikacja faktów
  musi pokazywać powiązanie twierdzeń ze źródłami i jawnie sygnalizować braki.
- Artykuł nie może trafić do eksportu jako zaakceptowany, dopóki człowiek nie
  zatwierdzi konkretnej wersji tekstu.
- MVP może zacząć od ręcznego pobierania Markdown; integracja z repozytorium
  bloga nie jest wymagana do pierwszej wersji.
- Wybór frameworków, dostawców modeli AI i wyszukiwania źródeł pozostaje do
  osobnej decyzji.
