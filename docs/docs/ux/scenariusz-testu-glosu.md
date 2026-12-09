# Scenariusz testu zgłoszenia głosem z osobami starszymi

| Element | Ustalenie |
| --- | --- |
| Cel | Sprawdzić, czy osoba starsza zgłasza barierę głosem co najmniej tak dobrze, jak dotykiem i kiedy asystent oddaje sprawę formularzowi V4 |
| Metoda | test z myśleniem na głos, każdy uczestnik robi to samo zgłoszenie dwa razy: głosem i dotykiem |
| Uczestnicy | co najmniej 5 osób w wieku 60+ z grupy Odwiedzającego (NFR-24, M-3); Zbierający nie biorą udziału |
| Czas | ok. 30 minut na osobę |
| Wynik | arkusz notatek, SUS dla obu sposobów, porównanie miar i wnioski do raportu z testu (issue 1495) |

Test domyka epik głosu (#1450). Przebieg rozmowy opisuje projekt dialogu (#1455), arkusz asystenta (#1508) i historyjka US19 na stronie [Potrzeby i historyjki](../wymagania/potrzeby-i-historie.md). Przebieg testu jest taki sam jak w [teście etapu 7](../raporty/ux/etap-6.md#scenariusze-testu-z-uzytkownikami-etap-7), zmienia się tylko zadanie i miary.

## Przygotowanie

| Element | Ustalenie |
| --- | --- |
| Zgoda | tekst ze [scenariusza wywiadu](scenariusz-wywiadu.md#4-zgoda-uczestnika-do-odczytania-i-podpisu) z dopiskiem: „Gdy mówi Pani do asystenta, telefon wysyła wypowiedź na serwer projektu tylko po to, by zamienić ją na tekst. Serwer jej nie zapisuje. My nie nagrywamy obrazu ani głosu, notujemy na kartce.” |
| Telefon | telefon zespołu z Androidem i aplikacją z bieżącego sprintu, czcionka taka, jakiej uczestnik używa u siebie; dźwięk ustawiony tak, by uczestnik słyszał odpowiedź |
| Dane | serwer testowy z budynkiem A-1 jak w teście etapu 7; usługa mowy włączona |
| Konto | konto testowe Odwiedzającego, zalogowane przed testem, żeby logowanie nie mieszało się z porównaniem |
| Miejsce | ciche pomieszczenie; jedno zadanie dodatkowe z hałasem tła (Z3) |
| Prowadzący | czyta sytuację, nie podpowiada; po 2 minutach bez postępu pyta „Co chce Pani zrobić?” |

## Zadania

Połowa uczestników zaczyna od głosu, połowa od dotyku: U1, U3 i U5 głosem, U2 i U4 dotykiem. Dzięki temu drugie podejście nie wygrywa tylko dlatego, że uczestnik zna już zadanie.

| Zadanie | Sytuacja do odczytania | Kryterium sukcesu | Ścieżka wzorcowa | Wymaganie |
| --- | --- | --- | --- | --- |
| Z1 głosem | „Winda w budynku A-1 nie działa. Proszę to zgłosić, mówiąc do telefonu. Przycisk »Asystent« jest na mapie.” | zgłoszenie ma potwierdzenie „Dziękujemy.” | „Asystent”, „Mów”, jedno zdanie o windzie, krok 1 V4 z budynkiem i grupą, zdjęcie, „Wyślij” | US19.1, US19.2 |
| Z2 dotykiem | „Przy wejściu do A-1 stoi wysoki próg. Proszę to zgłosić bez mówienia do telefonu.” | zgłoszenie ma potwierdzenie „Dziękujemy.” | „Zgłoś barierę”, zdjęcie, grupa, piętro, „Wyślij” | US4.1 |
| Z3 głosem w hałasie | prowadzący włącza nagranie gwaru z korytarza: „Proszę jeszcze raz zgłosić głosem, że w A-1 nie ma podjazdu.” | zgłoszenie wysłane głosem albo przez V4 po przejściu asystenta | jak Z1; po 2 nieudanych próbach V4 z rozpoznanymi polami | US19.5 |
| Z4 rezygnacja | „W połowie zgłoszenia proszę się rozmyślić i przerwać.” | asystent kończy rozmowę, nic nie zostaje wysłane | „Anuluj” albo „Zamknij” | US19.4 |

Po Z1 prowadzący pyta: „Czy wiedziała Pani, kiedy telefon słucha?”. Odpowiedź „nie” zapisujemy jako problem stanu „Słucham”.

## Arkusz notatek

Jeden wiersz to jedno zadanie jednej osoby.

| Uczestnik | Zadanie | Sukces: sam / z podpowiedzią / nie | Czas (s) | Powtórzenia wypowiedzi | Przejście do V4 | Cytaty i uwagi |
| --- | --- | --- | --- | --- | --- | --- |
| U1 | Z1 | | | | | |

## Miary

| Miara | Jak liczymy | Próg | Źródło progu |
| --- | --- | --- | --- |
| Skuteczność głosem | uczestnicy, którzy sami wysłali zgłoszenie w Z1 | ≥ 4 z 5 | jak M-4 |
| Skuteczność dotykiem | to samo dla Z2 | ≥ 4 z 5 | jak M-4 |
| Czas zadania | mediana od przeczytania sytuacji do „Dziękujemy.”, osobno głosem i dotykiem | notujemy bez progu: myślenie na głos wydłuża czas | — |
| Powtórzenia | liczba próśb asystenta o powtórzenie w Z1 i Z3, na uczestnika | notujemy bez progu | US19.5 |
| Przejścia do V4 | uczestnicy, których asystent przeniósł do V4 po 2 nieudanych próbach, osobno w ciszy i w hałasie | notujemy bez progu | US19.5 |
| Rezygnacja | uczestnicy, którzy w Z4 przerwali bez wysłania | 5 z 5 | US19.4 |
| Satysfakcja | średni wynik SUS osobno po zadaniach głosem i dotykiem | ≥ 68 dla obu | M-3, NFR-24 |

SUS liczymy jak w [metrykach etapu 6](../raporty/ux/etap-6.md#metryki). Uczestnik wypełnia ankietę dwa razy: po zadaniach głosem i po zadaniach dotykiem.

## Otwarte pytania

- Kto rekrutuje uczestników i kiedy: test musi się odbyć przed pokazem 28.01.2027 (pytanie do właściciela w #1545).
- Telefon i sieć na teście: telefon referencyjny i maszyna serwera mowy z #1454.
