# Potrzeby i historyjki

Strona prowadzi od potrzeby użytkownika do sprawdzalnego kryterium: potrzeba N → ekran → historyjka US → kryterium akceptacji USx.y → scenariusz. Role opisuje strona [Role i uprawnienia](../biznes/role.md), kroki T1…T29 — [Proces TO-BE](../biznes/procesy/to-be.md). Progi liczbowe są w [wymaganiach niefunkcjonalnych](niefunkcjonalne.md), tu tylko się do nich odwołujemy.

## Potrzeby

| N | Rola (RO-*) | Potrzeba | Status |
| --- | --- | --- | --- |
| N1 | RO-GOS, RO-ODW | Przed wyjściem z domu wiedzieć, czy wejdę do budynku bez barier i którym wejściem. | zmieniona po wywiadach: 2 z 6 osób starszych planuje wizytę z rodziną. Tylko 1 z 6 sama sprawdziła coś w telefonie. U osób na wózku potwierdzona analizą źródeł |
| N2 | RO-GOS, RO-ODW | Ufać informacji: widzieć datę sprawdzenia i zdjęcie bariery. | potwierdzona częściowo: 3 z 6 osób trafiło na informację niezgodną z rzeczywistością, ale o dacie sprawdzenia i zdjęciu nikt nie mówił |
| N3 | RO-ODW | Zgłosić nową barierę bez trudnego formularza. | zmieniona po wywiadach: nikt z 6 rozmówców nie zgłaszał barier, w kłopocie pytają ludzi; zgłaszać będą głównie studenci, pracownicy i osoby na wózku |
| N4 | RO-GOS, RO-ODW | Korzystać z aplikacji przy słabym wzroku i niepewnych dłoniach. | potwierdzona: 3 z 6 osób ma powiększone litery albo uproszczony ekran, zdarzają się przypadkowe dotknięcia |
| N5 | RO-ZBI | Szybko i dokładnie, poniżej 1 m, zapisać miejsce bariery. | hipoteza; wywiad opcjonalny, pytanie 10.2 |
| N6 | RO-ZBI | Pracować tam, gdzie nie ma sieci, i nie tracić danych. | hipoteza; wywiad opcjonalny, pytanie 10.3 |
| N7 | RO-ZBI, RO-WER | Przy równoczesnej edycji nie nadpisać wcześniejszej zmiany zapisanej na serwerze. | hipoteza; wywiad opcjonalny, pytanie 10.4 |
| N8 | RO-WER | Odsiać błędy i duplikaty przed publikacją. | hipoteza; wywiad opcjonalny, pytania 10.4–10.5 |
| N9 | RO-KOO | Widzieć postęp inwentaryzacji i przekazywać dane do QGIS. | hipoteza; wywiad opcjonalny, pytania 10.1, 10.6–10.7 |
| N10 | RO-GOS, RO-ODW | W budynku wiedzieć, na którym piętrze jest sala i toaleta i jak do nich dojść. | nowa po wywiadach: 3 z 6 osób miało kłopot z trafieniem w środku budynku |
| N11 | RO-ODW | Zgłosić barierę głosem, gdy pisanie i patrzenie na ekran sprawia kłopot. | hipoteza: pisanie w telefonie jest dla rozmówców niewygodne, a 3 z 6 osób ma powiększone litery; sprawdzi ją test z osobami starszymi |

Wywiady z 6 osobami w wieku 61–75 lat sprawdziły N1–N4 i dały nową potrzebę N10. Wyniki opisuje sekcja „Co sprawdziły wywiady” na stronie [Persony](../ux/persony.md). Numery pytań przy N5–N9 pochodzą ze [scenariusza wywiadu](../ux/scenariusz-wywiadu.md), a wywiad ze Zbierającym jest opcjonalny. Potrzeba niepotwierdzona w wywiadach kieruje swoje historyjki do przeglądu (R-7).

Wywiady wskazały jeszcze jedną potrzebę: pomoc człowieka na miejscu, bo w kłopocie wszyscy rozmówcy pytają ludzi. Nie ma ona jeszcze numeru ani historyjki. Pierwsza propozycja „Może być” to miejsce portierni na karcie budynku.

## Historyjki

