# Raport „Tydzień 2”: wybór tematu i plan projektu

| | |
| --- | --- |
| Projekt | **Dostępny Kampus** — aplikacja na Androida i serwer, które pokazują, jak wejść do budynków Politechniki Wrocławskiej bez barier, i pozwalają zgłaszać nowe bariery |
| Kurs | Mobilne systemy informatyczne — Projekt (W04IST-SM0302G), dr inż. Zbigniew Telec |
| Zespół | Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko |
| Etap kursu | Tydzień 2: wybór projektu, opis funkcjonalności, wstępna architektura |
| Stan opisany w raporcie | 27.10.2026 |
| Repozytorium | <https://github.com/dostepny-kampus/dostepny-kampus> (publiczne) |

Osoba na wózku albo z laską nie wie przed wyjściem z domu, którym wejściem wejdzie do budynku PWr. Aplikacja pokaże dostępne wejścia na mapie kampusu, a zespół zbierający dane zgłosi bariery z telefonu, także bez internetu. Raport opisuje problem, użytkowników, funkcje, wstępną architekturę i plan sześciu sprintów.

## 1. Problem

Uczelnia publiczna musi zapewniać dostępność architektoniczną i co 4 lata raportować jej stan [1]. Dane o barierach na PWr istnieją, ale trudno z nich skorzystać:

- kampus główny ma 44 budynki; w 13 z nich, m.in. w A-1, dostosowane jest tylko wejście inne niż główne [3];
- informację publikuje 67 deklaracji budynków w postaci samego tekstu, bez mapy i zdjęć; 66 z 67 ma datę „marzec 2024” [2];
- interaktywna mapa kampusu pokazuje plany pięter części budynków, ale z danymi z semestru zimowego 2022/2023 [4];
- żaden kanał nie mówi o bieżących awariach, np. o niesprawnej windzie [5].

Dziś uczelnia zbiera dane o budynkach ankietami dla administratorów obiektów i audytami [7]. Każdy budynek opisuje tekstem deklaracji dostępności [2], a co 4 lata publikuje ustawowy raport o stanie dostępności [1].

Osoba, która trafi na barierę, składa wniosek o zapewnienie dostępności przez formularz online. Jeśli uczelnia dostępności nie zapewni, osoba może złożyć skargę e-mailem [1], [8]. Informacja dla planującego wizytę zmienia się więc rzadko, a o awariach nie mówi wcale.

![Proces dziś (BPMN AS-IS): ankieta i audyt budynku, tekst deklaracji, raport co 4 lata; osoba z barierą składa wniosek, a po odmowie skargę](../_generated/as-is.svg)

*Rysunek 1. Proces dziś (BPMN, „AS-IS”), odtworzony z ustawy i publicznych stron PWr. Kolejność kroków przy ankiecie i audycie to nasze założenie: plan uczelni [7] wymienia je jako osobne działania ciągłe.*

Proces z aplikacją: osoba otwiera mapę i widzi dostępne wejście z datą sprawdzenia. Zbierający zgłasza barierę z telefonu, pracownik uczelni ją sprawdza, a po przyjęciu pojawia się na mapie i w eksporcie dla uczelni.

![Proces z aplikacją (BPMN TO-BE): zgłoszenie z telefonu, weryfikacja przez pracownika uczelni, publikacja na mapie i eksport do GIS](../_generated/to-be.svg)

*Rysunek 2. Proces z aplikacją (BPMN, „TO-BE”).*

**Cel projektu:** osoba starsza albo z ograniczoną mobilnością planuje wizytę na kampusie bez przeszkód, a uczelnia dostaje sprawdzone dane o barierach w formacie GIS.

## 2. Dla kogo

Aplikacja ma dwie grupy odbiorców: osoby, które **szukają** informacji, i osoby, które ją **zbierają i sprawdzają**.

