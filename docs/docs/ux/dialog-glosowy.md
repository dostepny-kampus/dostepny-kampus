# Projekt dialogu głosowego

Projekt rozmowy z asystentem głosowym: jak asystent zbiera dane, kiedy dopytuje, kiedy prosi o potwierdzenie i kiedy oddaje sprawę formularzowi V4. Dialog prowadzi serwer ([ADR-0018](../architektura/decyzje/0018-silnik-dialogu-na-serwerze.md)), a aplikacja nagrywa wypowiedź, pokazuje odpowiedź tekstem i wykonuje zwróconą czynność. Źródła: `US19`, `BR-8`, `NFR-27`, `NFR-42`, #1455.

## Model dialogu

Dialog jest ramkowy (wypełnianie pól) z inicjatywą mieszaną. Jedno zdanie może wypełnić kilka pól naraz, a asystent pyta tylko o pola, których brakuje.

| Pole | Skąd | Pytanie, gdy brakuje |
| --- | --- | --- |
| Budynek | z wypowiedzi albo z budynku otwartego na ekranie; „tam”, „w nim” odnoszą się do budynku z poprzedniej tury | „Powiedz proszę, o który budynek kampusu pytasz.” |
| Grupa barier | z wypowiedzi, słownik grup barier | „Powiedz proszę, czego dotyczy bariera: wejścia, schodów, przejścia czy toalety.” |
| Zdjęcie | aparat w formularzu V4 | „Zrób teraz zdjęcie bariery przy budynku {budynek}.” |
| Pozycja | z V4, bez pytania (`NFR-27`) | — |

Zgłoszenie barier przysługuje tylko rolom z V4. Gość, który powie, że chce zgłosić barierę, słyszy prośbę o zalogowanie i przechodzi do L1 (`BR-8`).

## Ugruntowanie

Każda tura przechodzi przez bramkę, zanim asystent coś zrobi:

1. **Pewność rozpoznania poniżej 0,45 albo nierozpoznana wypowiedź** (cisza, szum, zdanie spoza słownika): asystent prosi o powtórzenie innymi słowami. Cisza i szum nie są odpowiedzią.
2. **Kilka pasujących wartości** (np. dwa budynki o podobnej nazwie): asystent wymienia je i prosi o wybór; wartości są też przyciskami.
3. **Pewność od 0,45 do 0,80 albo niepewny budynek:** asystent pyta „Czy masz na myśli „{wartość}”?” z przyciskami „Tak” i „Nie”.
4. **Pewność od 0,80:** asystent wykonuje czynność bez pytania.

Zgłoszenie zawsze kończy się jawnym potwierdzeniem w V4 przed wysłaniem (`US19.1`), także gdy wszystkie pola przyszły w jednym zdaniu.

## Błąd rozpoznania

- Po pierwszej nieudanej turze asystent prosi o powtórzenie innymi słowami albo o wskazanie budynku na mapie.
- Po drugiej nieudanej turze przechodzi do formularza V4 z polami, które zdążył rozpoznać.

Liczba prób to 2 (`US19.5`), tak jak na serwerze (`GroundingGate`). Trzecia prośba o powtórzenie wydłuża zgłoszenie bardziej niż wpisanie pól ręcznie. Osoba starsza po dwóch nieudanych próbach częściej rezygnuje, niż próbuje dalej.

## Polecenia globalne

| Polecenie | Przykłady | Skutek |
| --- | --- | --- |
| Tak | „tak”, „zgadza się”, „potwierdzam”, „okej” | potwierdza propozycję |
| Nie | „nie”, „to nie to”, „źle” | odrzuca propozycję; asystent wraca do pytania o grupę barier, zdjęcie i rozpoznane pola zostają (`US19.3`) |
| Anuluj | „anuluj” | w każdym kroku kończy dialog bez wysłania zgłoszenia (`US19.4`) |
| Pomoc | „pomoc”, „co umiesz” | otwiera pomoc asystenta |

Serwer na `sprint/5` traktuje „anuluj” jak „nie” (`ConfirmationExtractor`), więc dialog trwa dalej; to rozbieżność z `US19.4` do poprawki w kodzie, projekt jej nie przejmuje.