| US | Ekran | N | Priorytet | Historyjka |
| --- | --- | --- | --- | --- |
| US1 | V1 | N1 | Musi być | Jako Gość niezalogowany lub Odwiedzający, chcę znaleźć budynek na mapie po symbolu budynku, aby wiedzieć, gdzie jest. |
| US2 | V2 | N1, N2 | Musi być | Jako Gość niezalogowany lub Odwiedzający, chcę otworzyć kartę budynku, aby zobaczyć wejścia dostępne i bariery. |
| US3 | V2, V1 | N1 | Musi być | Jako Gość niezalogowany lub Odwiedzający, chcę wybrać budynek i dostać pasujące wejście, aby zaplanować wizytę. |
| US4 | V4 | N3, N4 | Musi być | Jako Odwiedzający, chcę zgłosić barierę zdjęciem i bieżącą pozycją, aby po weryfikacji inni o niej wiedzieli. |
| US5 | V5 | N4 | Powinno być | Jako Gość niezalogowany, który pierwszy raz otwiera aplikację, chcę krótką instrukcję, aby się nie zgubić. |
| US6 | C1 | N5 | Musi być | Jako Zbierający, chcę uśrednić pozycję i wskazać budynek, aby miejsce bariery było dokładne. |
| US7 | C2 | N5 | Musi być | Jako Zbierający, chcę wypełnić formularz zgłoszenia, aby opisać barierę. |
| US8 | C3; zmiana zgłoszenia przyjętego z karty budynku V2: C2, C7 | N6 | Musi być | Jako Zbierający, chcę widzieć status każdego mojego zgłoszenia, aby wiedzieć, co dotarło, a co trzeba poprawić. |
| US9 | C4 | N6, N7 | Musi być | Jako Zbierający, chcę synchronizacji po pracy w trybie offline, aby nie stracić zgłoszeń i nie nadpisać wcześniejszej zmiany zapisanej na serwerze. |
| US10 | R1, R2 | N2, N7, N8 | Musi być | Jako Weryfikator, chcę sprawdzić zgłoszenie i zobaczyć podobne zgłoszenia, aby nie przepuścić błędu ani duplikatu. |
| US11 | K1 | N9 | Musi być | Jako Koordynator, chcę widzieć postęp inwentaryzacji według budynków, aby wiedzieć, gdzie trzeba jeszcze pójść. |
| US12 | K2 | N9 | Może być | Jako Koordynator, chcę zaprosić osobę z wybraną rolą, aby dołączyła do inwentaryzacji bez pomocy administratora. |
| US13 | K3 | N9 | Musi być | Jako Koordynator, chcę pobrać eksport, aby otworzyć zgłoszenia przyjęte w QGIS. |
| US14 | L1, L2 | N2, N8 | Musi być | Jako Odwiedzający lub osoba z rolą pracowniczą, chcę się zalogować, aby korzystać z czynności mojej roli. |
| US15 | C5 (z V2 i K1) | N6, N9 | Musi być | Jako Zbierający, chcę oznaczyć piętro obejrzane, aby postęp inwentaryzacji odpowiadał stanowi obchodu. |
| US16 | V1, V2 | N1, N10 | Powinno być | Jako Gość niezalogowany lub Odwiedzający, chcę wybrać piętro budynku szczegółowego, aby zobaczyć na planie piętra windy, toalety i bariery. |
| US17 | V2, V1; zmiana: C6 | N1, N2 | Musi być | Jako Gość niezalogowany lub Odwiedzający, chcę widzieć przy każdym wejściu aktualne oznaczenie z datą i źródłem, aby wiedzieć, czy mogę mu ufać. |
| US18 | V1 | N1, N10 | Powinno być | Jako Gość niezalogowany lub Odwiedzający, chcę znaleźć salę po numerze, aby wiedzieć, na którym jest piętrze i jak dojdę do niej bez schodów. |
| US19 | V4 | N3, N4, N11 | Powinno być | Jako Odwiedzający, chcę zgłosić barierę głosem, aby nie pisać i nie szukać przycisków na ekranie. |

Priorytet to metoda MoSCoW: Musi być, Powinno być, Może być, Nie tym razem. Historyjki „Musi być” tworzą MVP. Priorytet wynika z ważności historyjki według reguły na stronie [QFD](../ux/qfd.md).

- **US14 jest historyjką umożliwiającą US4 i US6–US13.** Logowanie nie ma własnej potrzeby, a dla N3 jest dodatkowym krokiem. Konto służy N2 i N8: chroni dane przed spamem, a o publikacji decyduje tylko osoba z rolą nadaną przez Koordynatora (BR-2).
- **US15 i US16 to nowe historyjki.** US15 daje podstawę postępu z US11, US16 opisuje plan piętra w budynkach szczegółowych.
- **US17 to nowa historyjka (decyzja 36).** Oznaczenie wejścia ma trzy wartości, a Zbierający zmienia je na obchodzie (US17.2). Dlatego US2.1 dopuszcza „brak danych”.
- **US18 to nowa historyjka.** Służy N1, bo dojście do sali bez schodów to dalsza część pytania, czy wejdę do budynku i którym wejściem. Wyszukanie korzysta z numerów, funkcji i pięter pomieszczeń z danych PWr, a drogę aplikacja podaje tekstem.
- **US19 to nowa historyjka (decyzja z 01.12.2026).** Służy osobie starszej i osobie słabo widzącej (PE-1). Głos składa to samo zgłoszenie szybkie co ekran V4, ze zdjęciem i pozycją z V4.

