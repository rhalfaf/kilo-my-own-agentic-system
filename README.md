# Editorial Studio

Osobna aplikacja do przygotowywania i weryfikacji artykułów. Projekt jest w
trakcie rozwoju; backend obsługuje obecnie propozycje tematów, szkic i
symulowane recenzje. Wyniki atrap nie są zweryfikowane i wymagają decyzji
człowieka.

## Wymagania

- Java 21
- Docker z Docker Compose

Maven jest dostarczany przez Maven Wrapper.

## Uruchomienie lokalne

Uruchom PostgreSQL:

```powershell
docker compose up -d
```

Następnie uruchom backend (Windows):

```powershell
$env:EDITORIAL_ADMIN_USERNAME = "admin"
$env:EDITORIAL_ADMIN_PASSWORD = "ustaw-lokalne-haslo"
.\mvnw.cmd spring-boot:run
```

Backend jest domyślnie dostępny tylko lokalnie pod `http://localhost:8080`;
health check jest pod
`http://localhost:8080/actuator/health`. Dane połączenia z bazą i port aplikacji
można nadpisać zmiennymi `DATABASE_URL`, `DATABASE_USERNAME`,
`DATABASE_PASSWORD`, `SERVER_PORT` i `SERVER_ADDRESS`. Backend wymaga też ustawienia
`EDITORIAL_ADMIN_USERNAME` i `EDITORIAL_ADMIN_PASSWORD`; służą one do lokalnego
uwierzytelniania HTTP Basic. Domyślne dane bazy są przeznaczone wyłącznie do
lokalnego developmentu.

API wymaga zalogowania. Przed żądaniami zmieniającymi stan pobierz
token CSRF przez `GET /api/csrf` i odeślij go w nagłówku wskazanym w odpowiedzi.
Po wybraniu propozycji pierwszą wersję szkicu można utworzyć przez
`POST /api/article-projects/{id}/draft-versions/generate`; wynik jest atrapą
oznaczoną jako symulowana i nie powinien być publikowany.

Recenzje można uruchomić przez
`POST /api/article-projects/{id}/reviews` z `{"reviewType":"EDITORIAL"}` lub
`{"reviewType":"FACT_CHECK"}`. Każdy raport jest zapisany przy aktualnej
wersji i oznaczony jako symulowany. Dopiero po obu recenzjach projekt przechodzi
do `AWAITING_HUMAN_REVIEW`. Raporty można pobrać przez
`GET /api/article-projects/{id}/reviews`.

Człowiek może wtedy wysłać decyzję przez
`POST /api/article-projects/{id}/decisions`, podając `draftVersionId` oraz
`decision`: `APPROVE`, `REJECT` lub `REQUEST_CHANGES`. Żądanie zmian wymaga
komentarza. Akceptacja nie publikuje artykułu.

## Testy

```powershell
.\mvnw.cmd test
```

Test integracyjny uruchamia PostgreSQL w Testcontainers i sprawdza wykonanie
migracji Flyway. Po zakończeniu pracy zatrzymaj bazę poleceniem
`docker compose down`; dane zostaną zachowane w wolumenie.
