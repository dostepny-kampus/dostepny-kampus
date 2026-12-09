# Macierz śledzenia

Macierz pokazuje, z czego wynika każde wymaganie: potrzeba N → historyjka US → kryterium akceptacji USx.y → przypadek użycia UC → scenariusz. Dzięki niej widać, że nie ma historyjki bez potrzeby ani kryterium bez scenariusza. Testy pokazuje osobna strona opisana niżej, a w kolejnych fazach do łańcucha dojdą zadania, PR i kod.

!!! warning "Tabele generowane — nie edytuj ich ręcznie"
    Tabelę „Jak czytać” pisze się ręcznie. Pozostałe tabele i liczby tworzy budowa dokumentacji z bieżących dokumentów i plików `.feature`, tak jak stronę pokrycia testami. W repozytorium ich miejsca są puste, więc PR z nowymi scenariuszami nie mają tu konfliktów. Kontrola `python scripts/verify.py` kończy się błędem, gdy ktoś wpisze tabelę do pliku.

## Jak czytać

| Kolumna | Skąd pochodzi |
| --- | --- |
| N (potrzeba) | Potrzeby powiązane z historyjką na stronie [Potrzeby i historyjki](potrzeby-i-historie.md). Historyjka może służyć kilku potrzebom. |
| US (historyjka), AC (kryterium akceptacji) | Jeden wiersz to jedno kryterium akceptacji. Numer kryterium zaczyna się od numeru historyjki. |
| UC (przypadek użycia) | Przypadki ze strony [Przypadki użycia](przypadki-uzycia.md), które odwołują się do historyjki albo kryterium. |
| Scenariusz | Scenariusze z katalogu `specs/` oznaczone tagiem kryterium, na przykład `@US1.1`. Tag funkcji obejmuje wszystkie jej scenariusze. |

Tag `@do-ustalenia` oznacza scenariusz zależny od ustalenia, którego jeszcze nie ma. Do ustalenia taki scenariusz nie blokuje CI. Obecnie żaden scenariusz nie ma tego tagu.

Skrypt czyta powiązania z tabel i nagłówków. Identyfikator w pierwszej kolumnie wiersza to definicja, a identyfikatory w pozostałych kolumnach to powiązania. US14 (logowanie) jest historyjką umożliwiającą: nie ma własnej potrzeby, a służy N2 i N8.

## Podsumowanie

<!-- podsumowanie:start -->
<!-- podsumowanie:end -->

## Potrzeby i historyjki

<!-- potrzeby:start -->
<!-- potrzeby:end -->

## Kryteria, przypadki użycia i scenariusze

<!-- macierz:start -->
<!-- macierz:end -->

## Reguły biznesowe i scenariusze

Reguły BR-1…BR-6 opisuje strona [Role i uprawnienia](../biznes/role.md), pozostałe — [Reguły biznesowe](../biznes/reguly.md). Każda reguła ma mieć co najmniej jeden scenariusz z jej tagiem, na przykład `@BR-7`.

<!-- reguly:start -->
<!-- reguly:end -->

## Scenariusze i testy

Każdy scenariusz ma tag warstwy, w której jest sprawdzany:

- `@aplikacja`: kroki „Wtedy” opisują to, co osoba widzi albo co zostaje w telefonie,
- `@serwer`: kroki „Wtedy” opisują to, co rozstrzyga serwer, na przykład odrzucenie próby, stan zgłoszenia albo plik eksportu.

Scenariusz ma oba tagi, gdy kroki „Wtedy” mówią wprost o obu stronach.

Scenariusz z tagiem `@aplikacja` ma mieć test Androida ze znacznikiem w KDoc tuż nad funkcją testu:

- pełny: `/** Scenariusz: <plik>.feature: <nazwa scenariusza> */`,
- tylko część kroków „Wtedy”: `/** Scenariusz (częściowo): <plik>.feature: <nazwa scenariusza> */`.

