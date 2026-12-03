# Ruch w aplikacji

Strona zbiera zasady i wartości ruchu: jak długo trwa wjazd karty, przesunięcie paska i ruch mapy oraz po jakiej krzywej. Wartości dla interfejsu są w kodzie w jednym miejscu, w obiekcie `Ruch` w `:core:designsystem`. Ruch kamery mapy liczy moduł `:feature:map`.

## Zasady

| Zasada | Skutek | Źródło |
| --- | --- | --- |
| Ruch ma cel. | Ruch pokazuje, skąd przychodzi i dokąd idzie element, np. karta wjeżdża od dołu, a pasek odjeżdża w górę. Ozdobnego ruchu nie ma. | Material 3 [2], Apple HIG [3] |
| Czas rośnie z drogą. | Krótka zmiana na miejscu trwa krócej niż wjazd karty, a przelot mapy przez kampus trwa dłużej niż przesunięcie o kilka budynków. | NN/g [1], van Wijk i Nuij [5] |
| Ruchy, które idą razem, mają jeden czas i jedną krzywą. | Karta budynku, górny pasek i napis o terenie ruszają się w czasie i po krzywej ruchu mapy, który zaczął się razem z nimi. | Material 3 [2] |
| „Usuń animacje” daje od razu stan końcowy. | Przy wyłączonych animacjach w telefonie karta, pasek i mapa stają od razu w miejscu docelowym. Czas ruchu mapy jest mnożony przez skalę animacji systemu, więc przy zerze ruchu nie ma. | WCAG 2.2, kryterium 2.3.3 [4]; NFR-15 |
| Nowa animacja bierze wartość z tabeli. | Ekran nie wymyśla własnego czasu ani krzywej. Brakującą wartość dopisuje się najpierw do tabeli i do `Ruch`. | — |

## Wartości

| Ruch | Czas | Krzywa | W kodzie |
| --- | --- | --- | --- |
| Wjazd i zjazd karty, arkusza z boku i górnego paska | 300 ms (`medium2`) | standardowa Material 3, cubic-bezier(0,2; 0; 0; 1) | `Ruch.przesuniecie()` |
| Przenikanie napisu, np. o zmianie terenu | 200 ms (`short4`) | domyślna Compose | `Ruch.przenikanie()` |
| Przesunięcie mapy do celu już widocznego | 300 ms | krzywa mapy, cubic-bezier(0; 0; 0,25; 1) | `travel` w `:feature:map` |
| Przesunięcie mapy do celu w zasięgu jednej szerokości mapy | 400 ms | krzywa mapy | `travel` w `:feature:map` |
| Przelot mapy do dalszego celu | 250 ms na jednostkę drogi przelotu, od 400 ms do 1,5 s | przelot MapLibre | `travel` w `:feature:map` |
| Przyciski mapy: strzałki i powiększenie | 300 ms | przelot MapLibre | `CameraTransition` w `:feature:map` |

Wartości interfejsu pochodzą z Material 3 [2]. Czasy mieszczą się w przedziale od 100 do 500 ms, który podaje NN/g dla ruchu w interfejsie [1]. Dłuższy jest tylko przelot mapy przez kampus, bo jego droga jest dłuższa. Długość drogi przelotu liczy model van Wijka i Nuija [5].

## Do zrobienia

Przejścia między ekranami, czyli ruch `NavDisplay`, i kontrola w CI czasów zapisanych liczbą poza `:core:designsystem` są w issue #2081.

## Źródła

1. [Nielsen Norman Group: Executing UX Animations: Duration and Motion Characteristics](https://www.nngroup.com/articles/animation-duration/)
2. [Material Design 3: easing and duration](https://m3.material.io/styles/motion/easing-and-duration/tokens-specs)
3. [Apple Human Interface Guidelines: Motion](https://developer.apple.com/design/human-interface-guidelines/motion)
4. [WCAG 2.2 (W3C): 2.3.3 Animation from Interactions](https://www.w3.org/TR/WCAG22/#animation-from-interactions)
5. [van Wijk, Nuij (2003): Smooth and efficient zooming and panning](https://www.win.tue.nl/~vanwijk/zoompan.pdf)

Dostęp do źródeł: 03.12.2026.
