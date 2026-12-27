# Editorial Studio

Osobna aplikacja do przygotowywania i weryfikacji artykułów. Projekt jest w
trakcie rozwoju; obecny szkielet backendu nie udostępnia jeszcze operacji
redakcyjnych ani uwierzytelniania i jest przeznaczony wyłącznie do lokalnego
developmentu.

## Wymagania

- Java 21

Maven jest dostarczany przez Maven Wrapper.

## Uruchomienie backendu

W Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Aplikacja nasłuchuje domyślnie na `http://localhost:8080`. Port można zmienić,
ustawiając zmienną środowiskową `SERVER_PORT`. Endpoint health jest dostępny
pod `http://localhost:8080/actuator/health`.

## Testy

```powershell
.\mvnw.cmd test
```