Znacznik pełny stoi nad testem, który przechodzi cały scenariusz. Taki test wykonuje krok „Jeżeli” i sprawdza wszystkie kroki „Wtedy”. Sprawdza też połączenie części aplikacji, których scenariusz dotyczy. Kilka testów, z których każdy sprawdza jeden krok osobno, nie daje pełnego pokrycia.

Wiersze tabeli „Przykłady” to warianty scenariusza. Każdy wariant może mieć własny test całej ścieżki ze znacznikiem wiersza:

- `/** Scenariusz (przykład: <wiersz>): <plik>.feature: <nazwa scenariusza> */`,
- `/** Scenariusz (częściowo, przykład: <wiersz>): <plik>.feature: <nazwa scenariusza> */`.

Wiersz podaje się pierwszą komórką, gdy ma ją tylko jeden wiersz. W innym razie podaje się wszystkie komórki rozdzielone znakiem `|`. Szablon jest „pełny”, gdy ma pełny znacznik całego scenariusza albo pełny znacznik każdego wiersza.

Przykład: `/** Scenariusz: przegladanie-mapy.feature: Instrukcja przy pierwszym uruchomieniu. */`. Komentarze `//` nie są dozwolone w kodzie Kotlin.

Scenariusz z tagiem `@serwer` nie ma znacznika. Wykonuje go zestaw Cucumber w testach serwera, który czyta plik z katalogu `specs/` wprost. Zestaw wykonuje scenariusze `@serwer` bez tagu `@do-zrobienia`, a krok bez definicji daje czerwony test. Strona pokrycia liczy taki scenariusz jako „pełny” w warstwie serwera, gdy zestaw wskazuje jego plik.

Tag `@do-zrobienia` można dać też jednej tabeli „Przykłady” szablonu scenariusza: Gherkin pozwala podzielić przykłady na kilka tabel, a tag nad tabelą odkłada tylko jej wiersze. Zestaw Cucumber wykonuje pozostałe wiersze, więc warstwa serwera szablonu ma stan „częściowo”, gdy część wierszy jest odłożona, „pełny”, gdy żaden, i „brak”, gdy każdy. Komentarz nad tagiem przy tabeli też podaje numer otwartego zadania, na przykład:

```gherkin
    # kroki serwera: #1242
    @do-zrobienia
    Przykłady:
      | rola        | czynność           |
      | Weryfikator | oznaczenie piętra  |
```

Kontrola nowych i zmienionych scenariuszy przyjmuje szablon, którego każdy wiersz ma test albo leży w tabeli z takim tagiem.

Pokrycie nie może spaść: scenariusz, który miał test pełny albo częściowy, nie może go stracić. Nowy scenariusz i scenariusz ze zmienionymi krokami wchodzi z pełnym testem. Gdy testu jeszcze nie ma, scenariusz dostaje tag `@do-zrobienia`, a komentarz nad tagiem podaje numer otwartego zadania, na przykład `# test w #1189`. Obie reguły sprawdza CI względem gałęzi docelowej.

Tabela [Pokrycie scenariuszy testami](../_generated/pokrycie-testami.md) ma wiersz dla każdego scenariusza: jego kryteria i reguły, testy (moduł, klasa i funkcja testu) i stan „pełny”, „częściowo” albo „brak”. Ma tyle wierszy, ile scenariuszy, dlatego jest na osobnej stronie. Strony nie ma w repozytorium: powstaje przy budowie dokumentacji, więc zmiana testu nie zmienia żadnego pliku dokumentacji.

## Dziury

Dziura to brak ogniwa w łańcuchu. Skrypt szuka siedmiu rodzajów:

- potrzeba bez historyjki i historyjka bez potrzeby;
- historyjka bez kryteriów akceptacji i kryterium bez scenariusza;
- przypadek użycia bez historyjki;
- reguła bez scenariusza;
- scenariusz bez tagu kryterium i reguły, czyli taki, który nie sprawdza żadnego wymagania.

Każda dziura jest błędem kontroli `python scripts/verify.py`. Pusta lista spełnia warunek końca fazy A: zero dziur.

<!-- dziury:start -->
<!-- dziury:end -->
