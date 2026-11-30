# Makiety: weryfikacja i koordynacja

Strona pokazuje makiety ekranów Weryfikatora (R1, R2) i Koordynatora (K1, K2, K3). Elementy i stany pochodzą z [wymagań do ekranów](../wymagania-ekranow.md), a napisy ze [słownika użytkownika](../slownik-uzytkownika.md). Konwencje rysowania opisuje strona [Makiety](index.md).

Ekrany ról pracowniczych nie mają paska dolnego, bo wymagania wspólne przewidują go tylko na V1, V2, V5 i L2. Do R1 i K1–K3 prowadzą przyciski z L2 „Konto i praca” ([mapa nawigacji](../mapa-nawigacji.md)).

## Stany wspólne

Wszystkie pięć ekranów potrzebuje serwera, więc mają te same stany „brak sieci”, „błąd serwera” i „brak uprawnień”. Makieta pokazuje je raz, na R1.

![Makieta R1 w stanie brak sieci: nagłówek, wskaźnik Bez internetu i komunikat z przyciskiem Spróbuj ponownie](../../_generated/m-r1-kolejka-weryfikacji-brak-sieci.svg)

| Element | AC/BR/NFR |
| --- | --- |
| „Bez internetu” z ikoną pod nagłówkiem, bez dopisku o dacie, bo ekran nie pokazuje danych z telefonu | US9.1, NFR-10, NFR-21 |
| Komunikat „Ta czynność wymaga internetu…” i „Spróbuj ponownie” na pełną szerokość | NFR-50, PW-10; stan wspólny |
| Błąd serwera: ten sam układ, bez wskaźnika sieci, komunikat „Serwer chwilowo nie odpowiada…” i „Spróbuj ponownie” | NFR-50, PW-10 |
| Brak uprawnień: ten sam układ, komunikat „Nie masz już uprawnień do tej czynności…” i „Wróć do mapy”, który otwiera V1 | US14.1, NFR-33, PW-10 |

