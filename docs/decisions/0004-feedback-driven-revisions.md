# ADR 0004: Poprawki na podstawie uwag, odczyt wersji i pobranie zaakceptowanego artykułu

- **Status:** Accepted
- **Data:** 2026-12-28

## Kontekst

ADR 0003 zakładał, że poprawki są wprowadzane poza panelem, a człowiek wgrywa
poprawiony plik Markdown jako nową wersję. ADR 0001 opisywał, że człowiek
wprowadza poprawki samodzielnie.

Klient zażądał innego przepływu: człowiek przekazuje wyłącznie uwagi do treści
wygenerowanej przez agenta, a zmiany są wprowadzane na ich podstawie. Nie ma
flow polegającego na wyciąganiu pliku z aplikacji i ponownym jego wgrywaniu.
Jedyną operacją na pliku ma być pobranie finalnej, zaakceptowanej wersji.
Edytor tekstu może zostać rozważony później.

## Decyzja

### Poprawki

1. Człowiek przekazuje uwagi w komentarzu decyzji `REQUEST_CHANGES`, która
   wskazuje konkretną `DraftVersion`. Decyzja wymaga ukończonych obu recenzji
   tej wersji.
2. Agent autorski (w fazie pierwszej atrapa) otrzymuje aktualny szkic i uwagi
   człowieka, a następnie tworzy nową, niezmienną `DraftVersion` o kolejnym
   numerze. Poprzednia wersja pozostaje niezmieniona w historii.
3. Nowa wersja wraca do `DRAFT_READY` i wymaga ponownego wykonania obu recenzji.
   Raporty dla starszej wersji pozostają w historii, ale nie są uznawane za
   aktualne.
4. W fazie pierwszej nie ma importu plików Markdown ani edycji treści w panelu.

### Wznowienie pracy i stany końcowe

- Po akceptacji człowiek może jawnie wznowić pracę, wysyłając decyzję
  `REQUEST_CHANGES` z uwagami dla zaakceptowanej wersji. Projekt przechodzi do
  `CHANGES_REQUESTED`, co natychmiast blokuje pobranie artykułu do czasu
  akceptacji nowszej wersji.
- `REJECTED` jest stanem końcowym projektu; wznowienie odrzuconego artykułu
  nie jest przewidziane.

### Odczyt

Backend udostępnia listę projektów, szczegóły projektu (wersje, recenzje i
historię zdarzeń) oraz treść dowolnej zapisanej wersji. Podgląd wersji nie jest
pobraniem ani publikacją.

### Pobranie

Pobranie pliku Markdown jest możliwe wyłącznie, gdy aktualna wersja projektu
ma status `APPROVED`. Aplikacja zapisuje zdarzenie pobrania z aktorem, czasem
i identyfikatorem wersji, ale nie przechowuje kopii pliku i nie publikuje
artykułu.

### Propozycje tematów

Ponowne uruchomienie generatora nie tworzy propozycji, której temat jest
identyczny z tematem istniejącej propozycji.

## Zmiany względem ADR 0003

| Metoda | Endpoint | Działanie |
| --- | --- | --- |
| `POST` | `/api/article-projects/{id}/draft-versions/revise` | tworzy nową wersję na podstawie aktualnego szkicu i uwag człowieka |
| `GET` | `/api/article-projects` | listuje projekty artykułów z filtrem statusu |
| `GET` | `/api/article-projects/{id}` | zwraca projekt, wersje, recenzje i historię zdarzeń |
| `GET` | `/api/article-projects/{id}/draft-versions/{versionId}` | zwraca treść wskazanej wersji |
| `POST` | `/api/article-projects/{id}/exports` | pobiera Markdown aktualnej, zaakceptowanej wersji; zapisuje tylko metadane zdarzenia |

Endpoint `/api/article-projects/{id}/draft-versions/import` z ADR 0003 zostaje
wycofany i nie będzie implementowany. Pozostałe endpointy ADR 0003 pozostają
bez zmian.

## Niezmienniki

- Uwagi człowieka są jedynym wejściem poprawek poza treścią aktualnej wersji;
  człowiek nie poprawia ani nie importuje pliku Markdown.
- Decyzja i rewizja wskazują konkretną `DraftVersion`.
- Nowa wersja unieważnia raporty i akceptację starszej wersji.
- Pobranie wymaga, aby aktualna wersja była zaakceptowana.
- Każda decyzja i każde pobranie są zapisywane w historii; historia nie
  przechowuje kopii Markdown.
- Reguły te egzekwuje backend.

## Testowanie

- Testy jednostkowe dozwolonych i niedozwolonych przejść statusów projektu
  artykułu i propozycji tematu.
- Testy API odczytu projektów, wersji i historii.
- Testy braku pobrania przed akceptacją oraz zapisu zdarzenia pobrania bez
  kopii treści.
- Test, że żądanie zmieniające stan bez tokenu CSRF jest odrzucane.

## Konsekwencje

- Atrapa rewizji w fazie pierwszej nie zmienia treści merytorycznie; dołącza
  uwagi do nowej wersji, aby można było sprawdzić przepływ i historię.
- Panel nie potrzebuje wgrywania plików ani edytora Markdown.
- Po podłączeniu rzeczywistego agenta wystarczy implementacja interfejsu
  autora; workflow i bramki pozostają bez zmian.
