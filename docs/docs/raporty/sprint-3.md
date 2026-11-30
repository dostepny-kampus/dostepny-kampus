# Raport „Sprint 3”: serwer i komunikacja przez API

| | |
| --- | --- |
| Projekt | **Dostępny Kampus** — aplikacja na Androida i serwer, które pokazują, jak wejść do budynków PWr bez barier, i pozwalają zgłaszać nowe bariery |
| Kurs | Mobilne systemy informatyczne — Projekt (W04IST-SM0302G), dr inż. Zbigniew Telec |
| Zespół | Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko |
| Etap kursu | Tydzień 7–8, Sprint 3: backend, komunikacja API |
| Okres prac | 01–08.11.2026 |
| Stan opisany w raporcie | [tag `sprint-3`, 08.11.2026](https://github.com/dostepny-kampus/dostepny-kampus/tree/sprint-3) |

Serwer trzyma budynki i wejścia w bazie przestrzennej, przyjmuje zgłoszenia z kontrolą wersji i przechowuje zdjęcia. Aplikacja pobiera budynki z serwera, a bez internetu korzysta z kopii w telefonie. Wysyłka zgłoszeń z kolejką i ponawianiem jest gotowa w kodzie, ale na koniec sprintu żaden ekran nie pozwalał jeszcze wysłać zgłoszenia. Ekrany podłączyliśmy w Sprincie 4.

## 1. Co sprint miał dać i co dał

„Dostępne” znaczy: osoba może tego użyć w aplikacji. „W kodzie” znaczy: działa i ma testy, ale żaden ekran jeszcze tego nie uruchamia.

| Zadanie | Wynik | Stan |
| --- | --- | --- |
| Budynki na serwerze | lista, karta budynku z wejściami i podpowiedź najbliższego budynku, z danych w bazie | dostępne: lista i karta; podpowiedź w kodzie |
| Import budynków do bazy | 95 budynków i 72 wejścia z pliku OpenStreetMap trafiają do bazy przy starcie serwera | zrobione |
| Zgłoszenia z wersją | zapis, odczyt i edycja; przy konflikcie wersji serwer odrzuca zapis i oddaje aktualną wersję | w kodzie |
| Zdjęcia | zapis i odczyt zdjęć zgłoszeń w magazynie zgodnym z S3 | w kodzie |
| Klient API w aplikacji | pobieranie budynków z serwera | dostępne |
| Kopia danych w telefonie | baza Room z kopią listy budynków i datą pobrania | dostępne |
| Kolejka i automatyczna wysyłka | zgłoszenie czeka w telefonie i wychodzi samo, gdy wróci sieć | w kodzie |
| Testy na emulatorze | ścieżka mapa → karta budynku → „Którędy wejść” na Androidzie 8 i 16 w CI | zrobione |

## 2. Serwer

![Diagram modułów serwera i zależności między nimi](../_generated/moduly-serwera-zaleznosci.svg)

*Rysunek 1. Moduły serwera, stan aktualny. Każdy moduł ma jeden temat, a Spring Modulith i testy ArchUnit pilnują, żeby moduły nie sięgały do swojego wnętrza.*

### Operacje API

Kontrakt API (OpenAPI) opisuje 21 ścieżek. Na koniec sprintu serwer obsługiwał 9 operacji:

| Operacja | Co robi |
| --- | --- |
| `GET /buildings` | lista budynków z konturami |
| `GET /buildings/{symbol}` | karta budynku z wejściami; przy każdym wejściu oznaczenie, data i źródło |
| `GET /buildings/locate?lat=…&lon=…` | najbliższy budynek w promieniu 50 m od punktu |
| `POST /submissions` | nowe zgłoszenie; identyfikator nadaje telefon, więc ponowne wysłanie nie tworzy duplikatu |
| `GET /submissions`, `GET /submissions/{id}` | lista i odczyt zgłoszeń |
| `PUT /submissions/{id}` | edycja; gdy ktoś zmienił zgłoszenie wcześniej, serwer odpowiada `409 Conflict` z aktualną wersją |
| `PUT`, `GET /submissions/{id}/photos/{photoId}` | zapis i odczyt zdjęcia |

Błędy serwer zwraca w jednym formacie (`application/problem+json`, RFC 9457), więc aplikacja rozpoznaje je bez zgadywania. Test sprawdza, że trasy i odpowiedzi serwera zgadzają się z kontraktem API.

### Dane

![Diagram bazy danych serwera według modułów: budynki, wejścia, piętra i sale; zgłoszenia i zdjęcia; znaczniki obejrzanych pięter; wyniki synchronizacji](../_generated/baza.svg)

*Rysunek 2. Dane serwera, stan aktualny. W tym sprincie powstały tabele budynków, wejść i zgłoszeń oraz magazyn zdjęć; piętra, sale, ścieżki, znaczniki obchodu i dane weryfikacji doszły później.*

- **PostGIS** przechowuje kontury i punkty w układzie WGS84 i liczy odległości. Pytanie „który budynek jest najbliżej” to jedno zapytanie do bazy.
- **Zgłoszenie** ma numer wersji, który rośnie przy każdej edycji. To podstawa wykrywania konfliktów, gdy dwie osoby zmienią to samo zgłoszenie bez internetu.
- **Zdjęcia** leżą poza bazą, w magazynie zgodnym z S3. Serwer usuwa z nich metadane, np. pozycję GPS i model telefonu, i przyjmuje pliki do 5 MB.
- **Migracje Flyway** (V1–V4) tworzą schemat bazy i ładują budynki. Każda baza, także w testach i na laptopie do pokazu, ma ten sam schemat.

### Decyzje

| Decyzja | Dlaczego |
| --- | --- |
| Import budynków migracją bazy, a nie osobnym narzędziem | ten sam plik danych trafia do każdej bazy automatycznie, bez ręcznego kroku przy wdrożeniu |
| RustFS zamiast MinIO jako magazyn zdjęć | obrazów MinIO nie dało się już pobrać z Docker Hub ani z quay.io, co sprawdziliśmy 3 listopada 2026. RustFS działa z tym samym protokołem S3. Uruchamia się tak samo, więc kod serwera się nie zmienił |
| Testy integracyjne z prawdziwą bazą w kontenerze (Testcontainers) | zapytania przestrzenne sprawdzamy na PostGIS, a nie na bazie zastępczej |

## 3. Aplikacja

![Arkusz wejścia do budynku A-1: dostępne, zalecane, dane z planów PWr ze stanem z 18.12.2023, szerokość drzwi 120 cm, winda ok. 30 m od wejścia](obrazy/app-wejscie.png)

*Rysunek 3. Dane wejścia, które aplikacja pobiera z serwera; zrzut z emulatora w aktualnej wersji.*

Skąd aplikacja bierze budynki: najpierw pyta serwer. Gdy serwer nie odpowiada, bierze kopię z bazy w telefonie i pokazuje datę jej pobrania. Gdy kopii jeszcze nie ma, np. przy pierwszym uruchomieniu bez internetu, korzysta z pliku dołączonego do aplikacji, więc mapa nie jest pusta.

Zgłoszenie zapisuje się najpierw w telefonie (Room), a zadanie w tle (WorkManager) wysyła kolejkę od najstarszego wpisu, gdy jest sieć, i ponawia próbę po błędzie. Ta część działała w testach, ale ekrany zgłoszeń nie były jeszcze do niej podłączone.

Powstał też ekran pomiaru pozycji. Aplikacja przez 30 s uśrednia odczyty z odbiornika GNSS, pokazuje dokładność, satelity według systemów i mapę nieba, a potem podpowiada budynek. Na koniec sprintu ekran był gotowy, ale nie prowadziło do niego żadne przejście w aplikacji.

## 4. Jak sprawdziliśmy wynik

- Testy serwera działają na prawdziwej bazie PostGIS w kontenerze.
- Doszły **testy na emulatorze** w CI, na Androidzie 8 (API 26) i 16 (API 36). Sprawdzają wyszukanie budynku, kartę, „Którędy wejść” i przejście z listy do karty. Już pierwszy przebieg znalazł błąd: na Androidzie 8 mapa na grafice Vulkan zamykała aplikację, więc przełączyliśmy ją na OpenGL ES.
- Testy nie obejmowały wysłania zgłoszenia, bo żaden ekran go jeszcze nie wysyłał.

## 5. Podział pracy

| Osoba | Czym się zajmowała |
| --- | --- |
| Vladyslav Yevkov | serwer: budynki, zgłoszenia z wersją, zdjęcia, zgodność z kontraktem; klient API i kopia danych w aplikacji; testy na emulatorze |
| Myroslav Hryniuka | baza w telefonie z kolejką zgłoszeń, ekran „Którędy wejść”, formularz bariery, decyzje ADR o imporcie budynków i magazynie zdjęć, raporty Sprintu 2 i 3 |
| Yevhenii Lukianenko | ekran pomiaru pozycji: odczyty GNSS, uśrednianie przez 30 s, satelity według systemów, mapa nieba, podpowiedź budynku; wysyłka kolejki przy starcie aplikacji |

## Słownik

| Pojęcie | Znaczenie |
| --- | --- |
| PostGIS | rozszerzenie PostgreSQL do danych geograficznych |
| Flyway | narzędzie, które wersjonuje schemat bazy danych |
| S3, RustFS, MinIO | protokół magazynu plików i dwa serwery, które go obsługują |
| Room, WorkManager | biblioteki Androida: baza w telefonie i zadania w tle |
| `409 Conflict` | odpowiedź HTTP „ktoś zmienił te dane przed tobą” |
| GNSS | systemy nawigacji satelitarnej (GPS, Galileo, GLONASS, BeiDou) |

## Źródła

1. Kod na koniec sprintu: <https://github.com/dostepny-kampus/dostepny-kampus/tree/sprint-3>
2. Kontrakt API: <https://github.com/dostepny-kampus/dostepny-kampus/blob/sprint-3/api/openapi.yaml>
3. Decyzje ADR-0008 (import budynków) i ADR-0009 (magazyn zdjęć): <https://github.com/dostepny-kampus/dostepny-kampus/tree/sprint-3/docs/docs/architektura/decyzje>
4. RFC 9457, Problem Details for HTTP APIs: <https://www.rfc-editor.org/rfc/rfc9457>