## Kryteria: Gość niezalogowany i Odwiedzający

| AC | Kryterium | Odwołania |
| --- | --- | --- |
| US1.1 | Wyszukanie „C13”, „c-13” i „C-13” znajduje budynek C-13. Już od pierwszego znaku aplikacja podpowiada budynki, których symbol zaczyna się od wpisanego tekstu: „A” podpowiada A-1, A-2 i dalsze. | — |
| US1.2 | Mapa kampusu i wyszukiwanie działają bez logowania. | RO-GOS |
| US1.3 | Na mapie są tylko zgłoszenia przyjęte. | BR-6 |
| US1.4 | Na mapie widać wejścia budynków ze znakiem oznaczenia oraz ścieżki dostosowane i pochylnie z danych PWr albo OpenStreetMap. Legenda objaśnia słowem każdy znak mapy i planu, także „brak danych”. | NFR-21, US2.1 |
| US1.5 | Dotknięcie znaku bariery na mapie pokazuje jej typ, uciążliwość, miejsce, zdjęcie i datę weryfikacji oraz przejście do karty budynku. | US2.2, BR-17 |
| US1.6 | Mapa pokazuje jeden teren PWr naraz: „Kampus główny”, „Wittigowo”, „Bartoszowice”, „Długa” albo „T-9 Atol”. Przy pierwszym otwarciu jest to „Kampus główny”. Nazwę wybranego terenu widać na mapie przez cały czas. | BR-G5 |
| US1.7 | Osoba zmienia teren z listy terenów pod przyciskiem terenu. Lista podaje przy każdym terenie nazwę, liczbę budynków i odległość od wybranego terenu. Cały widok mapy zostaje w prostokącie wokół wybranego terenu, a przy najmniejszym powiększeniu widać cały teren. Mapa nie rysuje granicy terenu. Przy brzegu mapy TalkBack mówi, jak zmienić teren. | BR-G5, NFR-39, NFR-53 |
| US1.8 | Wybór budynku z innego terenu w wynikach wyszukiwania albo na liście budynków sam zmienia teren, a aplikacja mówi o tym napisem. Lista budynków jest podzielona nagłówkami terenów. Zmieniony teren zostaje po zamknięciu karty budynku i po „Wstecz”; teren zmienia dalej tylko osoba. | US1.1, BR-G5, NFR-19 |
| US2.1 | Każde wejście ma jedno z trzech oznaczeń: „dostępne”, „niedostępne” albo „brak danych”, tekstem i ikoną, nie tylko kolorem. | NFR-21, US17.1 |
| US2.2 | Każde zgłoszenie przyjęte na karcie budynku ma zdjęcie i datę weryfikacji. | BR-6 |
| US2.3 | Karta budynku zaczyna się od skrótu faktów z danych: wejście dostępne, winda, toaleta dostosowana. Wejścia i bariery w budynku osoba widzi bez przewijania przez opisy pięter. Faktu bez potwierdzenia w danych skrót nie pokazuje. | US2.1, US2.2 |
| US2.4 | Gdy budynek nie ma zgłoszeń przyjętych, karta mówi zdaniem, że nikt jeszcze nie zgłosił tu sprawdzonej bariery, i nie sugeruje, że barier nie ma. | BR-6 |
| US2.5 | Każda bariera na karcie budynku, na liście budynków i w opisie bariery na mapie podaje miejsce: wejście albo piętro, jeśli zgłoszenie je ma. | BR-14 |
| US2.6 | W budynku z danymi PWr karta podaje liczbę wyjść ewakuacyjnych, a na żądanie pokazuje ich listę. | decyzja 44 |
| US2.7 | Gdy telefon nie ma jeszcze danych o barierach budynku, karta i lista budynków nic o barierach nie mówią, także nie „Brak zgłoszonych barier”. | US2.4, NFR-10 |
| US2.8 | Dotknięcie budynku na mapie otwiera nad mapą niską kartę z nazwą budynku. Karta mówi słowami, czy budynek ma wejście dostępne, nie ma go albo brak o tym danych. Gdy wejście dostępne jest, karta podaje zdaniem wejście zalecane i jednym dotknięciem pokazuje je na mapie. Z karty jednym dotknięciem osoba podnosi ją do pełnego opisu budynku albo zamyka kartę. | US2.1, US3.1, US3.2, NFR-53 |
| US2.9 | Opis budynku otwarty od razu na całym ekranie bez mapy ma przejście do mapy z zaznaczonym budynkiem, także gdy osoba przyszła z listy budynków. | NFR-19, NFR-20 |
| US3.1 | Gdy budynek nie ma wejścia dostępnego, ekran mówi to wprost zdaniem, a nie samym brakiem wyniku. | — |
| US3.2 | Od mapy z widocznym budynkiem albo od wyniku wyszukiwania do wskazania wejścia dostępnego są najwyżej 3 dotknięcia. | M-4 |
| US3.3 | Przy wejściu zalecanym aplikacja podaje dojście do drzwi, szerokość drzwi i najbliższą windę z przybliżoną odległością od wejścia, z danych PWr. Każde wejście dostępne można pokazać na mapie. | BR-25, decyzja 44 |
| US4.1 | Zgłoszenie szybkie to najwyżej 3 kroki: zdjęcie, grupa barier, wysłanie. Bieżąca pozycja dołącza się sama. | NFR-27 |
| US4.2 | Bez sieci zgłoszenie zapisuje się w telefonie i wysyła się samo po powrocie sieci. | NFR-5, NFR-6 |
| US4.3 | Odwiedzający wybiera jedną z 6 grup barier dużymi przyciskami. Aplikacja nie pyta o typ bariery ani uciążliwość. | NFR-17, US10.3 |
| US4.4 | Odwiedzający po wysłaniu widzi potwierdzenie, że zgłoszenie trafi do weryfikacji. Dalszego statusu zgłoszenia aplikacja mu nie pokazuje. | decyzja 32 |
| US4.5 | Gdy pozycja leży w konturze budynku, a wybrana grupa barier wymaga piętra (każda poza „inne”), aplikacja w kroku 2 pyta o piętro dużymi przyciskami. Przyciski to etykiety pięter z danych PWr albo numery w budynku podstawowym i zawsze „Nie wiem”, które zostawia piętro puste. | BR-14, NFR-17, decyzja 43 |
| US4.6 | Zgłoszenie zaczęte w arkuszu wejścia pokazuje w kroku 1 nazwę tego wejścia. Miejscem zgłoszenia jest punkt wejścia, a budynek i piętro pochodzą od wejścia. Aplikacja nie pobiera bieżącej pozycji, nie prosi o zgodę na lokalizację i nie pyta o piętro. Zdjęcie i grupa barier są obowiązkowe. | BR-8, BR-14 |
| US4.7 | Po wysłaniu „Wstecz” z potwierdzenia wraca do ekranu, z którego zaczęto zgłoszenie. Kroków zgłoszenia nie da się otworzyć ponownie ani wysłać zdjęcia drugi raz. | NFR-8 |
| US4.8 | Powrót między krokami nie usuwa zdjęcia ani wybranej grupy. Zdjęcie znika tylko wtedy, gdy Odwiedzający potwierdzi rezygnację. | NFR-23 |
| US4.9 | Zgłoszenie można złożyć tylko na terenie PWr. Gdy bieżąca pozycja leży poza granicami wszystkich terenów PWr, aplikacja mówi „Jesteś poza terenem PWr” i nie wysyła zgłoszenia. Zdjęcie i grupa zostają do ponownej próby. Zgłoszenie przy wybranym obiekcie nie ma tego komunikatu, bo jego miejscem jest punkt obiektu. Serwer odrzuca zgłoszenie z miejscem poza terenem. | BR-G5, BR-8, NFR-23 |
| US5.1 | Instrukcja pojawia się przy pierwszym uruchomieniu. Można ją pominąć i otworzyć ponownie z pomocy. | — |
| US16.1 | W budynku szczegółowym przełącznik pięter pokazuje etykiety pięter z danych PWr. Wybrane piętro pokazuje plan z windami, schodami, toaletami, wejściami i zgłoszeniami przyjętymi. | NFR-40 |
| US16.2 | W budynku podstawowym przełącznika pięter nie ma, a w miejscu planu widać napis „Nie mamy planu pięter tego budynku.” | BR-G1, NFR-48 |
| US16.3 | W budynku szczegółowym karta budynku podaje tekstem, na których piętrach są winda i toaleta dostosowana. Dla każdego piętra osoba może przeczytać opis z funkcji pomieszczeń i przejść do planu tego piętra. | NFR-19, NFR-40, decyzja 44 |
| US18.1 | Wyszukanie „A-1 329”, „a1 329”, „329 A-1”, „sala 329 A-1” i „A-1/329” znajduje salę 329 w budynku A-1. Po symbolu budynku i cyfrze aplikacja podpowiada sale tego budynku z funkcją i piętrem. Samego numeru bez budynku nie szuka, tylko prosi o dopisanie budynku. Aplikacja pokazuje plan piętra sali z wyróżnioną salą oraz jej funkcję i piętro z danych PWr. To samo pokazuje dotknięcie sali z numerem na planie. Z wyniku osoba może otworzyć opis budynku. | US1.1, NFR-40, decyzja 44 |
| US18.2 | Przy znalezionej sali aplikacja podaje tekstem kroki. Pierwszy to wejście zalecane z jego piętrem, drugi winda z przybliżoną odległością od wejścia i piętrem sali. Na końcu jest sala z przybliżoną odległością od windy. Osoba może przejść kroki po kolei; mapa pokazuje wtedy miejsce każdego kroku na jego piętrze. Piętro wejścia pochodzi z danych planu PWr. Gdy go brak, aplikacja przyjmuje parter i mówi to w kroku. Sala na piętrze wejścia ma kroki bez windy, z odległością od wejścia. Trasy nie rysuje. | BR-25, decyzja 44 |
| US18.3 | Gdy sali nie ma w danych, budynek nie ma wejścia zalecanego albo żadna winda nie łączy piętra wejścia z piętrem sali, aplikacja mówi to zdaniem. Proponuje wtedy opis budynku. | BR-25 |

