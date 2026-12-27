# Editorial Studio

Osobna aplikacja do przygotowywania i weryfikacji artykułów. Projekt jest w
trakcie rozwoju; obecny szkielet backendu nie udostępnia jeszcze operacji
redakcyjnych ani uwierzytelniania i jest przeznaczony wyłącznie do lokalnego
developmentu.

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
.\mvnw.cmd spring-boot:run
```

Aplikacja nasłuchuje domyślnie na `http://localhost:8080`; health check jest pod
`http://localhost:8080/actuator/health`. Dane połączenia z bazą i port aplikacji
można nadpisać zmiennymi `DATABASE_URL`, `DATABASE_USERNAME`,
`DATABASE_PASSWORD` i `SERVER_PORT`. Domyślne dane bazy są przeznaczone wyłącznie
do lokalnego developmentu.

## Testy

```powershell
.\mvnw.cmd test
```

Test integracyjny uruchamia PostgreSQL w Testcontainers i sprawdza wykonanie
migracji Flyway. Po zakończeniu pracy zatrzymaj bazę poleceniem
`docker compose down`; dane zostaną zachowane w wolumenie.
