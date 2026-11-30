# Raport „Sprint 1”: makiety, struktura aplikacji, repozytorium

| | |
| --- | --- |
| Projekt | **Dostępny Kampus** — aplikacja na Androida i serwer, które pokazują, jak wejść do budynków PWr bez barier, i pozwalają zgłaszać nowe bariery |
| Kurs | Mobilne systemy informatyczne — Projekt (W04IST-SM0302G), dr inż. Zbigniew Telec |
| Zespół | Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko |
| Etap kursu | Tydzień 3–4, Sprint 1: makiety UI, struktura aplikacji, repozytorium Git |
| Okres prac | 27–28.10.2026 |
| Stan opisany w raporcie | [tag `sprint-1`, 28.10.2026](https://github.com/dostepny-kampus/dostepny-kampus/tree/sprint-1) |

Narysowaliśmy makiety wszystkich 19 ekranów aplikacji, razem 70 makiet ze stanami, takimi jak brak internetu czy pusta lista. Ułożyliśmy mapę przejść między ekranami i sprawdziliśmy, że osoba starsza dojdzie od mapy do dostępnego wejścia w najwyżej 3 dotknięciach. Repozytorium działa z dokumentacją i automatyczną kontrolą jakości. Szkielet kodu i CI dla kodu przesunęliśmy do Sprintu 2.

## 1. Co sprint miał dać i co dał

| Wymaganie kursu | Wynik | Stan |
| --- | --- | --- |
| Makiety UI | 70 makiet low-fi dla 19 ekranów, mapa nawigacji, słownik napisów dla użytkownika | zrobione |
| Struktura aplikacji | ekrany podzielone według ról, układ repozytorium i modułów zaplanowany; kod jeszcze nie istnieje | częściowo |
| Repozytorium Git | publiczne repozytorium, gałęzie zadań, przegląd przed scaleniem, automatyczne kontrole dokumentacji | zrobione |

Plan z raportu „Tydzień 2” przewidywał w tym sprincie także szkielet serwera i aplikacji, pierwszą wersję API i CI dla kodu. Nie zdążyliśmy: cały czas sprintu poszedł na analizę i makiety. Te zadania przeszły do Sprintu 2 i tam zostały zrobione.

## 2. Makiety

Ekrany podzieliliśmy na trzy grupy według tego, kto z nich korzysta.

| Grupa | Ekrany | Makiety |
| --- | --- | --- |
| Osoby szukające informacji (Gość, Odwiedzający) | mapa, karta budynku, „Którędy wejść”, zgłoszenie szybkie, pomoc, logowanie, konto | 32 |
| Zespół w terenie (Zbierający) | pomiar pozycji, formularz bariery, moje zgłoszenia, synchronizacja, obejrzane piętra, zmiana oznaczenia wejścia, „bariery już nie ma” | 21 |
| Weryfikacja i koordynacja | kolejka zgłoszeń, sprawdzenie zgłoszenia, postęp, zaproszenie, eksport | 17 |

Każdy ekran ma makietę zwykłego stanu, a osobne makiety dostały stany, które wyglądają inaczej: brak internetu, pusta lista, błąd, brak zgody na lokalizację.

| Mapa kampusu | Karta budynku | Zgłoszenie szybkie, krok 1 |
| --- | --- | --- |
| ![Makieta mapy: pole symbolu budynku, przełącznik Mapa i Lista budynków, przyciski przesuwania mapy, pasek dolny](../_generated/m-v1-mapa.png) | ![Makieta karty budynku A-1: wejścia z oznaczeniem Dostępne, Niedostępne i Brak danych, wybór piętra, bariery](../_generated/m-v2-karta-budynku.png) | ![Makieta zgłoszenia szybkiego: przypomnienie, by nie fotografować twarzy i tablic, przycisk Zrób zdjęcie](../_generated/m-v4-krok-1.png) |

| Pomiar pozycji | Formularz bariery | Sprawdzenie zgłoszenia |
| --- | --- | --- |
| ![Makieta pomiaru pozycji: czas do końca pomiaru, dokładność, satelity według systemów, mapa nieba](../_generated/m-c1-pomiar-pozycji.png) | ![Makieta formularza: typ bariery, uciążliwość, piętro, zdjęcie](../_generated/m-c2-formularz-zgloszenia.png) | ![Makieta sprawdzenia zgłoszenia: zdjęcie, podobne zgłoszenia do 10 m, przyciski Przyjmij i Odrzuć z powodem](../_generated/m-r2-sprawdzenie-zgloszenia.png) |

*Rysunek 1. Wybrane makiety low-fi. Szare ramki, bez kolorów: na tym etapie liczy się treść i kolejność elementów.*

### Dlaczego ekrany wyglądają właśnie tak

Każdy element makiety wynika z problemu konkretnej osoby. Kilka przykładów:

- Przyciski „Powiększ”, „Pomniejsz” i strzałki na mapie. Osoba z drżeniem dłoni albo z laską w drugiej ręce nie rozsunie mapy dwoma palcami. Przycisk wystarczy dotknąć raz, więc żadna czynność na mapie nie wymaga gestu.
- Przełącznik „Mapa” i „Lista budynków”. Lista podaje te same budynki tekstem. Jest dla osób, które mapy nie odczytają: z czytnikiem ekranu albo z mocno powiększoną czcionką.
- Oznaczenie wejścia ma słowo i ikonę, a nie sam kolor, oraz datę i źródło, z których widać, jak stara jest informacja.
- Zgłoszenie szybkie ma sześć dużych przycisków zamiast pól tekstowych. Pisanie w telefonie jest dla osób starszych niewygodne, więc wystarczy zrobić zdjęcie i dotknąć jednej grupy barier.
- Przed zdjęciem aplikacja przypomina, żeby nie fotografować twarzy ani tablic rejestracyjnych, bo zdjęcia będą publiczne.

### Jak powstały

1. **Persony i ścieżki użytkownika.** Główna persona to osoba starsza, która planuje wizytę razem z rodziną.
2. **Wymagania do ekranów.** Dla każdego ekranu: cel, elementy, stany i to, dokąd prowadzi każdy przycisk.
3. **Słownik napisów.** Wszystkie komunikaty prostymi słowami, bez żargonu technicznego.
4. **Makiety** w PlantUML Salt, czyli z plików tekstowych. Dzięki temu każda zmiana makiety jest widoczna w historii Git.
5. **Przegląd** 10 heurystykami Nielsena i kryteriami dostępności WCAG 2.1.
6. **Zatwierdzenie** 28.10.2026, z pięcioma drobnymi poprawkami.

## 3. Mapa nawigacji

![Mapa nawigacji osoby szukającej informacji: od mapy kampusu przez kartę budynku do wejścia i z powrotem](../_generated/nawigacja-gosc-mapa.svg)

*Rysunek 2. Przejścia między ekranami osoby, która szuka informacji.*

![Mapa nawigacji Zbierającego: od pomiaru pozycji przez formularz do listy własnych zgłoszeń](../_generated/nawigacja-zbierajacy-pomiar.svg)

*Rysunek 3. Przejścia między ekranami Zbierającego.*

Co sprawdziliśmy na mapie nawigacji:

| Kontrola | Wynik |
| --- | --- |
| Od mapy do dostępnego wejścia w najwyżej 3 dotknięciach | spełnione: 1 dotknięcie do karty budynku, 2 do „Którędy wejść” |
| Każdy ekran osiągalny dla roli, która ma do niego prawo | spełnione: 19 z 19 |
| Brak drogi do ekranu bez uprawnienia | spełnione |
| Powrót do mapy z każdego ekranu | spełnione, najwyżej 3 dotknięcia; wyjątek: rezygnacja ze zgłoszenia po zrobieniu zdjęcia wymaga potwierdzenia |
| Brak ślepych zaułków | spełnione: każdy przycisk ma cel |

## 4. Struktura aplikacji

Zaplanowaliśmy jedno repozytorium z całym projektem. Jedna zmiana może wtedy objąć kontrakt API, serwer, aplikację i dokumentację, a kontrole CI uruchamiają się tylko dla zmienionych katalogów.

```text
dostepny-kampus/
  api/openapi.yaml    kontrakt API, pisany przed kodem
  specs/*.feature     scenariusze testów po polsku (Gherkin)
  backend/            serwer Spring Boot
  android/            aplikacja Kotlin + Jetpack Compose
  data/buildings/     kontury budynków z OpenStreetMap
  docs/               dokumentacja: wymagania, makiety, decyzje
  .github/workflows/  automatyczne kontrole
```

Na koniec sprintu istniał tylko katalog `docs/`: 27 stron dokumentacji, 78 diagramów i 2 diagramy procesów BPMN. Do tego 126 scenariuszy testów po polsku, które później stały się testami akceptacyjnymi aplikacji i serwera.

## 5. Praca z Git

| Zasada | Jak działa |
| --- | --- |
| Gałąź na zadanie | każde zadanie w osobnej gałęzi, scalane do `main` po przeglądzie |
| Kontrola przed scaleniem | skrypt sprawdza linki, pisownię, styl tekstu, aktualność obrazów i identyfikatory wymagań; błąd blokuje scalenie |
| Commity | format Conventional Commits, np. `docs(ux): …` |
| Diagramy jako tekst | makiety i diagramy są plikami tekstowymi, obrazy generuje skrypt |

## Słownik

| Pojęcie | Znaczenie |
| --- | --- |
| Makieta low-fi | szkic ekranu bez kolorów i stylu: tylko treść i układ |
| Gość, Odwiedzający, Zbierający, Weryfikator, Koordynator | role w aplikacji, opisane w raporcie „Tydzień 2” |
| WCAG 2.1 | wytyczne dostępności treści cyfrowych |
| Conventional Commits | umowny format opisu zmian, np. `feat:`, `fix:`, `docs:` |

## Źródła

1. Makiety, wymagania do ekranów i mapa nawigacji w repozytorium: <https://github.com/dostepny-kampus/dostepny-kampus/tree/sprint-1/docs/docs/ux>
2. J. Nielsen, „10 Usability Heuristics for User Interface Design”: <https://www.nngroup.com/articles/ten-usability-heuristics/>
3. WCAG 2.1: <https://www.w3.org/TR/WCAG21/>
4. PlantUML Salt: <https://plantuml.com/salt>
