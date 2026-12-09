# Etap 6: pomoc w aplikacji, scenariusze testu i metryki

Etap 6 kursu wymaga realizacji projektu z instrukcją, pomocą dla nowej osoby, scenariuszami testów i metrykami. Strona opisuje aplikację z gałęzi `sprint/5` z 2 grudnia 2026 roku.

Testu z użytkownikami tu nie przeprowadzamy, bo to etap 7. Strona daje gotowy plan: zadania, przebieg i miary z progami. Wyniki testu dopiszemy w etapie 7.

## Co z projektu działa w aplikacji

Ekrany pochodzą z [listy ekranów](../../ux/wymagania-ekranow.md#lista-ekranow). Kolumna „Stan” mówi, czy ekran ma kod w module aplikacji na `sprint/5`.

| Rola | Ekrany | Stan |
| --- | --- | --- |
| Gość i Odwiedzający | V1 Mapa kampusu, V2 Karta budynku, V4 Zgłoszenie szybkie, V5 Pomoc, L1 Prośba o logowanie, L2 Konto | w aplikacji |
| Zbierający | C1 Pomiar pozycji, C2 Formularz zgłoszenia, C3 Moje zgłoszenia, C4 Synchronizacja i wybór wersji, C5 Piętra obejrzane, C6 Zmiana oznaczenia wejścia, C7 Usunięcie bariery | w aplikacji |
| Weryfikator | R1 Kolejka weryfikacji, R2 Sprawdzenie zgłoszenia | w aplikacji |
| Koordynator | K1 Postęp inwentaryzacji, K2 Zaproszenie, K3 Eksport | w aplikacji |
| Zbierający, hipoteza N11 | zgłoszenie bariery głosem | w toku, #1450 |

Pełne zmiany z kolejnych sprintów opisują raporty kursu „Mobilne systemy informatyczne”, np. [Sprint 4](../sprint-4.md).

## Instrukcja dla nowej osoby

Instrukcja to ekran [V5 Pomoc](../../ux/wymagania-ekranow.md#v5-pomoc) z trzema krokami (US5.1). Treść kroków pochodzi z aplikacji.

| Krok | Tytuł | Treść w aplikacji | Obraz w kroku |
| --- | --- | --- | --- |
| 1 z 3 | Znajdź budynek | „Wpisz symbol budynku w polu na górze mapy, np. C-13. Pokażemy opis budynku: jego wejścia i bariery.” | pole „Szukaj budynku, np. C-13” |
| 2 z 3 | Co znaczy „Dostępne” | „Napis »Dostępne« przy wejściu znaczy, że wejdziesz bez pokonywania stopni: z poziomu chodnika, pochylnią albo podnośnikiem.” | wejście „Wejście dostosowane”, drzwi 120 cm |
| 3 z 3 | Zgłoś barierę | „Aby zgłosić barierę, potrzebne jest konto. Możesz je założyć teraz w »Konto«.” | — |

Zachowanie instrukcji:

- przy pierwszym uruchomieniu otwiera się sama przed mapą;
- „Pomiń instrukcję” i „Wstecz” w kroku 1 otwierają mapę, a aplikacja zapamiętuje, że instrukcja była pokazana;
- później otwiera ją pozycja „Pomoc” w pasku dolnym; „Wstecz” w kroku 1 wraca wtedy do poprzedniego ekranu;
- krok zmienia przycisk „Dalej”, a nie przesunięcie palcem (NFR-53); w ostatnim kroku przycisk ma napis „Zacznij”;
- nad treścią stoi numer kroku i pasek z trzech odcinków (NFR-21).

<figure markdown>
![Instrukcja V5, krok 1 z 3 „Znajdź budynek”: pole wyszukiwania jako przykład, przyciski Dalej i Pomiń instrukcję, pasek dolny z wybraną pozycją Pomoc](../obrazy/app-pomoc.png){: width="240" }
<figcaption>V5 w aplikacji, krok 1 z 3</figcaption>
</figure>

### Instrukcja w punktach

Ta lista to krótka instrukcja do wydruku dla uczestnika testu i dla osoby, która pomaga mu w domu. Napisy w cudzysłowie są w aplikacji.

| Chcę… | Co zrobić |
| --- | --- |
| znaleźć budynek | Na mapie dotknij pola „Szukaj budynku, np. C-13”, wpisz symbol i dotknij wyniku. Bez wpisywania: „Pokaż listę”. |
| wiedzieć, którym wejściem wejdę bez schodów | W opisie budynku szukaj wejścia z napisem „Dostępne”. Pod wejściem jest źródło i data, np. „Sprawdzone na miejscu”. |
| dojść do sali | W tym samym polu wpisz budynek i salę, np. `A-1 329`. Aplikacja pokaże plan piętra i drogę w krokach. |
| zrozumieć znaki na mapie | Otwórz „Legenda i źródła mapy”. |
| zgłosić barierę | Dotknij „Zgłoś barierę” w pasku dolnym. Za pierwszym razem zaloguj się albo załóż konto, potem zrób zdjęcie i dotknij „Wyślij”. |
| wrócić | Dotknij „Wstecz” w lewym górnym rogu albo użyj przycisku wstecz telefonu. |

## Pomoc poza instrukcją

Osoba, która pominęła V5, dostaje pomoc w miejscu, w którym jej potrzebuje. Tabela podaje teksty z aplikacji.

| Sytuacja | Pomoc w aplikacji | Wymaganie |
| --- | --- | --- |
| wpisany symbol nie pasuje do żadnego budynku | „Sprawdź zapis, np. C-13, albo wybierz budynek z listy.” | US1.1 |
| wpisany sam numer sali, którego nie ma w żadnym budynku, np. „999” | „Dopisz budynek do numeru sali. Na przykład: A-1 329.” | US18.1 |
| znak na mapie jest niejasny | panel „Legenda i źródła mapy” z nazwą każdego znaku | US1.4 |
| telefon nie ma internetu | linia „Bez internetu · dane z …” z datą ostatniego pobrania | NFR-10 |
| Gość dotyka „Zgłoś barierę” | L1 mówi, po co konto: „Konto chroni mapę przed fałszywymi informacjami.”; „Nie teraz” wraca bez logowania | US14.2 |
| aplikacja prosi o lokalizację | zdanie z powodem przed oknem telefonu: „Sprawdzimy ją tylko teraz i nie będziemy Cię śledzić.” | NFR-27 |
| osoba jest poza terenem PWr | przed zdjęciem: „Jesteś poza terenem PWr. Zdjęcie bariery wyślesz tylko na terenie Politechniki.” | US4.9 |
| pytanie o piętro | nad listą pięter linia „Budynek …” z bieżącej pozycji | US4.5 |
| zgłoszenie czeka na sieć | „Wyślemy wszystko sami, gdy internet wróci.” | US9.2 |
| logowanie wygasło | pasek „Logowanie wygasło.” z przyciskiem „Zaloguj się” | US14.4 |

<figure markdown>
![Ekran konta przy pierwszym zgłoszeniu: aby zgłosić barierę, potrzebne jest konto; przyciski Zaloguj się, Załóż konto i Nie teraz](../obrazy/app-konto-wymagane.png){: width="240" }
<figcaption>L1: pomoc przy pierwszym zgłoszeniu</figcaption>
</figure>

### Luki w pomocy

| Luka | Skutek | Co sprawdzi test |
| --- | --- | --- |
| Pole na mapie i krok 1 V5 mówią tylko o budynku, choć pole znajduje też salę ([PK-1](przeglad-kognitywny.md#wynik)). | osoba nie wpisze numeru sali | zadanie Z2 |
| Słowo „Dostępne” objaśnia tylko krok 2 V5, który da się pominąć ([PK-12](przeglad-kognitywny.md#wynik)). | „Dostępne” można odczytać jako „otwarte” | pytanie po zadaniu Z1 |
| L1 nie mówi, który przycisk wybrać bez konta ([PK-6](przeglad-kognitywny.md#wynik)). | Gość wybiera „Zaloguj się” i nie ma czym się zalogować | zadanie Z4 |

## Scenariusze testu z użytkownikami (etap 7)

Uczestnicy to osoby z grupy docelowej Odwiedzającego, jak [PE-1](../../ux/persony.md#pe-1-pani-halina-osoba-starsza-planujaca-wizyte) i [PE-4](../../ux/persony.md#pe-4-tomasz-osoba-na-wozku-planujaca-zajecia). Zbierający nie biorą udziału w tym teście (NFR-24).

### Przebieg

| Element | Ustalenie |
| --- | --- |
| Uczestnicy | co najmniej 5 osób w wieku 60+ (NFR-24, M-3); jeśli się uda, także osoba na wózku |
| Zgoda | tekst ze [scenariusza wywiadu](../../ux/scenariusz-wywiadu.md#4-zgoda-uczestnika-do-odczytania-i-podpisu); nie nagrywamy obrazu ani głosu, notujemy na arkuszu |
| Telefon | telefon zespołu z Androidem i aplikacją z `sprint/5`; czcionka taka, jakiej uczestnik używa u siebie, także 200% |
| Dane | serwer testowy z budynkiem A-1 jak w teście systemowym: plan pięter, wejście główne niedostosowane i wejście dostosowane |
| Konto | konto testowe Odwiedzającego dla zadania Z4, podane na kartce |
| Start | aplikacja po instalacji, więc najpierw otwiera się V5; uczestnik sam decyduje, czy ją czyta |
| Metoda | myślenie na głos; prowadzący nie podpowiada, a po 2 minutach bez postępu pyta „Co chce Pani zrobić?” |
| Koniec | ankieta SUS (10 pytań), potem rozmowa: co było trudne i co znaczy „Dostępne” |
| Czas | ok. 30 minut na osobę |

### Zadania

Kolejność jest stała, bo Z1 uczy wyszukiwania potrzebnego w Z2. Ścieżka wzorcowa pochodzi z [przeglądu kognitywnego](przeglad-kognitywny.md).

| Zadanie | Sytuacja do odczytania | Kryterium sukcesu | Ścieżka wzorcowa | Wymaganie |
| --- | --- | --- | --- | --- |
| Z1 | „W czwartek ma Pani wykład w budynku A-1. Proszę sprawdzić, którym wejściem wejdzie Pani bez schodów.” | uczestnik pokazuje wejście „Dostępne” i mówi, gdzie jest | wpisanie `a1`, wynik A-1, wejście „Dostępne” w opisie budynku: do 3 dotknięć od mapy | US1.1, US3.2, M-4 |
| Z2 | „Wykład jest w sali 329. Proszę sprawdzić, jak dojść do niej bez schodów.” | uczestnik czyta pierwszy i ostatni krok drogi | wpisanie `a1 329`, wynik sali, kroki pod nazwą sali | US18.1, US18.2 |
| Z3 | „Proszę sprawdzić, kiedy ktoś ostatnio sprawdzał to wejście.” | uczestnik czyta datę i źródło oznaczenia | opis wejścia w karcie A-1 | US17.3 |
| Z4 | „Winda na 2 piętrze nie działa. Proszę to zgłosić. Login jest na kartce.” | zgłoszenie ma potwierdzenie „Dziękujemy.” | „Zgłoś barierę”, logowanie, zgoda na lokalizację, zdjęcie, grupa „Schody i windy”, piętro, „Wyślij” | US4.1, US14.2 |
| Z5 | „Proszę włączyć tryb samolotowy i znowu sprawdzić wejście do A-1.” | uczestnik znajduje wejście i zauważa linię „Bez internetu” | jak w Z1 | NFR-10 |

Po Z1 prowadzący pyta: „Co znaczy napis »Dostępne«?”. Odpowiedź „otwarte” liczymy jako błędne zrozumienie (PK-12).

### Arkusz notatek

Jeden wiersz to jedno zadanie jednej osoby.

| Uczestnik | Zadanie | Sukces: sam / z podpowiedzią / nie | Czas (s) | Dotknięcia | Błędne dotknięcia i „Wstecz” | Cytaty i uwagi |
| --- | --- | --- | --- | --- | --- | --- |
| U1 | Z1 | | | | | |

## Metryki

Metryki dzielą się na trzy grupy z normy ISO 9241-11 [1]: skuteczność, wydajność i satysfakcja. Progi biorą się z [mierzalnych celów](../../biznes/wizja.md#mierzalne-cele) i wymagań.

| Metryka | Jak liczymy | Próg | Źródło progu |
| --- | --- | --- | --- |
| Skuteczność Z1 | uczestnicy, którzy sami znaleźli wejście dostępne w ≤ 3 dotknięciach od mapy | ≥ 4 z 5 | M-4, US3.2 |
| Skuteczność Z2–Z5 | zadania wykonane samodzielnie, bez podpowiedzi, osobno dla każdego zadania | ≥ 4 z 5 | jak M-4 |
| Zrozumienie „Dostępne” | uczestnicy, którzy opisali „Dostępne” jako wejście bez stopni | ≥ 4 z 5 | US2.1, PK-12 |
| Rezygnacje na L1 | uczestnicy, którzy w Z4 wybrali „Nie teraz” albo przerwali logowanie | notujemy bez progu | PK-5 |
| Liczba dotknięć | mediana dotknięć w zadaniu wobec ścieżki wzorcowej | notujemy bez progu | przegląd kognitywny |
| Błędy | błędne dotknięcia i użycia „Wstecz” w zadaniu, suma na uczestnika | notujemy bez progu | N4 |
| Czas zadania | mediana od przeczytania sytuacji do sukcesu | notujemy bez progu: myślenie na głos wydłuża czas | — |
| Instrukcja V5 | uczestnicy, którzy przeszli V5 do końca, i ci, którzy ją pominęli | notujemy bez progu | US5.1 |
| Satysfakcja | średni wynik SUS [2] | ≥ 68 | M-3, NFR-24 |

Wynik SUS liczymy według Brooke'a [2]: od odpowiedzi nieparzystej odejmujemy 1, a parzystą odejmujemy od 5. Sumę mnożymy przez 2,5. Wynik 68 to średnia z badań porównawczych [3].

Miary M-6, M-7 i M-8 dotyczą działania systemu, a nie testu z ludźmi. Sprawdzają je testy w CI i dane statusów zgłoszeń.

## Test z osobami z innych grup (etap 8)

Etap 8 sprawdza role pracownicze: osoby jak [PE-2](../../ux/persony.md#pe-2-kuba-zbierajacy-na-obchodzie-hipoteza-do-potwierdzenia-w-wywiadach) i [PE-3](../../ux/persony.md#pe-3-marta-weryfikator-i-koordynator-hipoteza-do-potwierdzenia-w-wywiadach). Przebieg, arkusz i metryki są te same, bez SUS jako progu.

| Zadanie | Rola | Sytuacja | Kryterium sukcesu | Wymaganie |
| --- | --- | --- | --- | --- |
| Z6 | Zbierający | „Przy wejściu do A-1 jest za wysoki próg. Proszę zmierzyć miejsce i opisać barierę.” | zgłoszenie z pomiarem, typem i zdjęciem jest w „Moje zgłoszenia” | US6.1, US7.1 |
| Z7 | Zbierający | „Proszę zgłosić barierę bez internetu i sprawdzić, czy wysłała się po jego powrocie.” | status zgłoszenia zmienia się bez działania uczestnika | US9.2, M-6 |
| Z8 | Weryfikator | „Proszę sprawdzić najstarsze zgłoszenie i odrzucić je z powodem, jeśli to duplikat.” | decyzja z powodem jest zapisana | US10.1, US10.2 |
| Z9 | Koordynator | „Proszę sprawdzić, ile wejść A-1 sprawdzono na miejscu, i pobrać eksport.” | uczestnik podaje liczbę i ma plik eksportu | US11.4, US13.1 |

Test zgłoszenia głosem z osobami starszymi ma osobny scenariusz w #1545.

## Źródła

1. ISO 9241-11:2018 „Ergonomics of human-system interaction — Part 11: Usability: Definitions and concepts”.
2. J. Brooke, „SUS: a 'quick and dirty' usability scale”. W: P. W. Jordan i in. (red.), „Usability Evaluation in Industry”. Taylor & Francis, 1996, s. 189–194.
3. J. Sauro, „A Practical Guide to the System Usability Scale”. Measuring Usability LLC, 2011.