Zdania zaczynające się od „nie” i opisujące usterkę („nie działa winda”, „nie da się wjechać”) nie są odmową, tylko treścią zgłoszenia. „Powtórz” i „wróć” to przyciski ekranu dialogu, nie polecenia mowy: serwer ich nie rozpoznaje. „Powtórz” odtwarza ostatnią odpowiedź, „Wróć” zamyka arkusz bez zmian na ekranie. Ekran dialogu ma je od wersji z makiet hi-fi (#1510); do tego czasu arkusz zamyka się gestem albo przyciskiem systemowym.

## Ton odpowiedzi

Gdy wypowiedź brzmi na zdenerwowaną, asystent zaczyna odpowiedź zdaniem uspokajającym („Rozumiem, że to utrudnia poruszanie się.”) i trzyma ten ton przez trzy kolejne tury. Treść odpowiedzi się nie zmienia.

## Przykładowe rozmowy

### Wszystko w jednym zdaniu, osoba zalogowana

> Osoba: Przy wejściu do C-13 są schody bez podjazdu.
>
> Asystent: Zrób teraz zdjęcie bariery przy budynku C-13.
>
> (V4 z budynkiem C-13 i grupą „schody”; osoba robi zdjęcie i potwierdza w formularzu.)

### Brakująca grupa barier

> Osoba: Chcę zgłosić barierę w A-1.
>
> Asystent: Powiedz proszę, czego dotyczy bariera: wejścia, schodów, przejścia czy toalety.
>
> Osoba: Winda nie działa.
>
> Asystent: Zrób teraz zdjęcie bariery przy budynku A-1.

### Niepewny budynek

> Osoba: Zgłaszam schody w C-3.
>
> Asystent: Czy masz na myśli „C-13”?
>
> Osoba: Nie.
>
> Asystent: W porządku, powiedz proszę jeszcze raz, w czym możemy Ci pomóc.

### Dwie nieudane próby

> Osoba: (szum)
>
> Asystent: Nie dosłyszeliśmy dokładnie — powtórz proszę albo wskaż budynek na mapie.
>
> Osoba: (niezrozumiałe)
>
> Asystent: Otwieramy prosty formularz bariery, żebyś mógł dokończyć.
>
> (V4 z polami rozpoznanymi do tej pory.)

### Gość

> Osoba: Chcę zgłosić barierę.
>
> Asystent: Aby dodać barierę, zaloguj się na swoje konto.

### Pytanie spoza zakresu

> Osoba: Kiedy jest tramwaj na plac Grunwaldzki?
>
> Asystent: Pomagamy w poruszaniu się po kampusie PWr: pytaj o wejścia, sale, windy lub bariery.

## Teksty odpowiedzi

Źródło tekstów w aplikacji i na serwerze (`dialogue.nlg.ResponseGenerator`). `{budynek}` i `{sala}` wstawia serwer; gdy budynku nie ma, używa wariantu bez nazwy.

| Sytuacja | Tekst |
| --- | --- |
| Prośba o powtórzenie | Nie dosłyszeliśmy dokładnie — powtórz proszę albo wskaż budynek na mapie. |
| Potwierdzenie wartości | Czy masz na myśli „{wartość}”? / Czy dobrze Cię zrozumieliśmy? |
| Wybór wartości | Wybierz proszę: {wartości}. / Które miejsce na kampusie masz na myśli? |
| Brak budynku | Powiedz proszę, o który budynek kampusu pytasz. |
| Brak grupy barier | Powiedz proszę, czego dotyczy bariera: wejścia, schodów, przejścia czy toalety. |
| Prośba o zdjęcie | Zrób teraz zdjęcie bariery przy budynku {budynek}. / Zrób teraz zdjęcie bariery aparatem. |
| Przejście do V4 | Otwieramy prosty formularz bariery dla budynku {budynek}. / Otwieramy prosty formularz bariery, żebyś mógł dokończyć. |
| Zapisane zgłoszenie | Zapisaliśmy barierę przy budynku {budynek} do sprawdzenia. / Gotowe, zapisaliśmy Twoją decyzję. |
| Wymagane logowanie | Aby dodać barierę, zaloguj się na swoje konto. |
| Odmowa | W porządku, powiedz proszę jeszcze raz, w czym możemy Ci pomóc. |
| Pomoc | Otwieramy pomoc — pytaj o wejścia, sale, windy, toalety albo bariery. |
| Spoza zakresu | Pomagamy w poruszaniu się po kampusie PWr: pytaj o wejścia, sale, windy lub bariery. |
| Wejście | Pokazujemy polecane wejście do budynku {budynek}. |
| Bariery budynku | Sprawdzamy aktywne bariery przy budynku {budynek}. |
| Winda i toalety | Pokazujemy informacje o windzie i toaletach w budynku {budynek}. |
| Karta budynku | Otwieramy opis budynku {budynek}. |
| Sala | Pokazujemy salę {sala} w budynku {budynek}. / Podaj proszę numer sali, której szukasz. |
| Ton uspokajający (przedrostek) | Rozumiem, że to utrudnia poruszanie się. / Spokojnie, przejdziemy przez to krok po kroku. |