Odwiedzający w MVP nie ma listy własnych zgłoszeń, więc US4.4 kończy jego ścieżkę na potwierdzeniu. Potrzebę takiej listy sprawdzimy w wywiadach.

## Kryteria: Zbierający

| AC | Kryterium | Odwołania |
| --- | --- | --- |
| US6.1 | Uśrednianie pozycji trwa 30 s. Na ekranie widać dokładność pozycji i liczbę satelitów osobno dla każdego systemu GNSS. | NFR-1, NFR-2, NFR-23 |
| US6.2 | Aplikacja podpowiada najbliższy budynek, chyba że punkt jest daleko od budynków PWr (BR-G4). Zbierający go potwierdza, wybiera inny albo zostawia „poza budynkiem”. | NFR-4, BR-G2, BR-G4 |
| US6.3 | W budynku szczegółowym Zbierający przesuwa punkt na planie wybranego piętra. Zgłoszenie dostaje oznaczenie „korekta ręczna”. | NFR-3 |
| US6.4 | W każdym budynku i poza budynkiem Zbierający przesuwa punkt na mapie. Zgłoszenie dostaje oznaczenie „korekta ręczna”. | NFR-3, BR-G1, BR-G2 |
| US6.5 | Ekran pomiaru pokazuje mapę nieba z położeniem satelitów; system każdego satelity jest rozróżniony nie tylko kolorem. | NFR-21 |
| US7.1 | Bez typu bariery, uciążliwości 1–3 i zdjęcia zgłoszenia nie da się zapisać. | — |
| US7.2 | W budynku szczegółowym piętro wybiera się z etykiet z danych PWr. W budynku podstawowym wpisuje się liczbę całkowitą, z dopiskiem „półpiętro” lub bez. | BR-G1 |
| US7.3 | Przy typie TB-29 „inna bariera” opis jest obowiązkowy. | TB-29 |
| US7.4 | Formularz pokazuje budynek i miejsce z pomiaru. Miejsce można zmienić, wracając do pomiaru, a wpisane pola zostają; piętro zostaje tylko w tym samym budynku. Wyjście z formularza z niezapisanymi zmianami wymaga potwierdzenia. | US6.2, NFR-23 |
| US8.1 | Lista pokazuje każde własne zgłoszenie z pomiaru precyzyjnego i każdą własną zmianę z jednym statusem: lokalne, „Nie wysłano”, wysłane, w weryfikacji, przyjęte, odrzucone albo archiwalne. Odrzucone ma powód odrzucenia, a „Nie wysłano” powód z US9.5. Zgłoszenie, którego zmiana czeka w telefonie, ma przy statusie napis „Zmiana czeka na wysłanie”. Najnowsze zgłoszenia są na górze, a zgłoszenia, które można poprawić, mają „Otwórz”. Zgłoszeń szybkich lista nie pokazuje (US4.4). | NFR-21, BR-18, US4.4 |
| US8.2 | Status „wysłane” pojawia się dopiero wtedy, gdy zgłoszenie czeka w kolejce na serwerze. Status „w weryfikacji” pojawia się, gdy wziął je Weryfikator. | US10.4 |
| US8.3 | Zgłoszenie przed decyzją Weryfikatora można edytować. Odrzucone można poprawić i wysłać ponownie. | BR-3 |
| US8.4 | Każdy Zbierający, także inny niż autor, zaczyna na karcie budynku, przy wybranym zgłoszeniu przyjętym, zmianę z oznaczeniem „bariera usunięta”. Do decyzji Weryfikatora zmiana przechodzi te same statusy co zgłoszenie i po synchronizacji ma status „wysłane”. Po przyjęciu jest od razu archiwalna (US10.6). Bariera zostaje na mapie do decyzji Weryfikatora. | BR-3, US10.6, decyzja 33 |
| US9.1 | Bez sieci aplikacja pokazuje wskaźnik braku sieci, a nowe zgłoszenie czeka w kolejce ze statusem „lokalne”. | NFR-5, NFR-7 |
| US9.2 | Po powrocie sieci synchronizacja rusza bez działania użytkownika. | NFR-6, NFR-8 |
| US9.4 | Przy awarii serwera (odpowiedź 5xx) albo chwilowym limicie żądań (429) zgłoszenie zostaje w kolejce ze statusem „lokalne”, a wysyłka ponawia się sama. Przy wygasłym zalogowaniu (401) zgłoszenie też czeka, aplikacja prosi o ponowne zalogowanie, a po nim albo po samoczynnym odnowieniu logowania wysyła zgłoszenie bez działania użytkownika. | NFR-50, BR-9, BR-26, US14.4, NFR-34 |
| US9.5 | Gdy serwer odmawia przyjęcia zgłoszenia (403, 400, 404 albo 413), zgłoszenie zostaje w telefonie ze statusem „Nie wysłano” i nie ponawia się samo. Lista pokazuje powód i „Otwórz”. Ponowny zapis z formularza wysyła zgłoszenie znów. Licznik „Czeka na wysłanie” nie liczy zgłoszeń „Nie wysłano”. | BR-26, US8.1, US14.1 |
| US9.3 | Przy konflikcie wersji aplikacja pokazuje obie wersje, a wybór należy do Zbierającego: własna albo z serwera. Żadna zmiana nie znika po cichu. Aplikacja nazywa pola, którymi wersje się różnią. | NFR-9, BR-3 |
| US15.1 | W budynku szczegółowym Zbierający oznacza wybrane piętro jako obejrzane. W budynku podstawowym oznacza cały budynek jako „obejrzany”. | US11.1 |
| US15.2 | Znacznik cofa Zbierający, który go postawił. Inny Zbierający nie może go cofnąć. Cofnięcie wymaga potwierdzenia ze zdaniem o skutku dla postępu. | US11.3 |
| US15.3 | Bez sieci znacznik i jego cofnięcie czekają w telefonie jak zgłoszenie i wysyłają się same po powrocie sieci. | NFR-5, NFR-6, decyzja 33 |

