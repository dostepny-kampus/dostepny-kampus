# ADR-0019: Atrybucja OpenMapTiles i OpenStreetMap w rogu mapy

Status: przyjęta, zastępuje punkt ADR-0014 o atrybucji. Data: 2026-12-03. Źródło: NFR-37, NFR-53, US1.4.

## Kontekst i problem

ADR-0014 zostawił w rogu mapy tylko podpis OpenStreetMap, a OpenFreeMap i OpenMapTiles przeniósł do źródeł pod „ⓘ”.

Licencja OpenMapTiles wymaga podpisu w rogu przeglądanej mapy elektronicznej [1]. Przycisk informacji dopuszcza tylko przy mapie zbyt małej na widoczny podpis [2]. OpenFreeMap nie wymaga swojej nazwy, ale wymaga atrybucji OpenMapTiles i OpenStreetMap [3].

Mapa V1, C1 i R1 zajmuje większość ekranu. Między podpisem OpenStreetMap a „ⓘ” zostaje wolne miejsce, więc wyjątek dla małej mapy nas nie dotyczy.

## Rozważone opcje

- Jedna plakietka z dwoma odnośnikami w jednym wierszu: „© OpenMapTiles · © OpenStreetMap”.
- Dwie osobne plakietki obok siebie: dwie ramki i dwa cienie w rogu mapy.
- Jedna plakietka zawsze w dwóch wierszach: wyższa, zasłania więcej mapy nad dolną krawędzią.
- Jeden odnośnik z menu źródeł: dodatkowy element i jedno dotknięcie więcej do strony licencji.

## Decyzja

- W rogu każdej mapy (V1, C1, R1) stoi jedna plakietka „© OpenMapTiles · © OpenStreetMap” [1], [4].
- Każda nazwa jest osobnym odnośnikiem do strony licencji swojego źródła. Każdy ma obszar dotyku co najmniej 48 dp, a TalkBack czyta je jako dwa odnośniki (NFR-53).
- Podpis rośnie z czcionką systemu. Gdy oba odnośniki nie mieszczą się w jednym wierszu, plakietka łamie się na dwa wiersze.
- OpenFreeMap i MapLibre zostają w „Źródłach danych” pod „ⓘ”, jak ustalił ADR-0014.

## Konsekwencje

- Dobrze: podpis stoi tam, gdzie wymaga licencja OpenMapTiles, bez zmiany podkładu i biblioteki mapy.
- Dobrze: jedna ramka w rogu, jak dotąd; plakietka jest szersza, ale nie wyższa.
- Gorzej: przy dużej czcionce plakietka ma dwa wiersze i zasłania więcej rogu mapy.

## Źródła

1. [OpenMapTiles: licencja](https://github.com/openmaptiles/openmaptiles/blob/master/LICENSE.md)
2. [OpenMapTiles: atrybucja](https://openmaptiles.org/docs/terminology/attribution/)
3. [OpenFreeMap](https://openfreemap.org/)
4. [OSMF: wytyczne atrybucji](https://osmfoundation.org/wiki/Licence/Attribution_Guidelines)
