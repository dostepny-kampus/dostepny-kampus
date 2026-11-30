# Audyt dostępności aplikacji

Audyt sprawdza aplikację z gałęzi `sprint/5` z 29–30 listopada 2026 roku według [NFR-15](../../wymagania/niefunkcjonalne.md#nfr-15): WCAG 2.1 na poziomach A i AA [1] oraz kryteria 2.4.11 i 2.5.7 z WCAG 2.2 [2], doprecyzowane przez NFR-16…NFR-23, NFR-51…NFR-54 i NFR-56. Obejmuje wszystkie ekrany z [listy ekranów](../../ux/wymagania-ekranow.md#lista-ekranow) we wszystkich rolach: Gość, Odwiedzający, Zbierający, Weryfikator i Koordynator. Wynik to lista ustaleń pogrupowanych tak, by jedna grupa była jednym zadaniem w epiku #4251.

## Metoda

| Część | Jak | Co daje |
| --- | --- | --- |
| Przegląd kodu | Każdy ekran i komponent z `core:designsystem` i modułów funkcji: semantyka, nagłówki, regiony na żywo, cele dotyku, powtórzone implementacje. | miejsca w kodzie i kopie tego samego elementu |
| Kontrast tokenów | Skrypt `docs/scripts/kontrast.py` liczy 80 par barw z [tokenów](../../ux/tokeny.md) w motywie jasnym i ciemnym. | 0 par poniżej progu; luki mogą być tylko w barwach spoza tokenów |
| Skaner na zrzutach | Accessibility Test Framework na testach zrzutów Roborazzi (jasny, ciemny, czcionka 200%). | powtórzone nazwy, kontrast par z kodu, małe cele |
| Emulator | Telefon 1080 × 2400, 420 dpi, Android 17. Każdy ekran w pionie i poziomie przy 100% i 200%, w ciemnym motywie, z zrzutem drzewa dostępności. TalkBack włączony przed otwarciem ekranu albo czynnością, mowa z dziennika TalkBack. Zrzut drzewa dostępności uruchamia TalkBack od nowa i przenosi fokus na pierwszy element, więc fokus po otwarciu sprawdzamy bez zrzutu, przy włączonym TalkBack. | zachowanie przy dużej czcionce, w poziomie i z czytnikiem |
| Przegląd niezależny | Druga osoba sprawdziła każde ustalenie wobec dowodów, kodu i wymagań ekranów; ustalenia sprzeczne z wymaganiami usunęliśmy, kryteria i wagi poprawiliśmy. | mniej fałszywych ustaleń |

Kontrast mierzymy tylko tam, gdzie standard go wymaga: tekst według kryterium 1.4.3, a według 1.4.11 elementy potrzebne do rozpoznania kontrolki i jej stanu. Kontrast nie dotyczy kontrolek nieaktywnych, dekoracji i logo [1].

### Ograniczenia

- Przesuwania palcem między elementami w TalkBack nie da się sterować z poziomu adb. Kolejność czytania pochodzi z drzewa dostępności.
- Dane testowe nie mają wejść z oznaczeniem innym niż „Brak danych”, więc tras do sali i trybu „po kolei” nie dało się zobaczyć. Konflikt wersji C4 wymaga dwóch telefonów i nie był sprawdzany.
- Czy TalkBack daje fokus odnośnikowi na L2 i pokazuje go w menu odnośników, wymaga przesuwania palcem; sprawdziliśmy tylko, że dotknięcie go otwiera.
- Strona logowania i rejestracji (NFR-15, kryterium 3.3.8 z WCAG 2.2) nie była częścią przejścia: wersja debug loguje przez przełącznik ról. Sprawdzimy ją osobno (#4408).

## Ustalenia

Waga: **wysoka**, gdy osoba z czytnikiem ekranu, przy dużej czcionce, z klawiaturą albo przełącznikiem nie wykona zadania z historyjki; **średnia**, gdy wykona je z trudem albo nie dostanie informacji o wyniku; **niska**, gdy chodzi o spójność albo wygodę.

### A1. Pola tekstowe bez nazwy (#4392)

| Ustalenie | Ekrany | Kryterium | Waga |
| --- | --- | --- | --- |
| Pole „Opis” nie ma nazwy dostępności; tytuł „Opis” to osobny tekst nad polem. | C2 | 1.3.1, 4.1.2 | średnia |
| Pole adresu e-mail nie ma nazwy; „Adres e-mail” to osobny tekst. | K2 | 1.3.1, 4.1.2 | średnia |
| Pole wyszukiwania traci nazwę, gdy ma wpisany tekst. | V1 | 4.1.2 | średnia |

### A2. Tytuły bez semantyki nagłówka (#4393)

„Mapa nieba” (C1), pytania kroków 2 i 3 (V4), „Czeka na wysłanie” (C4), nazwa budynku i piętra (K1, C5) oraz tytuł karty budynku V2, na którym według wymagań V2 staje fokus TalkBack. Kryterium: 1.3.1. Waga: niska.

### A3. Fokus po otwarciu arkuszy nad mapą (#4416)

Wymagania V1 każą, by po otwarciu fokus TalkBack stał na nagłówku arkusza. Panel terenu, arkusz wejścia i arkusz windy tak robią. Po otwarciu legendy „ⓘ” fokus skacze na podpis „© OpenStreetMap” pod panelem, a tytuł legendy nie jest czytany. Po otwarciu arkusza bariery TalkBack nic nie mówi, a fokus zostaje na mapie. Oba arkusze mają własną kopię nagłówka bez fokusu początkowego; wspólny nagłówek arkusza je naprawia. Kryterium: 2.4.3. Waga: średnia.

### A4. Ogłaszanie wyniku czynności (#4394)

| Ustalenie | Ekrany | Kryterium | Waga |
| --- | --- | --- | --- |
| Ekran wysłanego zgłoszenia „Dziękujemy…” nie jest ogłaszany; TalkBack czyta tylko „Wstecz”. | V4 | 4.1.3 | średnia |
| Po „Oznacz jako obejrzane” przycisk znika razem z fokusem, a nowy stan piętra nie jest ogłaszany. | C5 | 2.4.3, 4.1.3 | średnia |
| Po „Przyjmij” aplikacja wraca do kolejki bez potwierdzenia. | R2 | 4.1.3 | średnia |
| Z kilku błędów walidacji ogłaszany jest tylko pierwszy („Wybierz rolę.”); błąd adresu e-mail nie, a fokus zostaje na „Wstecz”. Na C2 działa przeniesienie fokusu na pierwszy błąd. | K2 | 3.3.1, 4.1.3 | średnia |

### A5. Ekrany z nagłówkiem stale przypiętym (#4395)

L2, C3, C5 i K1 mają własną ramkę zamiast wspólnej ramki z budżetem 25% (reguła 10). W poziomie przy 200% przypięty nagłówek z tytułem zajmuje większość wysokości i widać około jednego wiersza listy. Kryterium: NFR-52, reguła 10, 1.4.4. Waga: średnia.

### A6. Panel terenu i kolumna pięter przy dużej czcionce (#4396)

W poziomie przy 200% panel terenu zwęża się do paska: lista terenów jest niewidoczna, a „Zamknij” nie ma nazwy. Kolumna pięter zwija się do pustej pigułki, więc piętra nie da się wybrać. Przy 200% w pionie przycisk terenu zachodzi na przyciski mapy. Kryterium: 1.4.4, 4.1.2, NFR-20, NFR-22. Waga: wysoka.

### A7. Okno „Wyjść bez zapisu?” i pasek stanu przy 200% (#4397)

W poziomie przy 200% tekst okna jest ucięty i się nie przewija (1.4.4, średnia). Na C1 i C2 przewinięta treść przechodzi pod pasek stanu bez tła (niska).

### A8. Mapa dla czytnika ekranu

| Ustalenie | Kryterium | Waga |
| --- | --- | --- |
| Opisy barier dla TalkBack są w kodzie, ale w drzewie dostępności ich nie ma, a nawet gdy są, nie mają czynności otwarcia arkusza. Bariera poza budynkiem nie ma innej drogi niż mapa (#4398). | 2.1.1, 4.1.2, NFR-19 | wysoka |
| Węzeł mapy ma opis po angielsku z biblioteki MapLibre i obejmuje cały ekran (#4399). | 3.1.2, NFR-18 | średnia |
| Pod arkuszem podpis OpenStreetMap i „ⓘ” zostają węzłami bez nazwy; zasłonięcie dopuszcza reguła 3 (#4399). | 4.1.2, NFR-18 | niska |
| Panel „brak wyniku” znika po obrocie, zmianie motywu albo czcionki (#4400). | NFR-22 | średnia |

### A9. Klawiatura

| Ustalenie | Ekrany | Kryterium | Waga |
| --- | --- | --- | --- |
| Element z fokusem klawiatury nie ma ramki `primary` 3 dp z tokenów; karta uciążliwości dostaje tylko słabe szare tło, przyciski nic (#4425). | wszystkie | 2.4.7 | wysoka |
| Na liście budynków Tab i strzałki nie dają fokusu żadnemu elementowi (#4426). | V1 | 2.1.1, NFR-19 | wysoka |

### A10. Zmiany najpierw w wymaganiach

Te ustalenia wymagają decyzji w wymaganiach ekranów, zanim zmieni się kod.

| Ustalenie | Ekrany | Kryterium | Waga |
| --- | --- | --- | --- |
| Ta sama nazwa czynności w każdej karcie bez nazwy pozycji: „Otwórz”, „Weź do sprawdzenia”, „Oznacz jako obejrzane”, „Zmień oznaczenie”, „Popraw zgłoszenie”, „Zgłoś, że bariery nie ma”. Tekst karty jest czytany tuż przed przyciskiem, ale lista przycisków czytnika pokazuje jednakowe nazwy (#4401). | C3, K1, R1, C5, V2 | NFR-18 | niska |
| Zasłonę na zdjęciu stawia się tylko dotknięciem punktu na zdjęciu; bez wskaźnika (klawiatura, przełącznik) nie da się jej postawić. Wymagania R2 opisują tylko dotknięcie (#4402). | R2 | 2.1.1, NFR-53 | średnia |
| Pasek „Logowanie wygasło” nie ma czynności, a C4 powtarza to samo zdanie z przyciskiem „Zaloguj się”. W poziomie przy 200% pasek z nagłówkiem zajmują większość wysokości. Pasek nie występuje w wymaganiach (#4403). | C3, C4, C6, V4 | NFR-52 | średnia |
| Bez mapy nie ma znaków schodów, ścieżek dostosowanych, miejsca windy na piętrze i listy sal piętra. NFR-19 wymaga tylko budynków i barier (#4404). | V1, V2 | — | średnia |

### A11. Spójność elementów

| Ustalenie | Ekrany |
| --- | --- |
| Pole tekstowe K2 ma inny wygląd niż pola C2 (#4407). | K2, C2 |
| Jedna decyzja ma trzy style przycisków: wypełniony, obrysowany, tekstowy (#4407). | C1 |
| Chipy wyboru piętra w budynku z planem mają kwadratowe rogi (#4407). | C2 |
| Wybrana grupa V4 ma „✓” w tekście i stan zaznaczenia, więc TalkBack mówi o wyborze dwa razy (#4406). | V4 |
| Karta budynku na liście pokazuje „Budynek A-2”, a TalkBack czyta „A-2”; kryterium 2.5.3 (#4405). | V1 |
| L1 otwarte z „Konto” mówi o zgłaszaniu bariery (#4407). | L1 |
| Tytuł opcji w kartach wyboru ma dwa style (#4375). | K2, K3, C2, R2 |

Wszystkie mają wagę niską.

## Ponowne sprawdzenie

Pierwsze przejście sprawdzało fokus po otwarciu ze zrzutem drzewa, który uruchamia TalkBack od nowa, a część ogłoszeń z TalkBack włączonym tuż przed czynnością. Przegląd niezależny uznał te wyniki za niepewne, więc dziesięć punktów sprawdziliśmy ponownie: TalkBack włączony kilka sekund wcześniej, bez zrzutu drzewa, jedna czynność i mowa z dziennika.

| Punkt | Wynik | Gdzie w raporcie |
| --- | --- | --- |
| Fokus po otwarciu panelu terenu, arkusza wejścia, arkusza windy, panelu typu C2, okna „Wyjść bez zapisu?” | na tytule | bez uwag |
| Fokus po otwarciu legendy i arkusza bariery | poza arkuszem | A3 |
| Ogłoszenie końca pomiaru C1 i błędu C7 | ogłaszane | bez uwag; ustalenie C1 z pierwszego przejścia było fałszywe |
| Ogłoszenie błędów K2 i wysłania V4 | nieogłaszane | A4 |
| „Oznacz jako obejrzane” C5 | dotknięcie bez skutku, także bez TalkBack | błędy poza dostępnością |
| Fokus klawiatury C2 i listy V1 | brak ramki, lista bez fokusu | A9 |
| Odnośnik L2 | dotknięcie otwiera stronę | ograniczenia |
| Ostatni przycisk C5 i R2 po przewinięciu do końca | cały nad paskiem gestów | bez uwag |

## Sprawdzone bez uwag

- Kontrast wszystkich par z tokenów w obu motywach. Ciemny motyw: przyciski i karty obrysowane pozostają widoczne.
- Cele dotyku wszystkich kontrolek mają co najmniej 48 dp. Mniejsze są tylko kontrolki przycięte przez arkusz albo nagłówek.
- Ogłaszane poprawnie: podsumowanie błędów C2 z przeniesieniem fokusu, postęp i wynik synchronizacji C4, błąd „poza terenem” V4, koniec pomiaru i pytanie o budynek C1, brak zdjęcia C7.
- Fokus po otwarciu na tytule: panel terenu, arkusz wejścia i windy V1, panel typu C2, okno „Wyjść bez zapisu?”.
- Ostatni przycisk C5 i R2 po przewinięciu do końca stoi cały nad paskiem gestów.
- Ścieżka US1 bez mapy: wyszukiwanie albo lista → karta budynku → wiersze „Wejścia” → arkusz wejścia z barierami.
- Podsumowanie błędów C2 wymienia pierwsze brakujące pole, a każde pole ma swój tekst, jak w wymaganiach C2.
- Niska karta V2 pokazuje początek grupy „Wejścia” uciętej krawędzią, jak w wymaganiach V2.

## Błędy poza dostępnością

- „Popraw zgłoszenie” z karty pokazuje dokładność 0,0 m zamiast zapisanej (#4409).
- Bariera z 2 piętra widoczna przy planie piętra 0 (#4410).
- „Oznacz jako obejrzane” na C5 nie zmienia stanu i nie pokazuje błędu; w tym czasie logowanie Zbierającego wygasło, przyczyna niepotwierdzona (#4427).

## Fałszywe alarmy

- Pierwsze przejście uznało, że koniec pomiaru C1 nie jest ogłaszany. Ponowne sprawdzenie z TalkBack włączonym wcześniej pokazało, że jest.
- Skaner zgłosił kontrast 4,04:1 przy polu „Numer piętra” (C2, 200%). To obrys pola (#6A7579 na #E8EEF0), dla którego kryterium 1.4.11 wymaga 3:1. Cyfra w polu ma 14,7:1.

## Już poprawione albo w toku

| Ustalenie | Zmiana |
| --- | --- |
| Komunikaty błędu bez znaku „!” i bez ogłoszenia (C1, C2, C6, C7, V4) | #4366 |
| Wskaźnik kroków V5 bez postępu dla TalkBack | #4378 |
| Wspólne stany pracy (brak sieci, błąd serwera, brak uprawnień) bez nagłówka i ogłoszenia | #4364 |

## Źródła

1. WCAG 2.1 (W3C): <https://www.w3.org/TR/WCAG21/>
2. WCAG 2.2 (W3C), m.in. 2.4.11 „Focus Not Obscured (Minimum)”, 2.5.7 „Dragging Movements”, 3.3.8 „Accessible Authentication (Minimum)”: <https://www.w3.org/TR/WCAG22/>