Ręczną korektę punktu opisują dwa kryteria: na planie piętra i na mapie. Korekta na planie działa tylko w budynku szczegółowym, więc ma priorytet „Powinno być”, podobnie jak mapa nieba. W MVP punkt poprawia się na mapie.

## Kryteria: Weryfikator i Koordynator

| AC | Kryterium | Odwołania |
| --- | --- | --- |
| US10.1 | Przy sprawdzaniu Weryfikator widzi podobne zgłoszenia w promieniu 10 m: typ, zdjęcie i odległość. | — |
| US10.2 | Odrzucenie, także duplikatu, jest niemożliwe bez powodu odrzucenia. | — |
| US10.3 | Zgłoszenia szybkiego nie da się przyjąć, zanim Weryfikator nie ustali typu bariery i uciążliwości. | decyzja 29 |
| US10.4 | Zgłoszenie wzięte przez Weryfikatora ma status „w weryfikacji” i znika z kolejki pozostałych Weryfikatorów. Kolejka pokazuje przy każdym zgłoszeniu rodzaj, budynek i datę wysłania, od najdawniej wysłanego. | decyzja 29 |
| US10.5 | Weryfikator nie widzi w kolejce własnych zgłoszeń ani zmian „bariera usunięta”, które sam złożył. | BR-4, decyzja 33 |
| US10.6 | Po przyjęciu zmiany „bariera usunięta” bariera znika z mapy i karty budynku. Zgłoszenie zostaje w systemie z tym oznaczeniem. | US1.3, decyzja 32 |
| US10.7 | Weryfikator widzi osobno zgłoszenia, które wziął i o których jeszcze nie zdecydował, i może do nich wrócić. | BR-11 |
| US10.8 | Przy zmianie oznaczenia wejścia Weryfikator widzi, czy oznaczenie zmieniło się od jej wysłania. Przy zmianie „bariera usunięta” widzi zdjęcie poprzedniego zgłoszenia obok nowego i status poprzedniego zgłoszenia. Przy nowej wersji widzi nazwy pól zmienionych przez autora. | BR-3, BR-19, BR-23, BR-24 |
| US11.1 | Dla każdego budynku widać odsetek pięter obejrzanych (budynek szczegółowy) albo znacznik „obejrzany” (budynek podstawowy). Obok są liczby zgłoszeń czekających na weryfikację i przyjętych. | US15.1 |
| US11.2 | Gdy znacznik piętra obejrzanego albo jego cofnięcie dotrze na serwer, postęp budynku pokazuje nową wartość, np. 4 z 5 pięter, czyli 80 procent. Ekran podaje datę i godzinę odczytu postępu i pozwala go odświeżyć. | US15.3 |
| US11.3 | Koordynator cofa znacznik piętra obejrzanego postawiony przez dowolnego Zbierającego. Cofnięcie wymaga potwierdzenia ze zdaniem o skutku dla postępu. | decyzja 32, decyzja 93 |
| US11.4 | Dla każdego budynku szczegółowego widać liczbę wejść ze źródłem oznaczenia „obchód” wśród wszystkich jego wejść, np. „Wejścia sprawdzone na miejscu: 1 z 6”. | BR-24, M-1, decyzja 38 |
| US12.1 | Po zaproszeniu osoba z podanym adresem e-mail loguje się i ma wybraną rolę. | BR-2 |
| US12.2 | Zaproszenie na adres istniejącego konta dodaje mu rolę, a dotychczasowe role zostają. | BR-1, BR-2 |
| US13.1 | Plik GeoJSON otwiera się w QGIS bez ustawiania układu współrzędnych i ma współrzędne w WGS84. | NFR-43 |
| US13.2 | Plik CSV ma współrzędne w PUWG 1992 (EPSG:2180) i otwiera się w QGIS jako warstwa punktów. | NFR-43 |
| US13.3 | Eksport zawiera tylko bariery bieżące ze zgłoszeń przyjętych, bez barier usuniętych i bez danych autora. | BR-6, NFR-38, decyzja 33 |

