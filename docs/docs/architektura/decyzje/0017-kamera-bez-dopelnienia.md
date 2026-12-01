# ADR-0017: Kamera mapy bez dopełnienia

Status: przyjęta, zastępuje punkt ADR-0015 o dopełnieniu kamery. Data: 2026-12-01. Źródło: NFR-56, NFR-51, US2.8.

## Kontekst i problem

Kamera MapLibre stawiała cel w środku części mapy odkrytej spod paska, karty V2 i arkusza z boku przez dopełnienie (`padding`). Widok kamery był więc parą: cel i dopełnienie. Ta sama para znaczyła inny obraz mapy przy innym dopełnieniu.

Dopełnienie zmienia się bez czynności osoby: karta rośnie, pasek odjeżdża, arkusz z boku się otwiera albo zamyka. Każda taka zmiana wymagała przeliczenia celu, żeby obraz mapy stał. Przeliczeń było kilka, w różnych miejscach i na różnych osiach. Brak jednego z nich dawał przeskok mapy, choćby po zamknięciu karty sali albo karty z boku.

Spis reguł ruchu z testami jest w #4822.

## Rozważone opcje

- **Dalsze przeliczenia celu przy każdej zmianie dopełnienia.** Każde nowe zasłonięcie dokłada przeliczenie, a jego brak to nowy przeskok.
- **Kamera bez dopełnienia, geometria części odkrytej w jednym miejscu.** Kamera MapLibre opisuje zawsze środek całego widoku. Punkt, który ma stanąć w środku części odkrytej, przelicza się na kamerę raz, przy ruchu, w jednej funkcji. Tak liczy się kadr z marginesami w Google Maps [1]: dopełnienie to tylko sposób podania tego samego przesunięcia.

## Decyzja

- Kamera MapLibre nie ma dopełnienia. Widok kamery to środek całego widoku mapy i powiększenie [2].
- Ruch mapy podaje punkt i krawędzie zasłonięte w chwili ruchu. `CoveredEdges` przelicza punkt na kamerę (`cameraShowing`), kamerę z powrotem na punkt (`focusOf`) i granicę punktów na granicę kamer (`cameraBounds`). Innych przeliczeń nie ma.
- Zmiana samych krawędzi nie rusza mapy. Obraz mapy stoi, dopóki osoba albo czynność nie wyda nowego ruchu.
- Widok po geście osoby wraca do ekranu jako punkt w środku części odkrytej przy bieżących krawędziach.
- Granica gestu trzyma w terenie część odkrytą, jak przy dopełnieniu. Jej prostokąt przelicza ta sama geometria (`cameraBounds`).

## Konsekwencje

- Dobrze: zamknięcie karty, wzrost karty i arkusz z boku nie dają ruchu mapy z samej budowy kamery.
- Dobrze: reguła „obraz stoi przy zmianie zasłonięcia” ma jedno miejsce i test (`CoverPictureTest`).
- Gorzej: ekran przechodzi na punkty i krawędzie po kawałku (#4826–#4828). Do końca przejścia zapamiętane widoki są punktami przy krawędziach z chwili zapisu.

## Źródła

1. [Google Maps SDK for Android: Map padding](https://developers.google.com/maps/documentation/android-sdk/map#map_padding)
2. [MapLibre Native](https://maplibre.org/projects/native/)
