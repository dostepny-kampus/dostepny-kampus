# Zbiór zdań i protokół nagrań do pomiaru rozpoznawania mowy

Pomiar wariantów Whispera (#1515) i trafności intencji (#1527) potrzebuje zdań z naszej domeny, a nie ogólnego polskiego. Strona opisuje zbiór zdań i to, jak je nagrywamy. Nagrania to dane osobowe, więc w repozytorium są tylko teksty i transkrypcje.

## Zbiór zdań

Plik [`zdania.csv`](zdania.csv) ma 190 zdań. Zdania pochodzą z projektu dialogu i tekstów odpowiedzi asystenta (#1455). Są w nich polecenia, nazwy grup barier, symbole budynków oraz „tak”, „nie” i „anuluj”.

| Kolumna | Treść |
| --- | --- |
| `id` | numer zdania, np. `Z001`; nazwa pliku nagrania to ten numer i znak osoby nagrywającej, np. `Z001-N2.wav` |
| `kategoria` | rodzaj zdania, tabela niżej |
| `wzorzec` | tekst do przeczytania; wzorzec dla WER (`scripts/wer.py`) |
| `intencja` | oczekiwana intencja: zgłoszenie, pytanie o wejście, salę, windę i toaletę, bariery, kartę budynku, polecenie albo „spoza zakresu” |
| `budynek` | oczekiwany symbol budynku albo puste pole |
| `grupa` | oczekiwana grupa barier albo puste pole |

| Kategoria | Zdań | Po co |
| --- | --- | --- |
| zgłoszenie pełne | 60 | budynek i grupa w jednym zdaniu, 10 grup po 6 sformułowań |
| zgłoszenie bez budynku | 30 | grupa bez budynku: asystent bierze budynek z ekranu |
| zgłoszenie bez grupy | 7 | asystent ma dopytać o grupę (`US19.2`) |
| pytanie | 40 | wejście, sala, winda i toaleta, bariery, karta budynku |
| polecenie | 16 | „tak”, „nie”, „anuluj”, „pomoc”, „powtórz”, „wróć” |
| odpowiedź o grupę | 20 | krótka odpowiedź na pytanie o grupę |
| nazwa budynku | 10 | symbol budynku czytany na głos, np. „ce trzynaście” |
| „nie” w treści zgłoszenia | 3 | „nie działa winda” to zgłoszenie, nie odmowa |
| spoza zakresu | 4 | asystent ma odmówić i podpowiedzieć |

## Protokół nagrań

| Element | Ustalenie |
| --- | --- |
| Kto nagrywa | co najmniej 4 osoby, w tym 2 w wieku 60+; każda czyta wszystkie zdania |
| Zgoda | pisemna zgoda przed nagraniem. Podaje cel (pomiar rozpoznawania mowy w projekcie), miejsce przechowywania, czas (do końca projektu) i prawo wycofania. Tekst jak w [scenariuszu wywiadu](../../ux/scenariusz-wywiadu.md#4-zgoda-uczestnika-do-odczytania-i-podpisu), z dopiskiem o nagraniu głosu |
| Sprzęt | telefon referencyjny (#1454), mikrofon telefonu trzymanego jak przy mówieniu do asystenta |
| Format | WAV, 16 kHz, mono, 16 bitów, jak nagranie aplikacji (`InMemoryRecording`) |
| Warunki | każde zdanie w ciszy; zdania z kategorii „zgłoszenie pełne” także z gwarem korytarza z głośnika (ok. 60 dB) |
| Przechowywanie | dysk zespołu z dostępem tylko dla zespołu, poza repozytorium; usunięcie po zakończeniu projektu albo po wycofaniu zgody |
| W repozytorium | tylko `zdania.csv` i transkrypcje wariantów w formacie `wzorzec,transkrypcja` dla `scripts/wer.py` i `scripts/slot_accuracy.py`, bez nagrań i bez danych osób |
| Oznaczenie osoby | znak `N1`, `N2`… zamiast imienia; wiek tylko jako „60+” albo „poniżej 60” |

## Otwarte pytania

- Czy są nagrania z ćwiczenia 1 kursu (porównanie ASR) i zgoda osób na ich użycie w tym pomiarze?
- Kto nagrywa zdania i do kiedy?
