# Rejestr decyzji projektowych

Ten katalog przechowuje istotne decyzje dotyczące produktu, architektury i
procesu redakcyjnego. Decyzje zapisujemy jako krótkie dokumenty ADR
(Architecture Decision Record), aby zachować ich kontekst i powody.

## Zasady

- Każdą nową decyzję zapisuj w osobnym pliku z kolejnym numerem, np.
  `0002-nazwa-decyzji.md`.
- Używaj daty w formacie `RRRR-MM-DD`.
- Nie usuwaj ani po cichu nie nadpisuj przyjętych decyzji. Jeśli decyzja się
  zmieni, dodaj nowy ADR i oznacz poprzedni jako `Superseded`, wskazując
  zastępujący go dokument.
- Uzgodnienia opisane w tym katalogu są decyzjami projektowymi. Nie zastępują
  historii działań użytkowników w działającej aplikacji — tę należy później
  zapisywać w jej bazie danych.

## Statusy

- `Proposed` — propozycja czeka na decyzję.
- `Accepted` — decyzja została przyjęta.
- `Rejected` — propozycja została odrzucona; zachowujemy ją dla kontekstu.
- `Superseded` — decyzję zastąpił nowszy ADR.

## Indeks

| ADR | Tytuł | Status | Data |
| --- | --- | --- | --- |
| [0001](0001-mvp-scope.md) | Zakres MVP systemu redakcyjnego | Superseded | 2026-12-27 |
| [0002](0002-phase-1-technology-stack.md) | Stos technologiczny dla fazy pierwszej | Accepted | 2026-12-27 |
| [0003](0003-editorial-workflow.md) | Workflow, model danych i API fazy pierwszej | Superseded | 2026-12-27 |
| [0004](0004-feedback-driven-revisions.md) | Poprawki na podstawie uwag, odczyt wersji i pobranie zaakceptowanego artykułu | Accepted | 2026-12-28 |

ADR 0001 i ADR 0003 są zastąpione przez ADR 0004 tylko w zakresie opisanym
w ich nagłówkach; pozostałe ustalenia w tych dokumentach obowiązują.