| Rola | Kto to jest | Co robi w aplikacji |
| --- | --- | --- |
| Gość | każdy, bez konta | ogląda mapę, kartę budynku i dostępne wejścia |
| Odwiedzający | osoba starsza, np. słuchacz Politechniki Trzeciego Wieku [6] | jak Gość, a po założeniu konta zgłasza barierę w 3 krokach |
| Zbierający | student albo pracownik na obchodzie | dokładnie zaznacza barierę na miejscu, także bez internetu |
| Weryfikator | pracownik uczelni | przyjmuje albo odrzuca zgłoszenia, wyłapuje duplikaty |
| Koordynator | osoba prowadząca inwentaryzację | śledzi postęp, zaprasza ludzi, eksportuje dane do QGIS |

Pierwsza persona to **Pani Halina, 72 lata**: chodzi z laską, ma powiększoną czcionkę w telefonie, nie lubi pisać, a wizytę planuje razem z córką. Druga to **Tomasz, 47 lat**, porusza się na wózku: „Jak nie ma informacji, zakładam, że nie wjadę”. Persony powstały w równoległym kursie projektowania doświadczeń użytkownika.

W listopadzie sprawdziliśmy je w wywiadach z 6 osobami w wieku 61–75 lat. Wywiady zmieniły dwie z czterech hipotez: osoby starsze rzadko szukają informacji same i nie zgłaszają barier. Dlatego zgłoszenie musi być bardzo proste, a aplikacja zrozumiała także dla rodziny, która pomaga planować wizytę.

![Diagram przypadków użycia: Gość i Odwiedzający przeglądają mapę, kartę budynku i wejścia; Odwiedzający zgłasza barierę](../_generated/przypadki-uzycia-odwiedzajacy.svg)

*Rysunek 3. Przypadki użycia osób, które szukają informacji.*

![Diagram przypadków użycia zespołu: Zbierający mierzy pozycję i zgłasza barierę, Weryfikator sprawdza zgłoszenia, Koordynator śledzi postęp i eksportuje dane](../_generated/przypadki-uzycia-zespol.svg)

*Rysunek 4. Przypadki użycia zespołu, który zbiera i sprawdza dane.*

## 3. Funkcje

Priorytety ustaliliśmy metodą MoSCoW. „Musi być” tworzy minimalną wersję, która zamyka cały obieg: zebrać dane, sprawdzić je i pokazać.

| Funkcja | Dla kogo | Priorytet |
| --- | --- | --- |
| Mapa kampusu i wyszukiwanie budynku po symbolu, np. „C-13”; ta sama treść jako lista dla osób, które nie odczytają mapy | wszyscy | Musi być |
| Karta budynku: wejścia z oznaczeniem „Dostępne”, „Niedostępne” albo „Brak danych”, z datą i źródłem; windy i bariery ze zdjęciem | wszyscy | Musi być |
| „Którędy wejść”: które wejście wybrać | wszyscy | Musi być |
| Zgłoszenie szybkie: zdjęcie, jedna z 6 grup barier, pozycja telefonu | Odwiedzający | Musi być |
| Pomiar precyzyjny: uśrednianie pozycji GNSS przez 30 s i podpowiedź budynku | Zbierający | Musi być |
| Formularz bariery: typ, uciążliwość, piętro, zdjęcie | Zbierający | Musi być |
| Praca bez internetu i wysyłka po powrocie sieci, wybór wersji przy konflikcie | Zbierający | Musi być |
| Weryfikacja zgłoszeń z podglądem podobnych zgłoszeń w promieniu 10 m | Weryfikator | Musi być |
| Postęp inwentaryzacji i eksport GeoJSON oraz CSV w układzie PUWG 1992 | Koordynator | Musi być |
| Logowanie i konta z rolami | wszyscy z kontem | Musi być |
| Plan piętra, wyszukanie sali, zaproszenia, instrukcja przy pierwszym uruchomieniu | różne | Powinno być |

Świadomie **nie robimy**: nawigacji krok po kroku po ulicach, wersji na iOS, publikacji w Google Play, czatu i powiadomień push.

