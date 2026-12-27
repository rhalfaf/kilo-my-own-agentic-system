# ADR 0002: Stos technologiczny dla fazy pierwszej

- **Status:** Accepted
- **Data:** 2026-12-27

## Założenie dotyczące fazy pierwszej

Na potrzeby tego zestawienia faza pierwsza oznacza fundament aplikacji i
działający przepływ redakcyjny: zapis tematów i wersji tekstu, przeglądy,
decyzje człowieka oraz eksport Markdown. Integracje z rzeczywistymi modelami
językowymi i wyszukiwaniem źródeł zostają na późniejszy etap. Uzgodniono, że w
fazie pierwszej workflow będzie używał atrap usług agentowych i przykładowych,
deterministycznych odpowiedzi.

Wybór dostawcy modelu i wyszukiwania źródeł nie jest więc blokadą dla rozpoczęcia
prac nad fundamentem aplikacji.

## Przyjęty stos i architektura

Przyjmujemy modularny monolit, bez mikroserwisów:

- frontend Angular jako osobna aplikacja SPA;
- jeden backend Spring Boot udostępniający REST API i egzekwujący przejścia
  procesu;
- osobna baza PostgreSQL dla systemu redakcyjnego;
- lokalne środowisko developerskie uruchamiane przez Docker Compose.

Przyjmujemy Java 21 oraz technologie backendu i frontendu wymienione poniżej.
Wersje głównych narzędzi należy dobrać i przypiąć przy rozpoczęciu implementacji,
preferując zgodność z używanym już blogiem, aby ograniczyć różnice
technologiczne. Nie oznacza to współdzielenia kodu, bazy ani wdrożenia z blogiem.

## Zależności backendu

| Zależność | Zakres | Powód |
| --- | --- | --- |
| Spring Boot Web | produkcyjny | REST API dla panelu redakcyjnego |
| Spring Boot Validation | produkcyjny | walidacja żądań i metadanych artykułów |
| Spring Boot Data JPA | produkcyjny | zapis stanu procesu, wersji i decyzji |
| Spring Boot Security | produkcyjny | ochrona panelu i endpointów administracyjnych |
| Spring Boot Actuator | produkcyjny | healthcheck i podstawowa gotowość aplikacji |
| PostgreSQL JDBC driver | runtime | połączenie z osobną bazą aplikacji |
| Flyway Core i moduł PostgreSQL | runtime | wersjonowane migracje schematu |
| Spring Boot Starter Test | test | testy jednostkowe i integracyjne backendu |
| Spring Security Test | test | testy uwierzytelniania i autoryzacji |
| Testcontainers JUnit i PostgreSQL | test | testy integracyjne na rzeczywistym PostgreSQL |

Wersje Spring Boot, Flyway i Testcontainers powinny być zarządzane przez
odpowiednie BOM-y, bez ręcznego przypinania wersji każdej zależności.
Konkretny mechanizm uwierzytelniania produkcyjnego pozostaje do osobnej decyzji;
zależność Spring Security jest potrzebna od początku, ale sama w sobie nie
rozstrzyga wyboru logowania.

## Zależności frontendu

| Technologia / pakiet | Zakres | Powód |
| --- | --- | --- |
| Angular: core, common, router, forms, platform-browser | produkcyjny | panel tematów, szkiców, raportów i akceptacji |
| RxJS | produkcyjny | obsługa żądań HTTP i stanu asynchronicznych zadań |
| TypeScript | budowanie | typowany kod frontendu |
| Angular CLI i builder | developerski/build | serwer developerski i optymalizowany build |
| `marked` | opcjonalny | podgląd Markdown; nie jest potrzebny do samego eksportu |

Node.js i npm należy przypiąć do zgodnych wersji, utrzymywać `package-lock.json`
i używać `npm ci` w buildach. Jeżeli podgląd Markdown zostanie dodany, treść
trzeba renderować bez wykonywania surowego HTML i z sanitizacją.

## Narzędzia developerskie i testy

- Maven Wrapper, aby build nie zależał od lokalnie zainstalowanej wersji Maven.
- Docker Compose z PostgreSQL do lokalnego developmentu.
- Testy backendu, w tym testy integracyjne migracji i przepływów akceptacji.
- Testy komponentów/usług Angulara dla podstawowych widoków i formularzy.
- CI powinno uruchamiać testy backendu oraz build/test frontendu.

Dockerfile produkcyjny i docelowa konfiguracja hostingu można dodać po
ustabilizowaniu lokalnego pionowego przepływu.

## Granice fazy pierwszej

W pierwszej fazie nie dodajemy:

- SDK konkretnego dostawcy LLM ani frameworka agentowego;
- zewnętrznego API wyszukiwania i pobierania źródeł;
- Redis, RabbitMQ, Kafka ani osobnej kolejki zadań;
- Temporal w fazie pierwszej; jego przydatność ocenimy ponownie w późniejszej
  fazie, gdy pojawią się rzeczywiste, długotrwałe przebiegi agentowe;
- bazy wektorowej, RAG ani mikroserwisów.

Backend powinien zdefiniować wąskie interfejsy dla generowania tematów,
tworzenia szkicu, przeglądu redakcyjnego i fact-checku. W fazie pierwszej
implementacje testowe mogą zwracać deterministyczne przykładowe wyniki. Dzięki
temu można sprawdzić workflow i bramki akceptacji bez kluczy API oraz kosztów
wywołań modeli. Integracje zewnętrzne wybierzemy w osobnej decyzji.

PostgreSQL pozostaje źródłem stanu procesu; dla zakładanego wolumenu MVP nie ma
na tym etapie uzasadnienia dla osobnego brokera wiadomości.

## Otwarte decyzje

1. Który dostawca modeli i wyszukiwania źródeł zostanie użyty w kolejnej fazie?
2. Jaki mechanizm logowania będzie używany poza środowiskiem lokalnym?
3. Czy podgląd Markdown jest wymagany już w pierwszym panelu?

## Konsekwencje decyzji

- Można rozpocząć pracę nad modelem domenowym, API, panelem i testami bez
  uzależniania projektu od konkretnego dostawcy AI.
- Przepływ oraz ludzkie bramki akceptacji będą testowalne przed podłączeniem
  agentów.
- Po wyborze dostawcy trzeba będzie dodać jego integrację i sekrety środowiskowe,
  ale nie powinno to wymagać zmiany podstawowego workflow.