US10.1 to lista podobnych zgłoszeń, czyli możliwych duplikatów. Ma priorytet „Musi być”, bo bez niej Weryfikator nie odsieje duplikatów (N8). Pokaz w A-1 opiera się na podobnym zgłoszeniu 5 m dalej (decyzja 37).

Usunięcie bariery nie ma osobnego procesu ani formularza. Przechodzi tę samą drogę co każda zmiana zgłoszenia przyjętego (BR-3), więc mapa nie pokazuje już naprawionej windy (N2).

## Kryteria: oznaczenie wejścia

| AC | Kryterium | Odwołania |
| --- | --- | --- |
| US17.1 | Przy imporcie budynków wejście dostaje oznaczenie „dostępne” albo „niedostępne” z danych PWr albo OpenStreetMap. Wejście bez takich danych ma oznaczenie „brak danych” tekstem i ikoną. | BR-24, NFR-21 |
| US17.2 | Zbierający na obchodzie składa zmianę oznaczenia wejścia z nowym zdjęciem. Sprawdza ją inny Weryfikator, a po przyjęciu nowe oznaczenie widać na karcie budynku. | BR-4, BR-24 |
| US17.3 | Dla każdego wejścia widać datę i źródło oznaczenia: „import” albo „obchód”. Gdy są wspólne dla wszystkich wejść budynku, stoją raz pod listą wejść. | BR-24 |