**Scenariusz pokazu końcowego** w budynku A-1: Zbierająca przy wejściu głównym widzi schody bez pochylni i mierzy pozycję. Potem robi zdjęcie i zapisuje zgłoszenie bez internetu. Po powrocie sieci zgłoszenie samo trafia na serwer. Weryfikator je przyjmuje, bariera pojawia się na mapie, a Koordynator otwiera eksport w QGIS.

## 4. Wstępna architektura

![Diagram kontekstu C4: pięć ról korzysta z systemu Dostępny Kampus; system korzysta z usługi logowania Keycloak, planów budynków PWr, konturów z OpenStreetMap i serwerów podkładu mapy](../_generated/c4-kontekst.svg)

*Rysunek 5. Kontekst systemu (C4, poziom 1), stan aktualny. Aplikacja trzyma budynki, bariery i kolejkę zgłoszeń w telefonie, więc działa bez sieci. Dane o budynkach trafiają do bazy przy wdrożeniu, więc awaria zewnętrznego źródła nie zatrzymuje aplikacji.*

| Część | Technologia | Dlaczego ta |
| --- | --- | --- |
| Aplikacja | Kotlin, Jetpack Compose, Material 3 | natywny Android daje pełny dostęp do odbiornika GNSS, potrzebny do uśredniania pozycji |
| Mapa | MapLibre, dane OpenStreetMap | otwarta licencja; działa bez klucza, a bez internetu na zapisanych danych |
| Praca bez sieci | Room (baza w telefonie), WorkManager (zadanie w tle) | gotowe biblioteki Androida: zapis kolejki i wysyłka, gdy wróci sieć |
| Serwer | Java, Spring Boot, Maven | gotowe logowanie, dostęp do bazy i dane przestrzenne |
| Baza | PostgreSQL z PostGIS | zapytania przestrzenne, np. „jaki budynek jest najbliżej tego punktu” |
| Logowanie i role | Keycloak | gotowa usługa kont i ról zamiast własnego logowania |
| Zdjęcia | magazyn zgodny z S3 (w planie MinIO, od Sprintu 3 RustFS) | pliki poza bazą, bez własnej obsługi dysku |
| Uruchomienie | Docker Compose | cały serwer startuje na laptopie, co zabezpiecza pokaz w sali |
| Kontrakt API | OpenAPI | najpierw opis API, potem kod serwera i klienta |

W opisie tematu planowaliśmy Flutter i FastAPI. Zmieniliśmy to na Kotlin i Spring Boot, bo uśrednianie pozycji wymaga surowych odczytów GNSS, a natywny Android daje do nich pełny dostęp.

Własny kod piszemy tylko dla cyklu zgłoszenia, synchronizacji i pomiaru pozycji. Do reszty używamy gotowych bibliotek.

## 5. Sposób pracy

- Jedno publiczne repozytorium na GitHubie: aplikacja, serwer, kontrakt API, dane budynków i dokumentacja.
- Gałęzie: `main` ← `sprint/N` ← gałąź zadania. Do `main` trafia tylko cały, sprawdzony sprint.
- Każda zmiana przechodzi przez pull request z automatycznymi kontrolami w GitHub Actions: testy, lintery, rozmiar zmiany, format commitów, skan sekretów.
- Dokumentacja (wymagania, makiety, decyzje architektoniczne) jest w tym samym repozytorium i powstaje przed kodem.

### Plan sprintów

Plan odpowiada harmonogramowi kursu.

| Sprint | Temat kursu | Co planujemy |
| --- | --- | --- |
| 1 | makiety UI, struktura, Git | analiza, makiety wszystkich ekranów, układ repozytorium, zasady pracy z Git |
| 2 | interfejs, nawigacja, model danych | system projektowy, mapa z budynkami, karta budynku, nawigacja z rolami, model danych |
| 3 | backend, komunikacja API | serwer z bazą, budynki i zgłoszenia przez API, zdjęcia, klient API w aplikacji, kopia danych w telefonie |
| 4 | logika biznesowa, integracja | pomiar pozycji, przeliczenie współrzędnych, formularze ze zdjęciem, kolejka i wysyłka |
| 5 | autoryzacja, rozwój funkcji | logowanie i role, weryfikacja zgłoszeń, konflikt wersji, zaproszenia |
| 6 | optymalizacja, UX, testy | eksport, postęp inwentaryzacji, dostępność, badanie użyteczności, pokaz |

