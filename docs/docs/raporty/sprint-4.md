# Raport „Sprint 4”: logika biznesowa i połączenie aplikacji z serwerem

| | |
| --- | --- |
| Projekt | **Dostępny Kampus** — aplikacja na Androida i serwer, które pokazują, jak wejść do budynków PWr bez barier, i pozwalają zgłaszać nowe bariery |
| Kurs | Mobilne systemy informatyczne — Projekt (W04IST-SM0302G), dr inż. Zbigniew Telec |
| Zespół | Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko |
| Etap kursu | Tydzień 9–10, Sprint 4: logika biznesowa, integracja frontend–backend |
| Okres prac | 08–21.11.2026 |
| Stan opisany w raporcie | [tag `sprint-4`, 21.11.2026](https://github.com/dostepny-kampus/dostepny-kampus/tree/sprint-4) |

Zbierający mierzy pozycję, robi zdjęcie i zapisuje zgłoszenie, także bez internetu; zgłoszenie samo trafia na serwer, gdy wróci sieć. Odwiedzający widzi na mapie przyjęte bariery, zalecane wejście i drogę do sali krok po kroku. Serwer liczy podobne zgłoszenia w promieniu 10 m i eksportuje bariery w polskim układzie współrzędnych PUWG 1992.

Nie zdążyliśmy z ekranem Weryfikatora, więc nowe zgłoszenie nie przechodzi jeszcze z telefonu na publiczną mapę bez użycia API. Ten ekran przeszedł do Sprintu 5.

## 1. Co sprint miał dać i co dał

„Dostępne” znaczy: osoba może tego użyć w aplikacji. „W kodzie” znaczy: działa na serwerze i ma testy, ale żaden ekran jeszcze tego nie uruchamia.

| Zadanie | Wynik | Stan |
| --- | --- | --- |
| Pomiar pozycji | uśrednianie odczytów GNSS przez 30 s, dokładność, satelity, podpowiedź budynku, ręczna korekta punktu | dostępne |
| Formularz bariery ze zdjęciem | typ, uciążliwość, piętro, zdjęcie; zgłoszenie szybkie w 3 krokach | dostępne |
| Kolejka i wysyłka | zapis w telefonie, wysyłka po powrocie sieci, lista własnych zgłoszeń ze statusem, poprawka | dostępne |
| Integracja z mapą | przyjęte bariery z serwera na mapie i karcie budynku, ze zdjęciami i kopią bez internetu | dostępne |
| Plan piętra i droga do sali | wybór piętra, wyszukanie sali po numerze, kroki od zalecanego wejścia | dostępne w budynkach z planem PWr |
| Postęp inwentaryzacji | Zbierający oznacza obejrzane piętra, Koordynator widzi postęp według budynków | dostępne |
| Podobne zgłoszenia (10 m) | serwer podaje zgłoszenia w pobliżu, żeby wyłapać duplikaty | w kodzie |
| Decyzja Weryfikatora | przyjęcie albo odrzucenie z powodem | w kodzie: jest API, nie ma ekranu |
| Eksport CSV w PUWG 1992 | przyjęte bariery do QGIS | w kodzie: jest API, nie ma przycisku w aplikacji |
| Wybór wersji przy konflikcie | serwer wykrywa konflikt | w kodzie: nie ma ekranu wyboru |

W tym sprincie zrobiliśmy też logowanie przez Keycloak i role, choć w harmonogramie kursu to temat Sprintu 5. Bez logowania formularze nie miały sensu: zgłoszenie musi mieć autora. Logowanie opisze raport „Sprint 5”.

## 2. Co zmieniło się dla użytkowników

### Zgłoszenie bariery z telefonu

| Krok 1: zdjęcie | Krok 2: grupa barier | Krok 3: wysyłka |
| --- | --- | --- |
| ![Zgłoszenie, krok 1 z 3: przypomnienie, by nie fotografować twarzy ani tablic rejestracyjnych, przycisk Zrób zdjęcie](obrazy/app-zgloszenie-krok1.png) | ![Zgłoszenie, krok 2 z 3: sześć dużych przycisków grup barier, od Wejście i drzwi do Coś innego](obrazy/app-zgloszenie-krok2.png) | ![Zgłoszenie, krok 3 z 3: zrobione zdjęcie, wybrana grupa Wejście i drzwi, informacja o dołączeniu miejsca, przycisk Wyślij](obrazy/app-zgloszenie-krok3.png) |

*Rysunek 1. Zgłoszenie szybkie w trzech krokach; zrzuty z emulatora w aktualnej wersji.*

Odwiedzający robi zdjęcie, dotyka jednej z 6 grup barier i wysyła zgłoszenie, bez pisania. Aplikacja sama dołącza miejsce, w którym stoi telefon.

Zbierający ma dokładniejszą drogę:

| Pomiar pozycji | Formularz bariery |
| --- | --- |
| ![Ekran pomiaru pozycji: czas do końca, dokładność, satelity według systemów, mapa nieba](../ux/ekrany/obrazy/m-c1-pomiar-pozycji-jasny.webp) | ![Formularz bariery: miejsce z pomiaru, typ bariery, uciążliwość, piętro, zdjęcie](../ux/ekrany/obrazy/m-c2-formularz-zgloszenia-jasny.webp) |

*Rysunek 2. Pomiar pozycji i formularz bariery, makiety hi-fi tych ekranów.*

1. Zbierający staje przy barierze i uruchamia pomiar. Przez 30 s aplikacja zbiera odczyty, pokazuje, jak rośnie dokładność, ile satelitów widzi w każdym systemie i gdzie są na niebie.
2. Aplikacja podpowiada budynek. Osoba może wybrać inny albo przesunąć punkt ręcznie.
3. W formularzu wybiera piętro, typ bariery, uciążliwość („Utrudnienie”, „Tylko z pomocą”, „Blokada”) i robi zdjęcie.
4. Zgłoszenie zapisuje się w telefonie i trafia na listę „Moje zgłoszenia” ze stanem „W telefonie”. Gdy jest sieć, wychodzi samo.

Zgłoszenie wymaga konta. Gość po dotknięciu „Zgłoś barierę” widzi prośbę o zalogowanie albo założenie konta; logowanie odbywa się w przeglądarce systemowej przez Keycloak.

### Odwiedzający: informacja przed wizytą

| Wyszukanie sali | Droga do sali | Konto potrzebne do zgłoszenia |
| --- | --- | --- |
| ![Wyszukiwanie: wpisane A-1 329, wynik Sala 329, sala wykładowa, 2 piętro](obrazy/app-wyszukiwanie-sali.png) | ![Karta sali 329: droga w trzech krokach, wejście dostosowane na parterze, winda na 2 piętro, sala ok. 85 m od windy](obrazy/app-sala.png) | ![Ekran konta: aby zgłosić barierę, potrzebne jest konto; przyciski Zaloguj się, Załóż konto, Nie teraz](obrazy/app-konto-wymagane.png) |

*Rysunek 3. Zrzuty z emulatora w aktualnej wersji.*

- Na karcie budynku jest od razu **zalecane wejście**: dostępne, z datą i źródłem informacji. Osobny ekran „Którędy wejść” stał się zbędny i go usunęliśmy.
- Dane z planów PWr uzupełniły informacje o wejściach i wyjściach ewakuacyjnych.
- W budynkach z planem PWr osoba wybiera piętro albo wpisuje numer sali. Karta sali podaje kroki: od zalecanego wejścia, windą, jeśli trzeba, do drzwi sali.
- Na karcie budynku można zgłosić, że opisanej bariery już nie ma. Zmiana pojawi się na mapie dopiero po sprawdzeniu przez pracownika uczelni.

### Zespół: postęp inwentaryzacji

Zbierający oznacza piętra, które obejrzał, także bez internetu. Koordynator widzi postęp według budynków: ile pięter obejrzano, ile zgłoszeń czeka na sprawdzenie, ile przyjęto.

## 3. Logika biznesowa

To ta część projektu, którą piszemy sami, bo żadna biblioteka jej nie da.

| Reguła | Jak działa i dlaczego |
| --- | --- |
| Uśrednianie pozycji przez 30 s | jeden odczyt GNSS przy ścianie budynku może być błędny o kilka metrów. Średnia z 30 s jest stabilniejsza, a osoba widzi, kiedy dokładność przestaje rosnąć |
| Podpowiedź budynku do 50 m | serwer szuka budynku, którego kontur jest najbliżej punktu; dalej niż 50 m zgłoszenie jest „poza budynkiem” |
| Podobne zgłoszenia w promieniu 10 m | jedno zapytanie PostGIS; Weryfikator widzi, że ktoś już zgłosił tę samą barierę |
| Cykl zgłoszenia | stany i przejścia na rysunku 4; zmiana przyjętej bariery to nowe zgłoszenie, a stare przechodzi do archiwum, więc historia zostaje |
| Wersje i konflikty | każda edycja podnosi wersję; edycja starszej wersji dostaje odpowiedź `409` z wersją z serwera i nic nie nadpisuje |
| Edycja tylko przez autora | serwer sprawdza właściciela zgłoszenia i zdjęć |
| Przeliczenie na PUWG 1992 (EPSG:2180) | eksport CSV podaje współrzędne płaskie, które QGIS i urzędowe mapy czytają bez przeliczania; eksport idzie partiami, więc nie trzyma całej odpowiedzi w pamięci |

![Diagram stanów zgłoszenia: lokalne, wysłane, w weryfikacji, przyjęte, odrzucone, archiwalne](../_generated/cykl-zgloszenia.svg)

*Rysunek 4. Cykl życia zgłoszenia.*

## 4. Integracja aplikacji z serwerem

![Diagram sekwencji: formularz zapisuje zgłoszenie w kolejce w telefonie, zadanie w tle wysyła je na serwer po powrocie sieci, potem zdjęcia; ponowienie przy błędzie, ponowne logowanie przy 401, konflikt wersji 409 z wyborem wersji](../_generated/wysylka.svg)

*Rysunek 5. Droga zgłoszenia z telefonu na serwer, stan aktualny. W tym sprincie działało wszystko poza ekranem wyboru wersji przy konflikcie, który doszedł w Sprincie 5.*

Zasady tej drogi:

- Formularz nie czeka na sieć. Zapis w telefonie to koniec pracy osoby, a wysyłka dzieje się w tle.
- Identyfikator zgłoszenia nadaje telefon. Gdy połączenie zerwie się po zapisie na serwerze, ponowna wysyłka nie tworzy drugiego zgłoszenia.
- Po wygaśnięciu sesji aplikacja prosi o ponowne logowanie. Po zmianie konta nie wysyła zgłoszeń poprzedniej osoby.
- Przyjęte bariery z serwera aplikacja zapisuje w telefonie, więc karta budynku działa także offline, z datą ostatniego pobrania.

### Decyzje architektoniczne tego sprintu

| Decyzja | Problem | Wybór |
| --- | --- | --- |
| Import planów pięter | planów PWr nie wolno trzymać w repozytorium, a usługa PWr jest poza naszą kontrolą | ręczne polecenie serwera, które można bezpiecznie powtórzyć; w repozytorium tylko kod importu |
| Podkład wektorowy | mapa ulic z obrazków nie dała się pokolorować według naszego projektu i nie miała wymaganego kontrastu | kafelki wektorowe OpenFreeMap, styl budowany z tokenów projektu |
| Jeden sterownik kamery mapy | cztery miejsca w kodzie ruszały kamerą mapy i przeszkadzały sobie nawzajem | jeden sterownik; nowy cel przerywa poprzedni ruch |
| Testy mutacyjne (PIT) | test, który wykonuje linię, ale nie sprawdza wyniku, i tak podnosi pokrycie | PIT zmienia kod serwera i sprawdza, czy testy to wyłapią; dziś 100% mutacji wykrytych |
| Modularny monolit | trzeba było ustalić, jak dzielić kod wewnątrz modułów | pakiety według tego, co zmienia się razem, bez cykli między nimi |

## 5. Jak sprawdziliśmy wynik

- Na końcowej wersji przeszły testy aplikacji i serwera, analiza statyczna i kontrola dokumentacji. W ostatnim pełnym przebiegu przed zamknięciem przeszły też testy na emulatorach Androida 8, 16 i 17 oraz testy mutacyjne serwera.
- **Test systemowy** uruchamia klienta aplikacji z prawdziwym serwerem testowym, wysyła zgłoszenie przez HTTP i sprawdza, że wraca na liście autora.
- Scenariusze testów po polsku (Gherkin) są powiązane z testami. Stan na koniec sprintu:

| Warstwa | Scenariusz z pełnym testem | Częściowo | Bez testu |
| ---: | ---: | ---: | ---: |
| Aplikacja | 84 | 52 | 41 |
| Serwer | 22 | 0 | 45 |

Czego **nie** sprawdziliśmy: pełnej drogi od zdjęcia do publikacji na mapie (brak ekranu Weryfikatora) i pomiaru GNSS w terenie.

## 6. Podział pracy

| Osoba | Czym się zajmowała |
| --- | --- |
| Vladyslav Yevkov | logowanie i role, mapa z barierami i planami pięter, karta budynku i sali, postęp inwentaryzacji. Serwer: eksport CSV w PUWG 1992, podobne zgłoszenia. Do tego sterownik kamery, moduły aplikacji, CI |
| Myroslav Hryniuka | zgłoszenie szybkie w 3 krokach, formularz bariery z miejscem z pomiaru, zabezpieczenie rozwiązań tymczasowych w logowaniu, raport Sprintu 4 |
| Yevhenii Lukianenko | lista „Moje zgłoszenia” i poprawka zgłoszenia, testy mutacyjne serwera w CI, ograniczenia zależności między modułami aplikacji, kontrole PR |

## Słownik

| Pojęcie | Znaczenie |
| --- | --- |
| GNSS | systemy nawigacji satelitarnej (GPS, Galileo, GLONASS, BeiDou) |
| PUWG 1992 (EPSG:2180) | polski układ współrzędnych płaskich, używany w GIS i mapach urzędowych |
| Zgłoszenie szybkie / pomiar precyzyjny | zgłoszenie Odwiedzającego (zdjęcie i grupa barier) / zgłoszenie Zbierającego (pomiar 30 s i pełny formularz) |
| Weryfikator, Koordynator | pracownik uczelni, który sprawdza zgłoszenia / osoba prowadząca inwentaryzację |
| Test mutacyjny | test testów: narzędzie psuje kod i sprawdza, czy któryś test to zauważy |
| Gherkin | scenariusze testów zapisane zdaniami, np. „Zakładając…, gdy…, wtedy…” |

## Źródła

1. Kod na koniec sprintu: <https://github.com/dostepny-kampus/dostepny-kampus/tree/sprint-4>
2. Scalenie sprintu z listą prac przeniesionych do Sprintu 5: <https://github.com/dostepny-kampus/dostepny-kampus/pull/3654>
3. Decyzje ADR-0010–ADR-0015: <https://github.com/dostepny-kampus/dostepny-kampus/tree/sprint-4/docs/docs/architektura/decyzje>
4. Test systemowy wysyłki: <https://github.com/dostepny-kampus/dostepny-kampus/blob/sprint-4/android/systemtest/src/main/kotlin/io/github/dostepnykampus/systemtest/SubmissionToServerTest.kt>
5. Scenariusz pokazu w budynku A-1: <https://github.com/dostepny-kampus/dostepny-kampus/blob/sprint-4/specs/scenariusz-demo.feature>