Zmiana oznaczenia wejścia to zgłoszenie, więc przechodzi te same statusy co każde zgłoszenie. Po przyjęciu jest od razu archiwalna, podobnie jak „bariera usunięta” (BR-24).

## Kryteria: zgłoszenie głosem

| AC | Kryterium | Odwołania |
| --- | --- | --- |
| US19.1 | Dialog zgłoszenia działa na V4 i składa to samo zgłoszenie szybkie: zdjęcie z tego samego aparatu, grupę barier i pozycję z V4. Zgłoszenie głosem mają tylko role z dostępem do V4; intencja zgłoszenia z asystenta na V1 kieruje Gościa do logowania, a osobę zalogowaną na V4 z rozpoznanymi polami. | BR-8, NFR-27, US4.1 |
| US19.2 | Gdy pierwsze zdanie nie podaje grupy barier, aplikacja pyta o nią jednym pytaniem. Grupy podanej w pierwszym zdaniu nie pyta drugi raz. | US4.3 |
| US19.3 | Przed wysłaniem aplikacja pyta o potwierdzenie i wysyła dopiero po „tak”. Po „nie” wraca do pytania o grupę, a zdjęcie zostaje. | NFR-23 |
| US19.4 | Słowo „anuluj” w każdym kroku kończy dialog bez wysłania zgłoszenia. | NFR-23 |
| US19.5 | Po dwóch nieudanych próbach rozpoznania aplikacja przechodzi do kroków V4 z polami wypełnionymi tym, co już rozpoznała. | US4.1 |