## 6. Ryzyka

| Ryzyko | Co robimy |
| --- | --- |
| Nie zdążymy wszystkiego | najpierw funkcje „Musi być”; od końca listy priorytetów rezygnujemy najpierw |
| Projekt zależy od jednej osoby | decyzje zapisane w repozytorium, dokumentacja przed kodem, każde zadanie da się przekazać |
| Pokaz w sali się nie uda: brak GPS, sieci albo serwera | serwer na laptopie, zgłoszenie zapisuje się bez sieci, próba generalna, nagranie wideo |
| Słaba dokładność GPS przy ścianach budynków | uśrednianie przez 30 s z widoczną dokładnością, potwierdzenie budynku, ręczna korekta punktu |
| Dane PWr o planach pięter są niepełne | aplikacja działa bez planów; plany są dodatkiem dla budynków, które je mają |

## Słownik

| Pojęcie | Znaczenie |
| --- | --- |
| Bariera | przeszkoda na drodze osoby o ograniczonej mobilności, np. schody bez pochylni, ciężkie drzwi, zepsuta winda |
| Oznaczenie wejścia | „Dostępne”, „Niedostępne” albo „Brak danych”, zawsze z datą i źródłem |
| GNSS | systemy nawigacji satelitarnej (GPS, Galileo, GLONASS, BeiDou) |
| PUWG 1992 | polski układ współrzędnych płaskich (EPSG:2180), używany w GIS |
| BPMN, C4 | notacje diagramów: procesu biznesowego i architektury |

## Źródła (dostęp 27.10.2026)

1. Ustawa z dnia 19 lipca 2019 r. o zapewnianiu dostępności osobom ze szczególnymi potrzebami: <https://eli.gov.pl/eli/DU/2019/1696/ogl/pol/pdf>
2. Deklaracje dostępności budynków PWr: <https://dostepnosc.pwr.edu.pl/dostepnosc-architektoniczna/deklaracje-dostepnosci-budynkow>
3. Stan dostosowania obiektów PWr na 01.01.2025, kampus główny: <https://dostepnosc.pwr.edu.pl/dostepnosc-architektoniczna/stan-dostosowania-obiektow-pwr-na-dzien-01-01-2025/kampus-glowny-pwr-na-dzien-01-01-2025>
4. Interaktywna Mapa Kampusu PWr: <https://mapakampusu.pwr.edu.pl/>
5. Cyfrowy Przewodnik PWr, Aktualności: <https://przewodnik.pwr.edu.pl/pl/aktualnosci>
6. „Ruszyła Politechnika Trzeciego Wieku”: <https://pwr.edu.pl/uczelnia/aktualnosci/seniorzy-na-pwr-ruszyla-politechnika-trzeciego-wieku-13912.html>
7. Plan działania na rzecz poprawy dostępności osobom ze szczególnymi potrzebami na lata 2025–2028, PWr, tabela 1: <https://bip.pwr.edu.pl/d/gGBUKOTtQKxVvBFh6GDxYBxZIQX14QU8OS39DQQpVVm8QRQxpXhsJFXkSGQcBBxNZBUREenlUWx8/plan_poprawy_dostepnosci_2025-28.pdf>
8. Dział Dostępności PWr, zgłoszenia w sprawie zapewniania dostępności: <https://dzd.pwr.edu.pl/pl/dostepnosc-pwr/wnioskowanie-o-dostepnosc>
9. Pełny opis wymagań, procesów i decyzji: [dokumentacja projektu w repozytorium](https://github.com/dostepny-kampus/dostepny-kampus/tree/main/docs/docs)
