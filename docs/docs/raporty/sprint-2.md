# Raport „Sprint 2”: podstawowy interfejs, nawigacja, model danych

| | |
| --- | --- |
| Projekt | **Dostępny Kampus** — aplikacja na Androida i serwer, które pokazują, jak wejść do budynków PWr bez barier, i pozwalają zgłaszać nowe bariery |
| Kurs | Mobilne systemy informatyczne — Projekt (W04IST-SM0302G), dr inż. Zbigniew Telec |
| Zespół | Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko |
| Etap kursu | Tydzień 5–6, Sprint 2: podstawowy interfejs, nawigacja, model danych |
| Okres prac | 28–31.10.2026 |
| Stan opisany w raporcie | [tag `sprint-2`, 31.10.2026](https://github.com/dostepny-kampus/dostepny-kampus/tree/sprint-2) |

Aplikacja ma mapę kampusu z konturami 95 budynków, wyszukiwanie po symbolu, listę budynków, kartę budynku, instrukcję przy pierwszym uruchomieniu i dolny pasek nawigacji. Wygląd pochodzi z jednego pliku tokenów, z motywem jasnym i ciemnym oraz obsługą czcionki powiększonej do 200%. Powstał model danych aplikacji, kontrakt API i szkielet serwera z bazą. Serwer nie ma jeszcze żadnej operacji API, a aplikacja korzysta z danych zapisanych w pliku.

## 1. Co sprint miał dać i co dał

| Wymaganie kursu | Wynik | Stan |
| --- | --- | --- |
| Podstawowy interfejs | mapa kampusu, lista budynków, karta budynku, instrukcja, system projektowy | zrobione |
| Nawigacja | dolny pasek, trasy ekranów, przycisk „Wstecz” z historią, pasek z boku na szerokim ekranie | zrobione |
| Model danych | model w aplikacji, kontrakt API dla wszystkich funkcji, tabela budynków w bazie serwera | zrobione; dane w aplikacji jeszcze tylko z pliku |
| Przeniesione ze Sprintu 1 | szkielet aplikacji i serwera, kontrakt API, CI z kontrolą każdej zmiany | zrobione |

## 2. Co widzi użytkownik

| Mapa kampusu | Lista budynków | Karta budynku | Instrukcja |
| --- | --- | --- | --- |
| ![Mapa kampusu z podkładem, konturami budynków i planem piętra budynku A-1, z przyciskami przesuwania i przybliżania mapy oraz wyborem piętra](obrazy/app-mapa.png) | ![Lista budynków kampusu głównego: A-1 Budynek główny, A-2, A-3 i kolejne](obrazy/app-lista.png) | ![Karta budynku A-1 nad mapą: wejście dostępne, zalecane wejście dostosowane, drzwi 120 cm, przycisk Pokaż wejście na mapie](obrazy/app-karta-budynku.png) | ![Instrukcja, krok 1 z 3: Znajdź budynek](obrazy/app-pomoc.png) |

*Rysunek 1. Ekrany aplikacji w aktualnej wersji, zrzuty z emulatora. W tym sprincie powstały mapa z konturami, lista, karta budynku i instrukcja; plan piętra i zalecane wejście doszły później.*

Decyzje widoczne na ekranach:

- Mapę da się przesuwać i przybliżać przyciskami, bez rozsuwania palcami.
- Kto nie odczyta mapy, wybiera „Pokaż listę” i dostaje te same budynki tekstem.
- Wyszukiwanie przyjmuje różny zapis: „C13”, „c-13” i „C-13” dają ten sam budynek.
- Każdy ekran działa przy czcionce systemowej 200%; sprawdzają to zrzuty ekranu w testach.
- Aplikacja używa kroju Atkinson Hyperlegible, zaprojektowanego dla osób słabowidzących.
- Oznaczenie wejścia ma zawsze słowo i ikonę, a nie sam kolor.

Równolegle z kodem powstały makiety hi-fi wszystkich 19 ekranów w motywie jasnym, ciemnym i przy dużej czcionce. Kod aplikacji powstaje według nich.

## 3. Nawigacja

Aplikacja ma dolny pasek z czterema miejscami: **Mapa**, **Zgłoś barierę**, **Pomoc**, **Konto**. Karta budynku otwiera się jako arkusz nad mapą, więc osoba nie traci z oczu miejsca, w którym jest. Przycisk „Wstecz” jest zawsze w tym samym miejscu i pamięta historię.

Na szerokim ekranie, np. na tablecie albo przy telefonie w poziomie, pasek przechodzi na bok.

Gdy aplikacja uruchamia się pierwszy raz, pokazuje instrukcję w trzech krokach. Później otwiera się od razu mapa.

## 4. Model danych

![Diagram klas modelu danych aplikacji: budynki z wejściami, piętrami i salami, zgłoszenia z treścią i statusem, weryfikacja, inwentaryzacja, konto z rolami](../_generated/model-danych.svg)

*Rysunek 2. Model danych aplikacji, stan aktualny. W tym sprincie powstała jego podstawa: budynek, wejście z oznaczeniem, obszar i punkt geograficzny oraz konto z rolami. Piętra, sale, zgłoszenia, weryfikacja i postęp doszły w kolejnych sprintach.*

- **Budynek** ma symbol, np. „C-13”, i kontur. Kontur to wielokąt albo kilka wielokątów, bo część budynków PWr składa się z osobnych brył.
- **Wejście** należy do budynku i ma **oznaczenie**: „Dostępne”, „Niedostępne” albo „Brak danych”.
- **Konto** jest albo gościem, albo osobą zalogowaną. Osoba zalogowana może mieć role pracownika: Zbierający, Weryfikator, Koordynator.
- Współrzędne zapisujemy w układzie WGS84, takim jak w GPS i OpenStreetMap.

Model danych serwera opisuje **kontrakt API** (`api/openapi.yaml`). Powstał przed kodem i obejmuje wszystkie funkcje z planu: budynki, piętra, zgłoszenia z wersjami i zdjęciami, weryfikację, synchronizację, postęp, eksport, profil i zaproszenia. Serwer ma na razie jedną tabelę `buildings` w PostgreSQL z PostGIS, bez danych.

**Dane budynków** wyeksportowaliśmy skryptem z OpenStreetMap: 95 budynków i 72 wejścia. Ten sam plik jest w aplikacji, więc mapa działa przy pierwszym uruchomieniu nawet bez internetu.

## 5. Architektura

![Diagram kontenerów C4: aplikacja mobilna z bazą lokalną, usługa logowania Keycloak, serwer Spring Boot, baza PostgreSQL z PostGIS, magazyn zdjęć, źródła danych OpenStreetMap i plany PWr](../_generated/c4-kontenery.svg)

*Rysunek 3. Części systemu (C4, poziom 2), stan aktualny. Aplikacja ma własną bazę w telefonie, więc działa bez sieci; serwer jest jedynym miejscem, które łączy się z bazą i magazynem zdjęć.*

Linie przerywane od OpenStreetMap nie oznaczają połączenia w czasie działania. Kontury budynków raz eksportujemy do pliku w repozytorium. Ten sam plik trafia do pakietu aplikacji, żeby mapa działała przy pierwszym uruchomieniu bez internetu, i do bazy serwera przy wdrożeniu. Głównym źródłem danych dla aplikacji jest serwer.

| Decyzja | Dlaczego |
| --- | --- |
| Aplikacja w wielu modułach (14): `app`, 7 modułów wspólnych `core`, 6 modułów ekranów `feature` | ekran nie sięga do cudzego kodu; zmiana w jednym module nie przebudowuje całej aplikacji |
| MVVM i Hilt | widok tylko rysuje stan, logika jest w ViewModel, zależności wstrzykuje Hilt; reguła w testach pilnuje tego podziału |
| Serwer jako modularny monolit (Spring Modulith) | jedna aplikacja do wdrożenia, ale z twardymi granicami modułów: budynki, bariery, weryfikacja, synchronizacja, eksport, tożsamość |
| Najnowsze wersje: Spring Boot 4.1, Java 25 | w planie były Spring Boot 3 i Java 21; projekt startował od zera, więc nie było czego migrować |

Każdą decyzję zapisujemy jako krótki dokument ADR: problem, rozważane opcje, wybór i jego skutki. W tym sprincie powstało 7 takich dokumentów.

## 6. Jak sprawdzamy jakość

Każda zmiana przechodzi przez pull request i automatyczne kontrole w GitHub Actions. Sprawdzają testy, lintery Kotlina i Javy, kontrakt API, rozmiar zmiany i sekrety w kodzie. Zmiana łamiąca zgodność kontraktu blokuje scalenie.

Testy muszą pokrywać co najmniej 80% linii kodu. Ekrany mają zrzuty w testach w trzech wariantach: jasnym, ciemnym i przy czcionce 200%. Zrzut, który się zmienił bez zamiaru, zatrzymuje scalenie.

## Słownik

| Pojęcie | Znaczenie |
| --- | --- |
| Token projektowy | nazwana wartość wyglądu, np. kolor albo odstęp, z której generujemy motyw aplikacji |
| Moduł `core` / `feature` | wspólny kod (sieć, baza, wygląd) / kod jednej grupy ekranów |
| MVVM | podział ekranu na widok i model widoku z logiką |
| ADR | Architecture Decision Record, krótki zapis decyzji architektonicznej |
| Kontrakt API (OpenAPI) | opis wszystkich operacji serwera, z którego korzystają serwer i aplikacja |
| Kafelki mapy (podkład) | kwadratowe fragmenty mapy ulic, które aplikacja pobiera z serwerów przy przesuwaniu mapy. Bez internetu ich nie ma, a budynki i bariery rysujemy z własnych danych |

## Źródła

1. Kod na koniec sprintu: <https://github.com/dostepny-kampus/dostepny-kampus/tree/sprint-2>
2. Kontrakt API: <https://github.com/dostepny-kampus/dostepny-kampus/blob/sprint-2/api/openapi.yaml>
3. Decyzje architektoniczne: <https://github.com/dostepny-kampus/dostepny-kampus/tree/sprint-2/docs/docs/architektura/decyzje>
4. Krój Atkinson Hyperlegible: <https://www.brailleinstitute.org/freefont/>