Odczyt informacji o budynkach, wejściach i salach z asystenta na V1 działa także dla Gościa niezalogowanego bez wysyłania danych. Ścieżka zgłoszenia głosem (`US19`) zostaje przy V4, bo ma najmniej danych i zachowuje zdjęcie oraz pozycję z V4 (`BR-8`). Inne polecenia głosowe są odłożone:

- stan pozycji GPS przy pomiarze C1 — Zbierający patrzy na ekran pomiaru, więc głos nic mu nie skraca;
- eksport K3 — Koordynator robi go rzadko przy biurku;
- formularz C2 — ma wiele pól i wymaga wcześniej sprawdzonego dialogu zgłoszenia szybkiego.

## Kryteria: logowanie

| AC | Kryterium | Odwołania |
| --- | --- | --- |
| US14.1 | Bez wymaganej roli aplikacja nie pokazuje ekranu czynności, a serwer odrzuca próbę jej wykonania. | NFR-33 |
| US14.2 | Gość niezalogowany po wybraniu zgłoszenia szybkiego widzi przed zdjęciem prośbę o logowanie albo rejestrację. | RO-GOS |
| US14.3 | Nowe konto z samodzielnej rejestracji ma tylko uprawnienia Odwiedzającego. | BR-1, BR-2 |
| US14.4 | Aplikacja pamięta zalogowanie do wylogowania albo wycofania zgody, więc prośba o logowanie przy zgłoszeniu szybkim pojawia się tylko za pierwszym razem. | NFR-35 |

Uprawnienia każdej roli podaje macierz na stronie [Role i uprawnienia](../biznes/role.md). Sposób logowania opisują NFR-31 i NFR-32.

## Mapa historii

| Aktywność | Zacząć korzystać | Sprawdzić budynek | Zgłosić barierę szybko | Zmierzyć i opisać barierę | Wysłać i śledzić zgłoszenia | Zweryfikować zgłoszenie | Prowadzić inwentaryzację |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Kto | każda rola | RO-GOS, RO-ODW | RO-ODW | RO-ZBI | RO-ZBI | RO-WER | RO-ZBI, RO-KOO |
| Kroki TO-BE | przed T7 | T20–T23 | T7–T10 | T1–T6 | T6a, T6b, T10–T13, T19 | T14–T19 | T24–T29 |
| **Musi być (MVP)** | US14 logowanie | US1 wyszukiwanie<br>US2 karta budynku<br>US3 „Którędy wejść”<br>US17 oznaczenie wejścia | US4 zgłoszenie szybkie | US6 pomiar bez US6.3, US6.5<br>US7 formularz | US8 statusy, „bariera usunięta”<br>US17.2 zmiana oznaczenia wejścia<br>US9 synchronizacja | US10 z podobnymi zgłoszeniami | US15 piętro obejrzane<br>US11 postęp<br>US13 eksport |
| **— linia MVP —** | | | | | | | |
| **Powinno być** | US5 pomoc | US16 plan piętra<br>US18 wyszukanie sali | US19 zgłoszenie głosem | US6.3 korekta na planie<br>US6.5 mapa nieba | — | — | — |
| **Może być** | wersja angielska, tryb ciemny | kolejne budynki szczegółowe, dane z deklaracji dostępności, miejsce portierni na karcie budynku | — | — | — | — | US12 zaproszenie |

Kolumny idą w kolejności korzystania z aplikacji, od Gościa niezalogowanego do Koordynatora. Kroki TO-BE każdej aktywności podaje drugi wiersz. Wiersze nad linią MVP muszą działać na pokazie. Pozycje „Może być” bez numeru nie mają jeszcze historyjek; dostaną je, gdy wejdą do planu sprintu.

**Nie tym razem:** nawigacja po trasie (także w budynkach), iOS, Google Play, sztuczna inteligencja, czat, powiadomienia push. Poza zakresem są też szerokość korytarzy i wymiary wind, awarie bez sprawdzenia przez Weryfikatora, osobny proces usuwania bariery, lista własnych zgłoszeń Odwiedzającego.

## Źródła

- Format historyjki „Jako…, chcę…, aby…” (Mountain Goat Software): <https://www.mountaingoatsoftware.com/agile/user-stories>
- Priorytety MoSCoW (Agile Business Consortium): <https://www.agilebusiness.org/dsdm-project-framework/moscow-prioritisation.html>
- Mapa historii: aktywności w poziomie, linie wydań (Nielsen Norman Group): <https://www.nngroup.com/articles/user-story-mapping/>
- Składnia scenariuszy Gherkin (Cucumber): <https://cucumber.io/docs/gherkin/reference/>

Dostęp do źródeł: 27.10.2026.