Przy otwarciu R1, R2 i K1 komunikat zastępuje treść ekranu. Po czynności na R2, K2 i K3 wpisane i wybrane wartości zostają, a komunikat stoi w miejscu czynności głównej (makieta [K3 błąd](#k3-eksport)).

## R1 Kolejka weryfikacji

Czynność główna: „Weź do sprawdzenia” przy wybranym zgłoszeniu. Przycisk powtarza się w każdej pozycji, więc nie jest pogrubiony: wyróżnia go położenie na dole ramki i pełna szerokość. Cztery pogrubione przyciski nie wskazywałyby jednej czynności, a pogrubiony zostaje typ bariery, po którym Weryfikator wybiera zgłoszenie.

![Makieta R1 w stanie zwykłym: sekcja Wzięte przeze mnie z jednym zgłoszeniem i przyciskiem Otwórz, nagłówek Do sprawdzenia, przełącznik Mapa i Lista z wybraną listą, cztery zgłoszenia różnych rodzajów z przyciskiem Weź do sprawdzenia](../../_generated/m-r1-kolejka-weryfikacji.svg)

| Element | AC/BR/NFR |
| --- | --- |
| „Wstecz” i nagłówek „Zgłoszenia do sprawdzenia”, równy napisowi przycisku w L2 | NFR-15, PW-14 |
| Sekcja „Wzięte przeze mnie” na górze; „Otwórz” ze strzałką otwiera R2 | BR-11, UC14 2b, NFR-21 |
| Nagłówek „Do sprawdzenia”: nazywa listę i mapę | US10.4 |
| „Pokaż mapę” w wierszu nagłówka „Do sprawdzenia”, ten sam przycisk tekstowy co „Pokaż listę” na V1; domyślnie lista | UC14, NFR-19, NFR-21 |
| Pozycja zgłoszenia „wysłane”: typ albo grupa barier, budynek, rodzaj, data wysłania; przy zmianie oznaczenia wejścia nazwa wejścia, bo zmiana nie ma typu | US10.4, BR-14, BR-24 |
| Grupa „Schody i windy” zamiast typu przy zgłoszeniu szybkim, bo typ ustala dopiero Weryfikator | BR-14, PW-7 |
| Rodzaj: „Zgłoszenie z pomiaru”, „Zgłoszenie szybkie”, „Bariery już nie ma”, „Zmiana oznaczenia wejścia” | US10.5, US17.2, BR-19, BR-24 |
| „Weź do sprawdzenia” przy każdym zgłoszeniu jako czynność karty szeroka jak napis | US10.4, BR-11, NFR-17, NFR-21 |
| Brak zgłoszeń samego Weryfikatora, także jego zmian „bariera usunięta” i oznaczenia wejścia; filtr robi serwer | US10.5, BR-4 |

![Makieta R1 w widoku mapy: mapa z punktami i podpisem OpenStreetMap, na mapie Powiększ, Pomniejsz, cztery strzałki w krzyżu i przycisk informacji przy podpisie oraz zgłoszenie wybranego punktu](../../_generated/m-r1-kolejka-weryfikacji-mapa.svg)

| Element | AC/BR/NFR |
| --- | --- |
| Mapa z punktami zgłoszeń, zastępnik | UC14 |
| „© OpenStreetMap contributors” na mapie, podkreślony jako odnośnik do strony praw autorskich | NFR-37 |
| „ⓘ” przy podpisie: legenda znaków zgłoszeń, źródła i pełna licencja jak na V1 | NFR-37, NFR-40, decyzja 93 |
| Na mapie „Powiększ”, „Pomniejsz” i strzałki przesuwania w krzyżu z nazwami dla TalkBack, jak na V1 | NFR-15 (WCAG 2.5.1, 2.5.7), PW-8, PW-11; wymagania wspólne |
| Pod mapą zgłoszenie z wybranego punktu, z tymi samymi danymi co na liście | NFR-19, US10.4 |

![Makieta R1 w stanie zgłoszenie zajęte: komunikat Ktoś inny wziął już to zgłoszenie, a lista nie ma już zgłoszenia próg z C-13](../../_generated/m-r1-kolejka-weryfikacji-zajete.svg)

| Element | AC/BR/NFR |
| --- | --- |
| Komunikat „Ktoś inny wziął już to zgłoszenie. Wybierz inne.” nad listą | UC14 2a, BR-11 |
| Zgłoszenia „próg” z C-13 już nie ma na liście | US10.4, BR-11 |

![Makieta R1 po decyzji na R2: komunikat Zgłoszenie przyjęte. nad listą, bez sekcji Wzięte przeze mnie](../../_generated/m-r1-kolejka-weryfikacji-po-decyzji.svg)

| Element | AC/BR/NFR |
| --- | --- |
| Komunikat „Zgłoszenie przyjęte.” albo „Zgłoszenie odrzucone.” nad listą, z fokusem | UC14, NFR-18 |
| Zgłoszenia, o którym zdecydowano, nie ma już we „Wziętych przeze mnie” | US10.7 |

![Makieta R1 w stanie pustym: nagłówek i komunikat Nie ma zgłoszeń do sprawdzenia. Zajrzyj tu później.](../../_generated/m-r1-kolejka-weryfikacji-pusty.svg)

| Element | AC/BR/NFR |
| --- | --- |
| Komunikat „Nie ma zgłoszeń do sprawdzenia. Zajrzyj tu później.” bez przycisku; przełącznik znika, bo nie ma czego pokazać | PW-10 |

| Stan bez osobnej makiety | Co widać |
| --- | --- |
| Ładowanie | napis „Wczytujemy zgłoszenia…” w miejscu listy (PW-9) |
| Pusty, ale ze wziętymi zgłoszeniami | sekcja „Wzięte przeze mnie”, a pod nią ten sam komunikat |

## R2 Sprawdzenie zgłoszenia

Czynność główna: „Przyjmij”. Odrzucenie wymaga powodu, więc stoi niżej i jest zwykłym przyciskiem.

Stan zwykły pokazuje scenariusz demo w A-1: podobne zgłoszenie „próg” 5 m dalej, na innym piętrze, to nie duplikat. Schody przy wejściu głównym A-1 zgadzają się z deklaracją dostępności [1].

![Makieta R2 w stanie zwykłym: schody przy wejściu z uciążliwością Blokada, budynek A-1, zdjęcie z przyciskiem Zasłoń twarz lub tablicę, autor Zbierający, Autor [nr], podobne zgłoszenie próg 5 m przyjęte, przyciski Przyjmij i Odrzuć z powodem](../../_generated/m-r2-sprawdzenie-zgloszenia.svg)

| Element | AC/BR/NFR |
| --- | --- |
| „Wstecz” i nagłówek „Sprawdzenie zgłoszenia”; „Wstecz” przed decyzją zostawia zgłoszenie we „Wziętych przeze mnie” | NFR-15, BR-11 |
| Rodzaj na górze, pogrubiony, jak przy pozostałych rodzajach; pod nim typ, uciążliwość tekstem i ikoną, budynek, piętro, miejsce; bez pól do edycji | BR-14, BR-15, PW-13, NFR-21 |
| Zdjęcie, zastępnik | US10 |
| „Zasłoń twarz lub tablicę” pod zdjęciem; zasłonięcie nie tworzy nowej wersji | BR-15, NFR-25 |
| „Autor: Zbierający, Autor [nr]”: rola i pseudonim, bez imienia i adresu e-mail | BR-5 |
| „Podobne zgłoszenia do 10 m”: typ, zdjęcie, odległość tekstem, piętro, status tekstem i ikoną; bez uciążliwości, bo wymagania jej nie wymieniają | US10.1, BR-13, NFR-19, NFR-21 |
| „Przyjmij”, pogrubiony, na pełną szerokość; po przyjęciu otwiera się R1, a R2 znika z historii „Wstecz” | US10, NFR-21; wymagania wspólne |
| „Powód odrzucenia”: gotowe „Duplikat” i „Nieaktualne” oraz „Inny powód” z polem „Opisz powód dla autora” | US10.2, BR-13, BR-16, BR-23, NFR-18 |
| „Odrzuć”; po odrzuceniu otwiera się R1, a R2 znika z historii „Wstecz” | US10.2, BR-16; wymagania wspólne |

![Makieta R2 przy odrzuceniu duplikatu: dwa podobne zgłoszenia, wybrany powód Duplikat i wskazane wcześniejsze zgłoszenie schody przy wejściu 2 m](../../_generated/m-r2-sprawdzenie-zgloszenia-duplikat.svg)

| Element | AC/BR/NFR |
| --- | --- |
| Przyjęte zgłoszenie tej samej bariery 2 m dalej na liście podobnych | US10.1, BR-13 |
| Po wyborze „Duplikat” lista „Wcześniejsze zgłoszenie:” z podobnymi zgłoszeniami; wybrane trafia do powodu odrzucenia | BR-13 |
| System niczego nie odrzuca ani nie łączy sam: wybór robi Weryfikator | BR-13 |

![Makieta R2 dla zgłoszenia szybkiego: grupa Schody i windy, budynek D-2 z piętrem, autor Odwiedzający, pola Typ bariery i Uciążliwość z trzema wartościami, brak podobnych zgłoszeń](../../_generated/m-r2-sprawdzenie-zgloszenia-szybkie.svg)

| Element | AC/BR/NFR |
| --- | --- |
| „Zgłoszenie szybkie”, „Czego dotyczy: Schody i windy” jako podpowiedź od autora | BR-14, PW-7 |
| Budynek D-2 przypisany przez system z konturu; piętro podane przez autora, bez edycji. Po „Nie wiem” albo bez pytania sam budynek | BR-14, US4.5 |
| „Autor: Odwiedzający, Autor [nr]” | BR-5 |
| „Typ bariery”: lista do wyboru, także z innej grupy niż podpowiedź | US10.3, BR-14 |
| „Uciążliwość”: „Utrudnienie”, „Tylko z pomocą”, „Blokada”, każda z ikoną w ramce na pełną szerokość, jak na C2 | US10.3, PW-13, NFR-17, NFR-21 |
| „W promieniu 10 m nie ma podobnych zgłoszeń.” zamiast listy | US10.1 |

![Makieta R2 dla zmiany bariera usunięta: niesprawna winda w D-2, poprzednie zgłoszenie Archiwalne, zdjęcie z poprzedniego zgłoszenia obok nowego, podobna zmiana przyjęta 0 m dalej, wybrany powód Nieaktualne](../../_generated/m-r2-sprawdzenie-zgloszenia-usunieta.svg)

| Element | AC/BR/NFR |
| --- | --- |
| „Bariery już nie ma” i typ z poprzedniego zgłoszenia; bez uciążliwości, bo nie jest wymagana | BR-19 |
| „Poprzednie zgłoszenie:” i jego status tekstem i ikoną; tu „Archiwalne”, bo przyjęto już równoległą zmianę | BR-19, BR-23, NFR-21 |
| Zdjęcie z poprzedniego zgłoszenia obok nowego zdjęcia miejsca; „Zasłoń twarz lub tablicę” dotyczy nowego zdjęcia, bo poprzednie przeszło już weryfikację | US10.6, BR-19, NFR-25 |
| Na liście podobnych równoległa zmiana tej samej windy, już przyjęta, 0 m, bo miejsce przechodzi z poprzedniego zgłoszenia | BR-19, BR-23 |
| Wybrany powód „Nieaktualne”: ta zmiana dotyczy zgłoszenia, które stało się archiwalne | BR-23 |
| Po przyjęciu „Przyjmij” winda znika z mapy i karty budynku | US10.6 |

![Makieta R2 dla zmiany oznaczenia wejścia: obecne oznaczenie Dostępne wejścia bramą od ul. Norwida z datą i źródłem, napis Bez zmian od wysłania, wybrane oznaczenie Dostępne, nowe zdjęcie wejścia, brak podobnych zgłoszeń, powody odrzucenia Nieaktualne i Inny powód bez Duplikat](../../_generated/m-r2-sprawdzenie-zgloszenia-wejscie.svg)

| Element | AC/BR/NFR |
| --- | --- |
| „Zmiana oznaczenia wejścia” i budynek A-1 | US17.2 |
| Obecne oznaczenie tekstem i ikoną, z datą i źródłem jak na V2 | US17.3, BR-24, PW-3 |
| „Wybrane oznaczenie: Dostępne”: Zbierający potwierdza obecne oznaczenie; wejście bramą od ul. Norwida jest dostępne według deklaracji [1] | US17.2, BR-24 |
| Nowe zdjęcie wejścia z „Zasłoń twarz lub tablicę” | BR-24, NFR-25 |
| „Bez zmian od wysłania” z ikoną pod obecnym oznaczeniem; gdy w tym czasie przyjęto inną zmianę tego wejścia: „Zmienione po wysłaniu”, a powód „Nieaktualne” | BR-23, BR-24, NFR-21 |
| Weryfikator nie zmienia wybranego oznaczenia: gdy zdjęcie mu przeczy, odrzuca z powodem | BR-24, BR-16 |
| „Podobne zgłoszenia do 10 m”, tu „W promieniu 10 m nie ma podobnych zgłoszeń.”; sekcja zostaje, bo kryterium i reguła nie wyłączają zmiany oznaczenia | US10.1, BR-13, UC14 krok 4 |
| „Powód odrzucenia”: „Nieaktualne” i „Inny powód” z polem „Opisz powód dla autora”, bez „Duplikat”, bo duplikat opisuje tę samą barierę | BR-24, BR-23, BR-16 |

![Makieta R2 w stanie nowa wersja: komunikat Autor zmienił zgłoszenie, linia Zmienione: uciążliwość nad danymi zgłoszenia próg z nową uciążliwością Tylko z pomocą](../../_generated/m-r2-sprawdzenie-zgloszenia-nowa-wersja.svg)

| Element | AC/BR/NFR |
| --- | --- |
| Komunikat „Autor zmienił zgłoszenie. Sprawdź nową wersję przed decyzją.” nad danymi | BR-3, UC14 5e, PW-10 |
| „Zmienione: uciążliwość” pod komunikatem: Weryfikator nie szuka różnicy sam | BR-3, BR-15 |
| Dane nowej wersji: uciążliwość „Tylko z pomocą” zamiast „Utrudnienie”, jak w scenariuszu `@BR-3` | BR-3 |

![Makieta zasłaniania zdjęcia z R2: napis Dotknij zdjęcia w miejscu twarzy albo tablicy, zdjęcie z dwiema zasłonami, druga zaznaczona, Zasłona 2 z 2: zaznaczona, strzałki przesuwania w krzyżu, przyciski Większy i Mniejszy obok siebie, Usuń zasłonę i Dodaj zasłonę, w przypiętym pasie na dole Zapisz zdjęcie](../../_generated/m-r2-zaslanianie-zdjecia.svg)

| Element | AC/BR/NFR |
| --- | --- |
| „Zasłoń twarz lub tablicę” z R2 otwiera zdjęcie na cały ekran; nagłówek z „Wstecz”, który wraca do R2 bez zmian | BR-15, NFR-15 |
| Napis „Dotknij zdjęcia w miejscu twarzy albo tablicy.”; dotknięcie stawia prostokąt zasłony stałej wielkości, bez przeciągania i szczypania | NFR-53, NFR-25 |
| Zaznaczona zasłona ma grubszą obwódkę i napis „Zaznaczona”; TalkBack czyta numer i położenie słowami | NFR-21, NFR-18 |
| Strzałki przesuwania w krzyżu, „Większy” i „Mniejszy” obok siebie oraz „Usuń zasłonę” dla zaznaczonej zasłony; cele co najmniej 48 × 48 dp | NFR-17, NFR-53 |
| „Dodaj zasłonę” stawia prostokąt na środku zdjęcia bez wskazania punktu, więc zasłonę stawia też klawiatura i przełącznik; krok strzałki to 5% zdjęcia | NFR-53, NFR-18 |
| „Zapisz zdjęcie”, pogrubiony, na pełną szerokość w przypiętym pasie na dole, jak „Zapisz” na C2: zasłony wypalone w pikselach, oryginał nie opuszcza telefonu | BR-15, NFR-25, NFR-52 |

| Stan bez osobnej makiety | Co widać |
| --- | --- |
| Ładowanie | tekst od razu, w ramkach zdjęć napis „Wczytujemy zdjęcie…” (PW-9) |
| Błąd walidacji przy przyjęciu | nad „Przyjmij” komunikat „Ustal typ bariery i uciążliwość, aby przyjąć zgłoszenie.” (US10.3) |
| Błąd walidacji przy odrzuceniu | nad „Odrzuć” komunikat „Podaj powód odrzucenia, aby autor wiedział, co poprawić.” (US10.2) |
| Brak sieci przy decyzji | wskaźnik „Bez internetu” i nad „Przyjmij” komunikat „Decyzja wymaga internetu, a zgłoszenie czeka w »Wziętych przeze mnie«…”; dane i wybory zostają (BR-11) |
| Błąd serwera, brak uprawnień | stany wspólne |

## K1 Postęp inwentaryzacji

Czynność główna: „Otwórz” przy budynku, które otwiera C5 „Obejrzane piętra”. Tam Koordynator cofa znacznik piętra (US11.3).

A-1 ma 4 z 5 pięter obejrzanych, jak w scenariuszu demo, w US11.2 i w przykładzie BR-21. Liczby zgłoszeń i wejść to zastępniki, bo scenariusze nie podają ich dla tego stanu. Sześć wejść A-1 ze scenariuszy `@US11.4` to dane testowe, a nie stan budynku.

![Makieta K1: przycisk Odśwież i godzina odczytu, budynek A-1 z postępem 4 z 5 pięter, 80%, liczbami zgłoszeń i wejściami sprawdzonymi na miejscu jako zastępniki, budynek B-4 Obejrzany i budynek Nieobejrzany, każdy z przyciskiem Otwórz](../../_generated/m-k1-postep-inwentaryzacji.svg)

| Element | AC/BR/NFR |
| --- | --- |
| „Wstecz” i nagłówek „Postęp inwentaryzacji” | NFR-15 |
| „Odśwież” i godzina odczytu „Stan z [godzina]” | US11.2 |
| Lista budynków z symbolem, bez sortowania i filtrów | US11.1, decyzja 16 |
| Budynek szczegółowy: „4 z 5 pięter, 80%” | US11.1, US11.2, BR-21 |
| Budynek podstawowy: „Obejrzany” tekstem i ikoną albo „Nieobejrzany” samym tekstem | US11.1, PW-11 |
| „Czeka na sprawdzenie: [liczba]” i „Przyjęte: [liczba]” przy każdym budynku | US11.1, BR-21 |
| Tylko budynek szczegółowy: „Wejścia sprawdzone na miejscu:” i liczby „[x] z [y]” w osobnym wierszu | US11.4, BR-24, PW-3 |
| „Otwórz” ze strzałką przy budynku otwiera C5; ramka budynku nie jest osobnym celem dotyku | US11.3, NFR-17, NFR-21 |

Wiersz o wejściach ma dwie linie, bo cały napis jest dłuższy niż 34 znaki. Brzmienie „Wejścia sprawdzone na miejscu” jest to samo w US11.4, w scenariuszach `@US11.4` i przy wejściu na karcie budynku (PW-3).

| Stan bez osobnej makiety | Co widać |
| --- | --- |
| Ładowanie | napis „Wczytujemy postęp…” w miejscu listy (PW-9) |
| Brak sieci, błąd serwera, brak uprawnień | stany wspólne; bez sieci postępu nie widać, bo liczy go serwer (UC15 1a) |

## K2 Zaproszenie

Czynność główna: „Wyślij zaproszenie”.

![Makieta K2: pole Adres e-mail, wybór Rola z trzema wartościami i przycisk Wyślij zaproszenie](../../_generated/m-k2-zaproszenie.svg)

| Element | AC/BR/NFR |
| --- | --- |
| „Wstecz” i nagłówek „Zaproś osobę”, równy napisowi przycisku w L2 | NFR-15, PW-14 |
| Pole „Adres e-mail”, puste | US12.1 |
| „Rola”: „Zbierający”, „Weryfikator”, „Koordynator”, bez wartości na start | US12.1, BR-2 |
| „Wyślij zaproszenie”, pogrubiony, na pełną szerokość | US12.1, NFR-21 |

![Makieta K2 w stanie sukces: komunikat Zaproszenie wysłane na podany adres nad pustym formularzem](../../_generated/m-k2-zaproszenie-sukces.svg)

| Element | AC/BR/NFR |
| --- | --- |
| Komunikat „Zaproszenie wysłane na podany adres.” nad formularzem | US12.1 |
| Pusty formularz, gotowy do kolejnego zaproszenia | US12.1 |

| Stan bez osobnej makiety | Co widać |
| --- | --- |
| Sukces, konto istnieje | ten sam układ, komunikat „To konto już istnieje. Dodaliśmy mu rolę Weryfikatora, dotychczasowe role zostają.” (US12.2, BR-1) |
| Sukces, rola już jest | ten sam układ, komunikat „Ta osoba ma już rolę Weryfikatora. Nic nie zmieniliśmy.” zamiast błędu serwera; serwer odpowiada 409 `rola-juz-nadana` (US12.2) |
| Błąd walidacji | pod polem „Adres e-mail jest niepełny, np. brakuje znaku @…” albo pod wyborem roli „Wybierz rolę.”; wpisany adres zostaje (PW-10) |
| Brak sieci, błąd serwera, brak uprawnień | stany wspólne; błąd serwera obejmuje Usługę logowania |

## K3 Eksport

Czynność główna: „Pobierz plik”.

![Makieta K3: wybór Format pliku z GeoJSON i CSV, napis o zawartości pliku i przycisk Pobierz plik](../../_generated/m-k3-eksport.svg)

| Element | AC/BR/NFR |
| --- | --- |
| „Wstecz” i nagłówek „Pobierz eksport”, równy napisowi przycisku w L2 | NFR-15, PW-14 |
| „Format pliku”: „GeoJSON (WGS84)” wybrany na start albo „CSV (PUWG 1992, EPSG:2180)” | US13.1, US13.2, NFR-43 |
| „Plik zawiera tylko obecne, sprawdzone bariery, bez danych autorów.” | US13.3, BR-22, BR-6 |
| „Pobierz plik”, pogrubiony, na pełną szerokość | US13, NFR-21 |

![Makieta K3 w stanie sukces: komunikat Plik zapisany w pobranych plikach nad formularzem](../../_generated/m-k3-eksport-sukces.svg)

| Element | AC/BR/NFR |
| --- | --- |
| Komunikat „Plik zapisany w pobranych plikach.” nad formularzem | US13 |
| Formularz zostaje, więc drugi format to jedno dotknięcie | US13.1, US13.2 |

![Makieta K3 w stanie błąd serwera: wybrany CSV, a w miejscu przycisku Pobierz plik komunikat Serwer chwilowo nie odpowiada z przyciskiem Spróbuj ponownie](../../_generated/m-k3-eksport-blad.svg)

| Element | AC/BR/NFR |
| --- | --- |
| Wybrany format zostaje | NFR-50 |
| Komunikat „Serwer chwilowo nie odpowiada…” i „Spróbuj ponownie” w miejscu „Pobierz plik”, więc na ekranie jest jedna czynność | NFR-50, PW-10, NFR-21 |

| Stan bez osobnej makiety | Co widać |
| --- | --- |
| Ładowanie | w miejscu „Pobierz plik” napis „Przygotowujemy plik…” (PW-9) |
| Pusty | nad „Pobierz plik” napis „Nie ma jeszcze przyjętych barier. Pobrany plik będzie pusty.”; pobranie działa (UC17 2a) |
| Brak sieci, brak uprawnień | stany wspólne (UC17 1a) |

## Źródła

1. Deklaracja dostępności budynku A-1 (wejście główne ze schodami, wejście dostępne z tyłu budynku, bramą od strony K.C. Norwida): <https://dostepnosc.pwr.edu.pl/dostepnosc-architektoniczna/deklaracje-dostepnosci-budynkow/budynki-a/a1>

Dostęp do źródeł: 28.10.2026.
