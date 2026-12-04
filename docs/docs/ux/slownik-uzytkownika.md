# Słownik użytkownika

!!! warning "Napisy to hipoteza, do potwierdzenia w wywiadach"
    Wszystkie napisy i komunikaty na tej stronie to propozycje zespołu. Sprawdzimy je w wywiadach ze [scenariusza](scenariusz-wywiadu.md) i w prototypie papierowym, a potem poprawimy.

Strona zamienia pojęcia dokumentacji na napisy w aplikacji. Gość i Odwiedzający dostają słowa zrozumiałe dla osoby starszej, bo dla nich projektujemy najpierw ([PE-1](persony.md)). Role zespołu mogą widzieć krótkie pojęcia ze [słownika pojęć](../biznes/slownik.md).

Słownik pojęć zostaje źródłem nazw w dokumentach i w kodzie. Ta strona ustala tylko to, co osoba czyta na ekranie. Robocze etykiety pochodzą z [wymagań do ekranów](wymagania-ekranow.md), a zmiany w nich zbiera sekcja [Propozycje do wymagań ekranów](#propozycje).

## Zasady napisów

| Zasada | Przykład | Dlaczego |
| --- | --- | --- |
| Przycisk czynności zaczyna się od czasownika w trybie rozkazującym. | „Zrób zdjęcie”, „Pokaż wejście na mapie” | Osoba wie, co się stanie po dotknięciu. |
| Przycisk do listy albo ekranu nosi nazwę tego miejsca, taką jak nagłówek ekranu docelowego. | „Moje zgłoszenia” prowadzi do ekranu „Moje zgłoszenia” | Osoba sprawdza, czy trafiła tam, gdzie chciała (NFR-15, WCAG 3.2.4). |
| Wyjątki od trybu rozkazującego to utarte zwroty rezygnacji i przejścia oraz odpowiedzi na pytanie z ekranu. | „Nie teraz”, „Dalej”, „Zdecyduję później”, „Poza budynkiem”, „Coś innego” | Brzmią naturalnie, a forma rozkazująca byłaby sztuczna. |
| Aplikacja mówi o sobie „my”, do osoby „Ty”, a zaimki pisze wielką literą. | „Wyślemy je, gdy wróci internet.” | Jeden głos na wszystkich ekranach. |
| Komunikat mówi, co się stało i co zrobić, w najwyżej 2 krótkich zdaniach. | „Telefon nie ustalił, gdzie jesteś. Podejdź do okna albo wyjdź na zewnątrz i spróbuj ponownie.” | NFR-15 (WCAG 3.3.1, 3.3.3), NFR-50 [1] |
| Komunikat nie obwinia osoby. | „Nie znaleźliśmy budynku” zamiast „Błędny symbol” | PE-1 przypisuje winę sobie i rezygnuje ([persony](persony.md)), a obwinianie siebie to częsta reakcja użytkowników [2]. |
| Dla Gościa i Odwiedzającego nie ma żargonu technicznego. | „Bez internetu” zamiast „tryb offline” | Lista zakazanych słów jest w tabeli niżej. |
| Bez anglicyzmów. | „Plik”, „Pobierz” | Wyjątek: podpis mapy „© OpenMapTiles · © OpenStreetMap”, bo wymaga go NFR-37. |
| Jedno słowo ma jedno znaczenie w całej aplikacji. | „niedostępne” tylko o wejściu | Osoba nie myli wejścia z brakiem planu albo zdjęcia. |
| Cudzysłów w aplikacji to „…”. W dokumentacji cały napis stoi już w „…”, więc cudzysłów wewnątrz napisu zapisujemy jako »…«. | W dokumentacji „Co znaczy »Dostępne«”, na ekranie: Co znaczy „Dostępne” | Zasada polskiej interpunkcji: „…” to cudzysłów zwykły, a »…« to cudzysłów wewnątrz cytatu. |
| Nazwa wejścia stoi w cudzysłowie tylko wtedy, gdy jest własną nazwą z danych. „Wejście” i „Wejście główne”, które nadaje import (BR-27), stoją bez cudzysłowu w każdym napisie: na karcie, w arkuszu, w zgłoszeniu i w nazwie dla TalkBack. | „Zalecane: »Wejście dostosowane«.”, ale „Zalecane: Wejście główne.” i „Wejście: Wejście, od strony E-3, od południa” | Cudzysłów mówi, że to nazwa, którą osoba zobaczy na miejscu. Słowa, które sami wstawiamy, nie są taką nazwą, a „»Wejście«” w napisie „Wejście: »Wejście«” czyta się jak błąd (decyzja z 19.11.2026). |
| Daty jako 12.11.2026, liczby cyframi. | „3 kroki”, „Krok 2 z 3” | Cyfry czyta się szybciej niż słowa. |
| Jednoliterowe słowo, np. „i”, „w” albo „z”, nie zostaje na końcu wiersza: po nim stoi twarda spacja. | „Konto i praca” łamie się jako „Konto / i praca” | Zasada polskiego składu. Przy dużej czcionce wiersz zaczyna się od słowa, które niesie znaczenie. |

Słowa, których Gość i Odwiedzający nie widzą:

| Pojęcie dokumentacji | Zamiast niego |
| --- | --- |
| synchronizacja | „dane z 12.11.2026” |
| tryb offline, sieć | „Bez internetu” |
| GNSS, GPS, pozycja | „miejsce”, „gdzie jesteś” |
| status zgłoszenia | brak; Odwiedzający widzi tylko potwierdzenie (US4.4) |
| eksport | brak; ekran tylko dla Koordynatora |
| serwer | brak; komunikaty mówią o internecie |
| zgłoszenie (rzeczownik) | „zdjęcie bariery”, „bariera” |
| weryfikacja | „sprawdzenie”, „Sprawdzone 12.11.2026” |
| karta budynku | „opis budynku” |
| import, obchód | „Z map i opisów”, „Sprawdzone na miejscu” |
| uruchomienie | „otwarcie” |

## Napisy wspólne (hipoteza, do potwierdzenia w wywiadach)

Kolumna „Do sprawdzenia w wywiadzie” podaje pytanie, przy którym słuchamy słów uczestnika. Scenariusz zabrania pokazywania szkiców. Dlatego same napisy sprawdzimy dopiero w drugiej rozmowie (pytanie 6.3) i w prototypie papierowym.

| Pojęcie w dokumentacji | Napis w aplikacji | Dla kogo (rola) | Dlaczego tak | Do sprawdzenia w wywiadzie (nr pytania) |
| --- | --- | --- | --- | --- |
| pasek dolny: mapa kampusu | „Mapa” | wszystkie | Jedno słowo, znane z każdej aplikacji map. | 1.3, część 5 |
| pasek dolny: zgłoszenie szybkie | „Zgłoś barierę” | wszystkie | Czasownik mówi, co się stanie. Rzeczownik „zgłoszenie” znika. | 4.5, 4.6 |
| pasek dolny: „Pomoc” | „Pomoc” | wszystkie | bez zmian | 4.7 |
| pasek dolny: „Konto” | „Konto” | Gość, Odwiedzający | bez zmian | 4.7, 4.8 |
| pasek dolny: „Konto” z pracą ról | „Konto i praca” | Zbierający, Weryfikator, Koordynator | Rozstrzygnięcie sporu z recenzji, sekcja [Nazwa wejścia do pracy zespołu](#nazwa-wejscia). | 10.1, 6.3 |
| przycisk „Wstecz” | „Wstecz” ze strzałką w lewo | wszystkie | Strzałka i słowo, zawsze w tym samym miejscu. Strzałkę „wstecz” osoba zna z telefonu, a słowo mówi, co się stanie (PW-11). | obserwacja w części 3 |
| wskaźnik braku sieci | jedna linia „Bez internetu · dane z 12.11.2026”; Zbierający zamiast „dane z …” widzi „Ostatnia synchronizacja: 12.11.2026, 10:42” | wszystkie | „Internet” zna każdy, a „sieć” i „offline” to żargon. Data mówi, że dane w telefonie mogą być nieaktualne (decyzja 54). | 3.2 |
| data ostatniej synchronizacji | „dane z 12.11.2026”, po „Bez internetu ·” | Gość, Odwiedzający | Mówi, jak stare są dane, bez słowa „synchronizacja”. | 2.5, 4.3 |
| data ostatniej synchronizacji | „Ostatnia synchronizacja: 12.11.2026, 10:42” | Zbierający | Krótkie pojęcie dokumentacji. PE-2 ma wysokie umiejętności cyfrowe. | 10.3 |
| „Wróć do mapy” | „Wróć do mapy” | wszystkie | bez zmian | 4.8 |
| „Spróbuj ponownie” | „Spróbuj ponownie” | wszystkie | bez zmian | 3.2 |

## Napisy dla Gościa i Odwiedzającego (hipoteza, do potwierdzenia w wywiadach)

| Pojęcie w dokumentacji | Napis w aplikacji | Dla kogo (rola) | Dlaczego tak | Do sprawdzenia w wywiadzie (nr pytania) |
| --- | --- | --- | --- | --- |
| mapa kampusu (nagłówek V1) | „Mapa kampusu” | wszystkie | bez zmian | 1.3 |
| symbol budynku (pole V1) | „Szukaj budynku, np. C-13” | wszystkie | Czasownik mówi, co zrobić, jak w innych polach wyszukiwania. Słowo „budynek” zna każdy, a przykład pokazuje zapis. Tekst mieści się w jednym wierszu na ekranie 360 dp. | 1.3, część 5 |
| przejście między mapą a listą budynków (V1) | „Pokaż listę” na mapie, „Pokaż mapę” na liście | wszystkie | Czasownik i to, co się pokaże, jak inne przejścia. Lista pomaga osobie, której mapa sprawia kłopot, i czytnikowi TalkBack. | część 5 |
| przyciski „+” i „−” | „Powiększ” i „Pomniejsz” | wszystkie | Sam znak „+” nie mówi, co powiększy. | obserwacja w części 3 |
| przyciski przesuwania mapy | strzałki na mapie; nazwa dla TalkBack „Przesuń mapę w górę”, „…w dół”, „…w lewo”, „…w prawo” | wszystkie | Cztery strzałki w krzyżu na mapie, każda co najmniej 48 dp. Kierunek widać po położeniu i strzałce, a pełną nazwę czyta TalkBack (PW-11). PE-1 nie lubi przeciągania. | obserwacja w części 3 |
| karta budynku (nagłówek V2) | symbol, np. „A-1”, przy konturze wspólnym bez planów oba symbole z ukośnikiem, np. „T-18 / T-22”, a pod nim nazwa budynku bez powtórzonego symbolu, np. „Budynek główny”; bez nazwy sam symbol albo symbole; TalkBack czyta „Budynek A-1, Budynek główny”, bez nazwy „Budynek C-4”, a przy dwóch symbolach „Budynki T-18, T-22” | wszystkie | Osoba szuka budynku, a nie „karty”. Wspólny kontur bez osobnych danych pokazuje oba symbole na jednej karcie bez zbędnego wyboru. | 4.4 |
| karta budynku (w zdaniach) | „opis budynku” | Gość, Odwiedzający | Tego słowa używa pytanie 4.4 scenariusza. „Karta” kojarzy się z kartą płatniczą (hipoteza). | 4.4 |
| oznaczenie wejścia „dostępne” | „Dostępne” | wszystkie | Słowo z kryterium US2.1, krótkie. „Bez schodów” byłoby nieprawdą przy wejściu z podnośnikiem (recenzja B3, uwaga 12). | 4.1, 4.2, część 5 |
| oznaczenie wejścia „niedostępne” | „Niedostępne” | wszystkie | Przeciwieństwo „Dostępne”. To słowo nie pada w innym znaczeniu. | 4.1, 4.2 |
| oznaczenie wejścia „brak danych” | „Brak danych” | wszystkie | Mówi uczciwie, że nie wiemy, i różni się od „Niedostępne” (US17.1). | 4.3, 4.4 |
| wejście zalecane (V2, arkusz wejścia, BR-25) | „Zalecane” | wszystkie | Jedno słowo obok oznaczenia mówi, którym wejściem wejść (decyzja 48). Napis nie podaje piętra, żeby etykieta była krótka; piętro podają kroki do sali i opis wejścia (decyzje 53 i 64). | 4.1 |
| wejście bez nazwy w danych (lista „Wejścia” na V2, arkusz wejścia, podpis pinezki na V1, TalkBack) | „Wejście” | wszystkie | Tak samo nazywa się wejście z planów PWr bez nazwy w uwagach (BR-27). Jedno zjawisko ma więc jedną nazwę, z jakiegokolwiek źródła są dane. Dopisek „bez nazwy w danych” w podpisie na mapie czytał się jak komunikat o błędzie (decyzja z 18.11.2026). | 4.4 |
| kilka wejść bez oznaczenia i bez nazwy (V2, grupa „Wejścia”) | „3 wejścia”, pod nim „Nikt jeszcze nie sprawdził tych wejść.”; 2–4 „wejścia”, 5 i więcej „wejść” | wszystkie | Dwa jednakowe bloki „Brak danych” i „Wejście” czytają się jak błąd i nie dają odróżnić wejść. Jeden wiersz z liczbą mówi to samo krócej i nazywa wejścia tak jak pojedynczy wiersz. Zdanie pod nim mówi, dlaczego danych brak, i zaprasza do zgłoszenia. | 4.3, 4.4 |
| arkusz wejścia na mapie (V1) | nagłówek „Wejście”, pod nim wiersz „Budynek A-1”; przy wejściu głównym dopisek „wejście główne”. Pod oznaczeniem i źródłem część „Bariery przy tym wejściu”, gdy są przyjęte zgłoszenia. Dalej „Dojście”, „Drzwi” z „Szerokość drzwi: 90 cm” i „Za drzwiami”, gdy są w danych | wszystkie | Wiersz budynku mówi, do którego budynku prowadzi wejście, bez szukania konturu, więc nagłówek go nie powtarza. Części mają te same nagłówki przy każdym wejściu, więc arkusze różnych wejść czyta się tak samo. Bariera stoi przed opisem, bo osoba ma się o niej dowiedzieć bez przewijania (decyzja z 19.11.2026). | 4.1 |
| arkusz znaku planu (V1) | nagłówek „Toaleta dostosowana” albo „Schody”, pod nim wiersz „Budynek A-1”, a niżej etykieta piętra z danych PWr, np. „Parter” | wszystkie | Te same słowa co chip na V2 i etykiety pięter jak w kolumnie pięter. | 4.2 |
| chipy na V2 (pełny ekran) | „Winda”, „Toaleta dostosowana” | wszystkie | Chip stoi tylko przy fakcie z danych, nigdy przy braku (decyzja 48). Wejście dostępne podaje wiersz o wejściach, więc chipa nie powtarzamy (US2.8). | 4.1, 4.2 |
| część „Za drzwiami” (V1, arkusz wejścia) | „Winda przy klatkach C i D, ok. 30 m od wejścia.” Bez klatek w danych: „Winda, ok. 30 m od wejścia.” Pod spodem „Jeździ od piwnicy do 3 piętra.” Przy nazwie piętra spoza odmiany: „Jedzie na: piwnica, parter, antresola.” | wszystkie | Zdanie z odmianą czyta się jak mowa (decyzja z 18.11.2026). Listę pięter zostawiamy tam, gdzie odmiana dałaby złe słowo. Słowo „ok.” mówi, że to odległość w przybliżeniu. | 4.2 |
| zgłoszenie szybkie przy wejściu (V2, arkusz wejścia) | „Zgłoś barierę przy wejściu”; nazwa dla TalkBack „Zgłoś barierę przy wejściu: »nazwa wejścia«”. Na kroku 1 V4 „Wejście: »nazwa wejścia«”, a bez nazwy w danych bez cudzysłowu: „Wejście: Wejście główne” albo „Wejście: Wejście, od strony E-3, od południa” | wszystkie; Gość przechodzi do L1 | Zaczyna się nazwą ekranu V4, a koniec odróżnia ten przycisk od pozycji „Zgłoś barierę” w pasku dolnym: wejście będzie już wybrane (WCAG 2.4.6, 2.5.3). | 4.6 |
| zgłoszenie szybkie przy obiekcie planu (V1, arkusze toalety, schodów i windy) | „Zgłoś barierę przy toalecie”, „Zgłoś barierę przy schodach”, „Zgłoś barierę przy windzie”; nazwa dla TalkBack z budynkiem i piętrem, np. „Zgłoś barierę przy toalecie: Budynek A-1, parter”. Na kroku 1 V4 nagłówek arkusza z budynkiem i piętrem, np. „Toaleta dostosowana: Budynek A-1, parter” | wszystkie; Gość przechodzi do L1 | Początek jak przy wejściu, a koniec mówi, przy czym stoi bariera (WCAG 2.4.6, 2.5.3). Budynek i piętro odróżniają przyciski czytane przez TalkBack poza arkuszem. | 4.6 |
| wybór budynku obok dwóch konturów (V1) | nagłówek „Który budynek?”; wiersz budynku na każdy kontur w zasięgu dotknięcia, np. „Budynek A-1” i „Budynek A-4”, z nazwą z danych pod napisem, gdy jest; „Zamknij” | wszystkie | Dotknięcie między dwoma różnymi konturami pyta, o który budynek chodzi; kontur wspólny bez planów otwiera wspólną kartę bez tego arkusza. Wybór otwiera kartę, więc ma ten sam wiersz co przejście do karty w innych arkuszach (decyzja z 18.11.2026). | 1.3 |
| tereny mapy (V1) | Przycisk z nazwą wybranego terenu, np. „Kampus główny”. Nagłówek panelu: „Teren na mapie”. Teren na liście: nazwa, a pod nią „9 budynków · 2 km”. Przy wybranym: „78 budynków · wybrany”. Dopisek wyniku: „Wittigowo · inny teren”. Napis po zmianie terenu: „Pokazuję teren: Wittigowo · 2 km na południowy wschód”. Nazwa przycisku dla TalkBack: „Teren: Kampus główny. Zmień teren” | wszystkie | „Teren” zamiast „kampus”, bo budynki PWr stoją w kilku miejscach miasta, a „kampus” znaczy już całą mapę. Nazwę terenu widać cały czas (US1.6). Liczba budynków i odległość pomagają wybrać teren bez znajomości nazw (US1.7). Dopisek i napis mówią, że mapa zmieniła teren (US1.8). Napis podaje też odległość i kierunek, więc ta informacja nie zależy od samego ruchu mapy (NFR-56). | 1.3 |
| przejścia z V1 i V2 | „Pokaż na mapie” (karta sali przy dużej czcionce), „Pokaż budynek na mapie” (V2 na cały ekran), „Pokaż na planie”, „Pokaż wyjścia ewakuacyjne (2)” | wszystkie | Czasownik i to, co się pokaże. Rozwinięty przycisk wyjść ma napis „Ukryj wyjścia ewakuacyjne (2)”, bo mówi, co zrobi następne dotknięcie. | 4.4, 6.3 |
| przejście do karty budynku z arkusza (V1: arkusze wejścia, toalety, schodów i bariery, karta sali, „Który budynek?”) | wiersz „Budynek A-1” ze znakiem budynku i strzałką w prawo; nazwa dla TalkBack „Budynek A-1, otwiera opis budynku” | wszystkie | Jeden wzór we wszystkich arkuszach, więc osoba uczy się go raz. Napis to budynek z symbolem, a czynność dopowiada TalkBack tymi słowami co na liście budynków. Nazwa zaczyna się widocznym napisem (WCAG 2.5.3). Przycisku „Pokaż opis budynku” już nie ma: jeden cel ma jeden wzór (decyzja z 18.11.2026). | 4.4 |
| karta sali (V1) | nagłówek listy „Jak dojść” i przycisk „Pokaż po kolei”; tytuł kroku po wyjeździe windą „Wyjście z windy”, tytuł ostatniego kroku „Na miejscu”. W trybie „po kolei”: „Krok 1 z 4”, „Wszystkie kroki”, „‹ Wstecz” i „Dalej ›”. W wybranym kroku „Szczegóły wejścia ›” albo „Szczegóły windy ›”, a w arkuszu z nich „‹ Sala 329” (TalkBack: „Wróć do sali 329”) | wszystkie | „Jak dojść” mówi, czego osoba szuka, a nie jak działa aplikacja. „Wyjście z windy” mówi, co osoba robi na piętrze sali, zanim ruszy dalej. „Na miejscu” nazywa cel drogi bez powtarzania nazwy sali z nagłówka. „Pokaż po kolei” nazywa czynność i to, co się stanie. Liczba kroków cyframi, jak w „Krok 2 z 4”. Pokaz drogi zaczyna sama osoba, więc karta nie rusza mapy bez prośby (decyzja z 19.11.2026). „Wszystkie kroki” mówi, dokąd wraca odsyłacz. „Wstecz” i „Dalej” to te same słowa co w innych krokach aplikacji (decyzja z 20.11.2026). | 4.4 |
| wyjście ewakuacyjne na rozwiniętej liście (V2) | pogrubione „Wyjście ewakuacyjne”, pod nim reszta opisu z danych, np. „Z pomieszczenia 41.”; „Szerokość drzwi: 90 cm”, gdy szerokość jest w danych; w bloku z ramką jak lista „Wejścia” | wszystkie | Wiersz czyta się jak wiersz wejścia: krótka nazwa, potem gdzie. Opis z planów PWr mówi, gdzie jest wyjście, bez zmyślonej nazwy. Szerokość drzwi tymi samymi słowami co w arkuszu wejścia. | 4.4 |
| wejście na mapie (V2) | „Pokaż wejście na mapie”; nazwa dla TalkBack z nazwą wejścia, np. „Pokaż wejście na mapie: »nazwa wejścia«”; bez nazwy w danych bez cudzysłowu, np. „Pokaż wejście na mapie: Wejście główne” | wszystkie | Inny cel niż „Pokaż budynek na mapie”, więc inne słowa (WCAG 2.4.6, decyzja 53). Arkusz wejścia nie ma przycisku do innego wejścia: inne wejścia są na liście „Wejścia” karty. | 4.4 |
| karta budynku nad mapą (V2) | obrysowany „Zamknij” w nagłówku; uchwyt z nazwą dla TalkBack „Wysokość karty” i bieżącą wysokością: „niska” albo „rozwinięta” | wszystkie | „Zamknij” jak w innych arkuszach mapy. Uchwyt mówi, co zmienia, i gdzie karta jest teraz (decyzja 115). „Rozwinięta”, nie „cały ekran”, bo stan pasuje do czynności TalkBack „Rozwiń” i „Zwiń” na tym samym uchwycie. | 4.4 |
| wiersz o wejściach (V2) | „Wejście dostępne”, „Brak wejścia dostępnego”, „Brak danych o wejściach” | wszystkie | Mówi słowami także o braku, bo chip stoi tylko przy fakcie z danych (US2.8). „Brak danych” nie udaje niedostępności (US17.1). | 4.1, 4.3 |
| bariera przy wejściu w wierszu wejścia (V2) | znak uciążliwości i np. „Tylko z pomocą: ciężkie drzwi”, „Blokada: wejście zamknięte” | wszystkie | Te same słowa uciążliwości co na mapie, a typ bariery z przyjętego zgłoszenia. Oznaczenie wejścia zostaje, bo ciężkie drzwi to nie zamknięte wejście (BR-25). | 4.1, 4.2 |
| odpowiedź pod wierszem o wejściach (V2) | „Zalecane: »Wejście dostosowane«. Drzwi 120 cm, winda ok. 30 m za drzwiami.”; przy wejściu „Wejście” z opisem położenia „Zalecane wejście od strony C-20, od północy. Drzwi 100 cm.”; „Żadne z 3 wejść nie jest dostępne.”, przy jednym wejściu „Jedyne wejście nie jest dostępne.”. Bariera przy wejściu zalecanym dodaje na końcu np. „Przy wejściu jest bariera: tylko z pomocą.”. Blokada każdego wejścia dostępnego daje „Jedyne wejście dostępne ma blokadę.” albo np. „Każde z 2 wejść dostępnych ma blokadę.” Wejście bez nazwy w danych stoi bez cudzysłowu: „Zalecane: Wejście główne.” | wszystkie | Zdanie odpowiada na pytanie o wejście tam, gdzie osoba już patrzy, bez osobnego ekranu (US3.1, US3.2). „Zalecane” powtarza słowo z grupy „Wejścia”, a „za drzwiami” mówi, gdzie liczy się odległość do windy. Opis położenia stoi bez cudzysłowu, bo nie jest nazwą. | 4.1 |
| źródło oznaczenia „obchód” z datą | „Sprawdzone na miejscu 12.11.2026” | wszystkie | Mówi, że ktoś tam był. To buduje zaufanie (N2). | 2.5, 4.3, 4.4 |
| źródło oznaczenia „import” z datą | „Z map i opisów, stan z 1.10.2026” | wszystkie | Import bierze dane z planów PWr i z OpenStreetMap. „Dane uczelni” byłyby nieprawdą przy OpenStreetMap (recenzja B3, uwaga 23). | 2.2, 4.3 |
| źródło oznaczenia z warstwy wejść PWr z datą (BR-27) | „Z planów Politechniki Wrocławskiej, stan z 10.1.2024” | wszystkie | Przy danych z planów uczelni źródło jest pewne, więc napis je nazywa. Data to data edycji warstwy. Brzmienie robocze, do potwierdzenia w wywiadzie. | 2.2, 4.3 |
| wejście bez nazwy w danych, opis położenia (BR-27) | Nazwa „Wejście”, główne w OpenStreetMap „Wejście główne”. Pierwszy wiersz pod nazwą to opis położenia: „Od strony B-7, od wschodu.” albo „Od wschodu.”. Drugi to uwaga uczelni, gdy jest. Numerów nie ma. | wszystkie | Nazwa nie udaje nazwy z danych, a budynek obok i stronę świata osoba sprawdzi na miejscu. Dwa wejścia z tym samym opisem różnią się miejscem na mapie (decyzja z 18.11.2026). | 4.4 |
| wejście z planów PWr bez nazwy w uwagach i bez nazwy w OpenStreetMap, z opisem dojścia (BR-27) | „Wejście” | wszystkie | Plany PWr wiedzą, że to wejście, a uwagi nie podają nazwy. Gdy wejście ma nazwę w OpenStreetMap, pokazuje tę nazwę. | 4.4 |
| data weryfikacji | „Sprawdzone 12.11.2026” | wszystkie | „Weryfikacja” to żargon, a data budzi zaufanie (N2). | 2.5, 4.4, 5.1 |
| zgłoszenie przyjęte (listy na V1 i V2) | nagłówek „Bariery w budynku”, w wierszu typ bariery | Gość, Odwiedzający | Osoba widzi bariery, a nie zgłoszenia. | 2.3, 4.5 |
| typ bariery | nazwa z klasyfikacji, np. „niesprawna winda” | wszystkie | Nazwy są potoczne. Wyjątki są w 3 wierszach niżej. | 2.3, 4.2 |
| typ „toaleta niedostępna w praktyce” (TB-20) | „toaleta zamknięta, zastawiona lub trudna do dojścia” | Gość, Odwiedzający | Słowo „niedostępne” zostaje dla wejścia. | 2.3 |
| typ „brak planu tyflograficznego” (TB-22) | „brak planu dotykowego lub głosowego” | Gość, Odwiedzający | „Tyflograficzny” to słowo specjalistów. | 2.3, 5.1 |
| typ „niedostępne miejsce obsługi” (TB-28) | „brak obniżonej lady lub miejsca dla wózka” | Gość, Odwiedzający | Słowo „niedostępne” zostaje dla wejścia. | 2.3 |
| uciążliwość 1 „utrudnienie” | „Utrudnienie” | wszystkie | bez zmian | 2.3, 4.2 |
| uciążliwość 2 „poważne utrudnienie” | „Tylko z pomocą” | wszystkie | Dosłownie z kryterium stopnia 2. Brzmi jak warunek, a nie jak wezwanie pomocy albo przycisk „Pomoc”. Słowo „poważne” każdy rozumie inaczej. | 2.4, 4.2 |
| uciążliwość 3 „blokada” | „Blokada” | wszystkie | bez zmian; krótkie i jednoznaczne | 4.2 |
| przełącznik pięter | „Piętro:” i etykiety z danych PWr | wszystkie | Bez słowa „przełącznik”. | 6.3 |
| plan piętra (V1) i opis pięter (V2) | grupa „Piętra”, przy piętrze „Pokaż na planie” | wszystkie | Plan jest na mapie, a karta opisuje piętra słowami (decyzja 44). | 6.3 |
| źródło planu i wejść (NFR-40) | „Źródło: Politechnika Wrocławska” | wszystkie | na dole karty V2, pod planem C1 i w legendzie pod „ⓘ” na V1 (bez napisu na samej mapie V1) | 2.2 |
| budynek podstawowy (napis na V2, C1 i C2) | „Nie mamy planu pięter tego budynku.” | wszystkie | Słowo „niedostępny” zostaje dla wejścia. Ten sam napis na każdym ekranie, na którym brakuje planu (BR-G1). | 6.3 |
| czynność główna karty budynku (US3) | „Pokaż wejście na mapie”; dawniej „Sprawdź, którędy wejść” do ekranu V3 | wszystkie | Odpowiedź o wejściu stoi już na karcie, więc przycisk nie obiecuje odpowiedzi, tylko mówi, co się pokaże: wejście na mapie z jego opisem. Dawna nazwa zastąpiła roboczą, która brzmiała jak rezerwacja terminu; wraz z ekranem V3 zniknął też nagłówek „Którędy wejść do C-13”. | 2.1, 2.2, 4.1 |
| zgłoszenie szybkie (nagłówek V4) | „Zgłoś barierę” | Odwiedzający | Ten sam napis co na pasku. | 4.6 |
| zgłoszenie (rzeczownik w komunikatach) | „zdjęcie bariery”, „bariera” | Gość, Odwiedzający | Osoba robi zdjęcie i to widzi. Plan fazy B zakazuje tu słowa „zgłoszenie”. | 3.4, 4.6 |
| „Krok 1 z 3” | „Krok 1 z 3” | Odwiedzający | bez zmian | 4.8 |
| przypomnienie o wizerunku | „Nie fotografuj twarzy ani tablic rejestracyjnych.” | Odwiedzający, Zbierający | bez zmian | 3.4 |
| komunikat ostrzegawczy (V4, krok 1) | „Ważne” nad przypomnieniem o wizerunku, pod nim „Zdjęcie zobaczą inni użytkownicy.” | Odwiedzający, Zbierający | Słowo i koło ze znakiem „!” mówią, że to ważne, bez samego koloru, a drugie zdanie mówi, dlaczego (decyzja 54). | 3.4 |
| „Zrób zdjęcie” | „Zrób zdjęcie” | Odwiedzający, Zbierający | bez zmian | 3.4 |
| „Zrób ponownie” | „Zrób nowe zdjęcie” | Odwiedzający, Zbierający | Mówi, że nowe zdjęcie zastąpi stare. | 3.4 |
| grupa barier (pytanie w kroku 2) | „Czego dotyczy bariera?” | Odwiedzający | Pytanie zamiast słowa „grupa”. | 4.5 |
| grupa „wejście i drzwi” | „Wejście i drzwi” | Odwiedzający | bez zmian | 2.3, 4.2 |
| grupa „komunikacja pionowa” | „Schody i windy” | Odwiedzający | „Komunikacja” kojarzy się z autobusem. | 2.3, 4.2 |
| grupa „komunikacja pozioma” | „Przejścia i chodniki” | Odwiedzający | Nazywa miejsca, w których są progi i krawężniki. | 2.3, 4.2 |
| grupa „toalety” | „Toalety” | Odwiedzający | bez zmian | 2.3 |
| grupa „orientacja i informacja” | „Napisy i oznaczenia” | Odwiedzający | „Orientacja” to słowo z przepisów. | 2.3, 5.1 |
| grupa „inne” | „Coś innego” | Odwiedzający | Brzmi jak odpowiedź na pytanie z kroku 2. | 4.5 |
| piętro (pytanie w kroku 2, US4.5) | „Na którym piętrze?” | Odwiedzający | Pytanie zamiast samego słowa „piętro”. | 4.5 |
| puste piętro (odpowiedź w kroku 2) | „Nie wiem” | Odwiedzający | Odpowiedź na pytanie z ekranu; nie zmusza do zgadywania. | 4.5 |
| piętro w budynku podstawowym (krok 2 i 3) | „Piwnica”, „Parter”, „1 piętro” … „10 piętro” | Odwiedzający | Osoba starsza nie liczy pięter od zera. Ta sama postać co etykiety z danych PWr w budynku szczegółowym, więc piętro brzmi tak samo na każdym ekranie. | 4.5 |
| bieżąca pozycja (krok 3) | „Dołączymy miejsce, w którym teraz stoisz.”; przy wybranym wejściu zamiast tego „Wejście: »nazwa wejścia«”, a przy miejscu z mapy „Dołączymy miejsce wskazane na mapie.” | Odwiedzający | Miejscem jest wtedy wejście, więc zdanie o staniu byłoby nieprawdą. | 3.4 |
| „Wyślij” | „Wyślij” | Odwiedzający | bez zmian | 3.4 |
| „Anuluj zgłoszenie” | „Zrezygnuj” | Odwiedzający | Bez rzeczownika „zgłoszenie”. | 4.8 |
| zgoda na lokalizację | „Pozwól na lokalizację”, „Pozwól na dokładną lokalizację” | Odwiedzający, Zbierający | Słowo „lokalizacja” widać w prośbie systemu i w ustawieniach telefonu (hipoteza, do sprawdzenia na telefonie testowym). | 3.2, 3.3 |
| „Otwórz ustawienia” | „Otwórz ustawienia” | Odwiedzający, Zbierający | bez zmian | 3.3 |
| instrukcja V5 (nagłówek) | „Jak korzystać z aplikacji” | wszystkie | Mówi, czego dotyczy pomoc. | 4.7 |
| objaśnienie „Dostępne” (V5) | zdanie z katalogu komunikatów (V5, zdanie o wejściu) | wszystkie | PE-1 szuka „wejścia bez schodów”, a samo „Dostępne” można odczytać jako „otwarte”. Zdanie objaśnia słowo raz, bez zmiany napisu (PW-15). | 4.1, 4.2, część 5 |
| „Dalej”, „Zacznij” | „Dalej”, „Zacznij” | wszystkie | bez zmian | 4.7 |
| „Pomiń” | „Pomiń instrukcję” | wszystkie | Samo „Pomiń” nie mówi, co się pominie. | 4.7 |

## Napisy logowania i konta (hipoteza, do potwierdzenia w wywiadach)

| Pojęcie w dokumentacji | Napis w aplikacji | Dla kogo (rola) | Dlaczego tak | Do sprawdzenia w wywiadzie (nr pytania) |
| --- | --- | --- | --- | --- |
| prośba o logowanie (nagłówek L1) | „Konto” | Gość | Ta sama nazwa co na pasku dolnym. | 4.7 |
| logowanie przez Usługę logowania | „Zaloguj się” | Gość | bez zmian | 4.7, 4.8 |
| rejestracja | „Załóż konto” | Gość | bez zmian | 4.8 |
| rezygnacja z logowania | „Nie teraz” | Gość | bez zmian; nie brzmi jak błąd | 4.8 |
| nagłówek L2 | „Konto” albo „Konto i praca” | Odwiedzający; role pracownicze | Nagłówek powtarza napis z paska. | 6.3 |
| rola, lista ról | „Twoje role: Odwiedzający, Zbierający, Koordynator” | wszystkie zalogowane | bez zmian | 10.1 |
| „Twoje czynności” | „Twoja praca” | role pracownicze | „Czynności” brzmi urzędowo. Napis pasuje do „Konto i praca”. | 10.1 |
| klauzula informacyjna | „Informacja o danych osobowych” | wszystkie zalogowane | bez zmian | 6.3 |
| administrator danych w klauzuli | „Politechnika Wrocławska nie jest administratorem Twoich danych.” | wszystkie zalogowane | Nazwę PWr osoba widzi w aplikacji, więc zdanie usuwa wątpliwość, kto odpowiada za dane. Tekst niesprawdzony prawnie (decyzja 53). | 6.3 |
| kontakt w klauzuli | „Kontakt z zespołem:”, a po nim odnośnik „repozytorium projektu na GitHub” | wszystkie zalogowane | Bez słowa „zgłoszenia”, którego Gość i Odwiedzający nie widzą (PW-5, decyzja 53). | 6.3 |
| wycofanie zgody | „Wycofaj zgodę”; w potwierdzeniu „Zostaw zgodę” zamiast „Anuluj” | wszystkie zalogowane | Oba przyciski mówią o skutku, więc „Anuluj” nie myli. | 6.3 |
| „Wyloguj” | „Wyloguj się” | wszystkie zalogowane | Ta sama forma co „Zaloguj się”. | 6.3 |

## Napisy dla ról zespołu (hipoteza, do potwierdzenia w wywiadach)

Role zespołu pracują z aplikacją często i mają wysokie umiejętności cyfrowe (PE-2, PE-3, hipoteza). Zostają przy pojęciach dokumentacji, jeśli są krótkie. Zmieniamy tylko napisy niejasne albo bez czasownika.

| Pojęcie w dokumentacji | Napis w aplikacji | Dla kogo (rola) | Dlaczego tak | Do sprawdzenia w wywiadzie (nr pytania) |
| --- | --- | --- | --- | --- |
| pomiar precyzyjny („Nowe zgłoszenie z pomiarem”, „Nowe zgłoszenie”) | „Zmierz i zgłoś barierę” | Zbierający | Czasownik i ten sam napis w L2 i C3. Różni się od „Zgłoś barierę” Odwiedzającego. | 10.2 |
| nagłówek C1 | „Zmierz i zgłoś barierę” | Zbierający | Ten sam napis co przycisk w L2 i C3, który otwiera C1 (decyzja 93). | 10.2 |
| nagłówek C2 | „Opisz barierę”; przy poprawianiu i zmianie zgłoszenia przyjętego „Popraw zgłoszenie” | Zbierający | Nagłówek mówi, co się robi; przy poprawianiu powtarza napis przycisku z C3 i V2 (decyzja 93). | 10.2 |
| uśrednianie pozycji | „Pomiar: zostało 12 s” | Zbierający | Bez słowa „uśrednianie”. | 10.2 |
| dokładność pozycji | „Dokładność: 0,8 m (szacunek)” | Zbierający | bez zmian | 10.2 |
| liczba satelitów GNSS | „Satelity: GPS 7, Galileo 5, GLONASS 4” | Zbierający | Nazwy systemów zamiast skrótu „GNSS”, każdy system osobno (US6.1). | 10.2 |
| mapa nieba | „Mapa nieba” | Zbierający | bez zmian | 10.2 |
| koniec uśredniania (C1) | „Pomiar zakończony” | Zbierający | Mówi, że można przejść dalej (US6.1). | 10.2 |
| podpowiedź budynku | „Czy to budynek C-13?” i „Potwierdź”, „Wybierz inny”, „Poza budynkiem” | Zbierający | Pytanie zamiast słowa „podpowiedź”. | 10.2 |
| lista budynków po „Wybierz inny” (C1) | „Wybierz budynek”, „Najbliżej punktu, od najbliższego:”, przyciski „Budynek A-1” | Zbierający | Ten sam zapis budynku co na liście V1. | 10.2 |
| korekta ręczna | „Korekta ręczna” | Zbierający, Weryfikator | bez zmian | 10.2 |
| przełącznik „Plan piętra / Mapa” (C1, budynek szczegółowy) | „Plan piętra”, „Mapa” | Zbierający | Przełącznik zmienia widok wewnątrz treści. Jedna powierzchnia i jeden zestaw przycisków skracają ekran. Na V1 i R1 jest zamiast niego przycisk „Pokaż listę” albo „Pokaż mapę”. | 10.2 |
| ustawienie punktu (C1) | „Przesuń mapę, aby punkt stał na miejscu bariery.” | Zbierający | Punkt stoi na środku, a przesuwa się mapę tymi samymi strzałkami co na V1 i R1 (decyzja 93). Odpowiednik przeciągania punktu (NFR-53). | 10.2 |
| nagłówki sekcji C1 i C2 | „Miejsce bariery”, „Piętro”, „Zdjęcie”, „Opis” | Zbierający | Krótki rzeczownik nad grupą pól. | 10.2 |
| „Zmień miejsce”, „Powtórz pomiar”, „Dalej”, „Zapisz” | bez zmian | Zbierający | Czasowniki są już krótkie. | 10.2 |
| typ bariery (C2) | „Typ bariery” | Zbierający, Weryfikator | bez zmian | 10.2 |
| uciążliwość (C2, R2) | „Uciążliwość” i wartości „Utrudnienie”, „Tylko z pomocą”, „Blokada” z opisem | Zbierający, Weryfikator | Te same wartości, które widzi Odwiedzający. | 10.2, 10.5 |
| wskazówka nad uciążliwością (C2) | „Oceń dla osoby, dla której bariera jest najtrudniejsza.” | Zbierający | Opisy wartości mówią „Osoba”, a skala dotyczy osoby, dla której bariera jest najtrudniejsza, a nie samego Zbierającego. | 10.2, 10.5 |
| opis „Utrudnienie” (C2) | „Osoba pokona ją sama, ale z dodatkowym wysiłkiem lub ryzykiem.” | Zbierający | Skrócone kryterium stopnia 1 ze skali uciążliwości. | 10.2, 10.5 |
| opis „Tylko z pomocą” (C2) | „Osoba pokona ją tylko z pomocą innej osoby albo urządzenia obsługiwanego przez pracownika.” | Zbierający | Skrócone kryterium stopnia 2. | 10.2, 10.5 |
| opis „Blokada” (C2) | „Osoba nie pokona jej wcale albo tylko wtedy, gdy ktoś ją przeniesie.” | Zbierający | Skrócone kryterium stopnia 3. | 10.2, 10.5 |
| opis przy TB-29 (C2) | „Obowiązkowy przy typie »inna bariera«.” | Zbierający | Mówi przed zapisem, kiedy pole jest wymagane (US7.3). | 10.2 |
| „półpiętro” | „Półpiętro” | Zbierający | bez zmian | 10.2 |
| budynek, piętro i data w pozycji listy (C3, C4, C7, R2) | „C-13, 2 piętro, 12.11.2026”; w R2 „Budynek C-13, 2 piętro”; przy zmianie oznaczenia wejścia „A-1, Wejście główne” | Zbierający, Weryfikator | Ten sam wzór co „Piętro:” na karcie budynku. | 10.3 |
| piętro wpisywane ręcznie (C2, budynek podstawowy) | „Wpisz numer piętra, 0 to parter.” | Zbierający | Mówi, jak liczyć piętra, bo bez planu nie ma etykiet (BR-G1). | 10.2 |
| status „lokalne” | „W telefonie” | Zbierający | Odpowiada na pytanie PE-2, czy zgłoszenie dotarło. | 10.3 |
| status „Nie wysłano” | „Nie wysłano” | Zbierający | Mówi wprost, że zgłoszenie nie dotarło, i różni się od „W telefonie”, które czeka samo (US9.5, BR-26). | 10.3 |
| statusy „wysłane”, „w weryfikacji”, „przyjęte”, „odrzucone”, „archiwalne” | „Wysłane”, „W weryfikacji”, „Przyjęte”, „Odrzucone”, „Archiwalne” | Zbierający | Krótkie pojęcia dokumentacji. | 10.3, 10.5 |
| znak „zmiana czeka na wysłanie” | „Zmiana czeka na wysłanie” | Zbierający | bez zmian | 10.3 |
| powód odrzucenia i rodzaj zmiany (C3) | „Powód odrzucenia:”, „Zmiana oznaczenia wejścia” | Zbierający | Te same słowa co pole „Powód odrzucenia” w R2 i nagłówek C6. | 10.3 |
| konflikt wersji („wybierz wersję”) | „Dwie wersje: wybierz jedną” | Zbierający | Mówi, co się stało i co zrobić. | 10.4 |
| pole różniące się w konflikcie | „Różni się: [pole]”, np. „Różni się: uciążliwość”, nad obiema wersjami; przy kilku polach „Różnią się: [pole], [pole]” | Zbierający | Mówi, które pole się różni, tym samym wzorem co „Zmienione: uciążliwość” na R2; różnicę widać bez koloru (NFR-21). | 10.4 |
| wersje w konflikcie (C4) | nagłówki „Moja wersja”, „Wersja z serwera” | Zbierający | Te same słowa co w przyciskach wyboru wersji. | 10.4 |
| podział kolejki (C4) | „2 zgłoszenia i 1 znacznik piętra” | Zbierający | Mówi, co dokładnie czeka na wysłanie. | 10.3 |
| „Wyślij ponownie do bieżącego zgłoszenia” | „Wyślij ponownie”, a nad przyciskiem zdanie z katalogu komunikatów (C3, nieaktualne) | Zbierający | Krótki napis mieści się na przycisku w jednym wierszu. Zdanie nad nim mówi, że zmiana trafi do aktualnej wersji, a nie do tego samego zgłoszenia. | 10.4 |
| synchronizacja (nagłówek C4, „Synchronizuj teraz”) | „Synchronizacja”, „Synchronizuj teraz” | Zbierający | Krótkie pojęcie dokumentacji. | 10.3 |
| „Czeka na wysłanie: 3” | bez zmian | Zbierający | — | 10.3 |
| „Zostaw moją wersję”, „Weź wersję z serwera” | bez zmian; pod nimi skutek według katalogu komunikatów (C4, konflikt) | Zbierający | Skutek widać przed decyzją (recenzja B3, Nielsen 5). | 10.4 |
| „Zdecyduję później” | bez zmian | Zbierający | — | 10.4 |
| piętro obejrzane (przycisk „Piętra obejrzane” na V2) | „Oznacz obejrzane piętra” | Zbierający | Czasownik na przycisku. | 10.7 |
| nagłówek C5 | „Obejrzane piętra” | Zbierający, Koordynator | bez zmian treści | 10.7 |
| znacznik „obejrzane” / „nieobejrzane” | „Obejrzane”, „Nieobejrzane” | Zbierający, Koordynator | bez zmian | 10.7 |
| wiersz budynku podstawowego (C5) | „Cały budynek” | Zbierający, Koordynator | bez zmian | 10.7 |
| wiersz piętra (C5) | „Piętro: [etykieta]” z etykietą z danych PWr | Zbierający, Koordynator | Ten sam wzór co „Piętro:” na karcie budynku. | 10.7 |
| znacznik w telefonie (C5) | „Czeka na wysłanie” | Zbierający | Te same słowa co „Czeka na wysłanie: 3” na C3. | 10.3 |
| budynek podstawowy w K1 | „Obejrzany”, „Nieobejrzany” | Koordynator | Forma dla budynku; ikona jak przy znaczniku. | 10.7 |
| „Twój znacznik”, „znacznik innej osoby” | „Twój znacznik”, „Znacznik innej osoby”; u Koordynatora „Znacznik: Zbierający, Autor 14” | Zbierający, Koordynator | Koordynator nie stawia znaczników, więc widzi rolę i pseudonim autora jak w R2 (BR-5). | 10.4 |
| „Oznacz jako obejrzane” | bez zmian | Zbierający | — | 10.7 |
| „Cofnij” (Zbierający) i „Cofnij znacznik” (Koordynator) | „Cofnij znacznik” dla obu ról | Zbierający, Koordynator | Ta sama czynność ma ten sam napis. | 10.7 |
| zmiana oznaczenia wejścia („Zmień oznaczenie”) | przycisk „Zmień oznaczenie”, nagłówek C6 „Zmień oznaczenie wejścia” | Zbierający | Przycisk stoi przy wejściu, więc słowo „wejścia” jest zbędne. | 10.1 |
| przyciski wyboru w C6 | „Dostępne”, „Niedostępne” | Zbierający | Te same słowa co na karcie budynku. | 10.1 |
| nagłówki sekcji C6 i C7 | „Nowe oznaczenie”, „Zdjęcie wejścia”, „Nowe zdjęcie miejsca” | Zbierający | Słowo „nowe” odróżnia to, co Zbierający dodaje, od obecnych danych nad sekcją. | 10.1 |
| bariera usunięta („Bariery już nie ma”) | przycisk i nagłówek C7 „Zgłoś, że bariery nie ma”; rodzaj na C3 „Bariery już nie ma” | Zbierający | Czasownik na przycisku, opis stanu na liście. | 10.1 |
| „Popraw zgłoszenie”, „Wyślij do sprawdzenia” | bez zmian | Zbierający | „Sprawdzenie” zamiast „weryfikacji”, jak w R1. | 10.5 |
| kolejka weryfikacji (R1) | przycisk i nagłówek „Zgłoszenia do sprawdzenia” | Weryfikator | Nagłówek powtarza napis przycisku z L2. | 10.5 |
| „Wzięte przeze mnie”, „Weź do sprawdzenia” | bez zmian | Weryfikator | — | 10.5 |
| otwarcie pozycji listy (R1 „Wzięte przeze mnie”, K1 budynek, C3 zgłoszenie do poprawy) | „Otwórz” z ikoną `chevron-right` | Weryfikator, Koordynator, Zbierający | Ramka bez znaku nie wygląda na coś, co da się dotknąć (recenzja B5, Nielsen 6). | 10.5, 10.7 |
| przycisk „Pokaż mapę” / „Pokaż listę” (R1) | „Pokaż mapę”, „Pokaż listę” | Weryfikator | Ten sam przycisk tekstowy co na V1. Zmienia widok tylko sekcji „Do sprawdzenia”; domyślny widok to lista. | 10.5 |
| nagłówek R2 | „Sprawdzenie zgłoszenia” | Weryfikator | bez zmian | 10.5 |
| podobne zgłoszenie | „Podobne zgłoszenia do 10 m” | Weryfikator | Krócej niż „w promieniu 10 m”. | 10.4 |
| duplikat, „nieaktualne” | „Duplikat”, „Nieaktualne”; przy zmianie oznaczenia wejścia bez „Duplikat” | Weryfikator | bez zmian; duplikat to zgłoszenie tej samej bariery, a zmiana oznaczenia wejścia nie opisuje bariery (BR-24) | 10.4 |
| własny powód odrzucenia (R2) | opcja „Inny powód”, pole „Opisz powód dla autora” | Weryfikator | Etykieta mówi, co wpisać i dla kogo (recenzja B5). | 10.5 |
| status poprzedniego zgłoszenia (R2, „bariera usunięta”) | „Poprzednie zgłoszenie:” i status, np. „Archiwalne” | Weryfikator | Bez statusu nie widać, że zmiana jest nieaktualna (BR-23). | 10.5 |
| oznaczenie wejścia od wysłania zmiany (R2) | „Bez zmian od wysłania” z ikoną `link-intact`, „Zmienione po wysłaniu” z ikoną `link-broken` | Weryfikator | Mówi, czy zmiana dotyczy obecnego oznaczenia (BR-24). | 10.5 |
| zmienione pola nowej wersji (R2) | „Zmienione: uciążliwość” | Weryfikator | Weryfikator nie szuka różnicy sam (BR-3). | 10.5 |
| „Przyjmij”, „Odrzuć”, powód odrzucenia | „Przyjmij”, „Odrzuć”, pole „Powód odrzucenia” | Weryfikator | bez zmian | 10.5 |
| zasłonięcie twarzy albo tablicy | „Zasłoń twarz lub tablicę” | Weryfikator | Czasownik na przycisku. | 10.5 |
| pseudonim autora | „Autor: Zbierający, Autor [nr]”; przy zgłoszeniu szybkim „Autor: Odwiedzający, Autor [nr]” | Weryfikator | Rola i pseudonim bez danych osobowych (BR-5). Numer pseudonimu jest zastępnikiem, bo nadaje go system. | 10.5 |
| rodzaj zgłoszenia (R1, R2) | „Zgłoszenie z pomiaru”, „Zgłoszenie szybkie”, „Bariery już nie ma”, „Zmiana oznaczenia wejścia” | Weryfikator | Rodzaj mówi, czy typ i uciążliwość trzeba ustalić (BR-14, BR-15). Dwa ostatnie napisy są te same co na C3. | 10.5 |
| data wysłania w kolejce (R1) | „Wysłane 12.11.2026” | Weryfikator | To samo słowo co status „Wysłane” u Zbierającego. | 10.5 |
| etykiety danych zgłoszenia (R2) | „Czego dotyczy:”, „Miejsce:”, „Obecne oznaczenie:”, „Wybrane oznaczenie:”, „Wcześniejsze zgłoszenie:” | Weryfikator | Krótka etykieta przed wartością z danych. „Czego dotyczy” powtarza pytanie z kroku 2 V4. | 10.5 |
| podobne zgłoszenie: odległość i piętro (R2) | „5 m, 2 piętro”; przy wyborze duplikatu „schody przy wejściu, 2 m”, „próg, 5 m” | Weryfikator | Odległość tekstem, a nie tylko punktem na mapie (NFR-19). | 10.4 |
| postęp inwentaryzacji | „Postęp inwentaryzacji” | Koordynator | bez zmian | 10.7 |
| postęp budynku | „4 z 5 pięter, 80%” | Koordynator | bez zmian | 10.7 |
| liczby zgłoszeń w K1 | „Czeka na sprawdzenie: 3”, „Przyjęte: 4” | Koordynator | bez zmian; liczby jak w scenariuszu `@US11.1` | 10.7 |
| źródło „obchód” w K1 | „Wejścia sprawdzone na miejscu: 1 z 6” | Koordynator | Te same słowa co przy wejściu na karcie budynku. | 10.7 |
| „Odśwież” | „Odśwież” i „Stan z 12.11.2026, 10:42” | Koordynator | Data i godzina odczytu (recenzja B3, Nielsen 1; US11.2). | 10.7 |
| zaproszenie | przycisk i nagłówek K2 „Zaproś osobę”, przycisk „Wyślij zaproszenie” | Koordynator | Nagłówek powtarza napis przycisku z L2. | 10.4 |
| pola K2 | „Adres e-mail”, „Rola” | Koordynator | bez zmian | 10.4 |
| eksport | przycisk i nagłówek K3 „Pobierz eksport”, przycisk „Pobierz plik” | Koordynator | Krótkie pojęcie dokumentacji. | 10.6 |
| wybór formatu eksportu (K3) | „Format pliku” | Koordynator | bez zmian; nagłówek nad dwoma formatami | 10.6 |
| formaty eksportu | „GeoJSON (WGS84)”, „CSV (PUWG 1992, EPSG:2180)” | Koordynator | Format i kod EPSG pozwalają otworzyć plik w QGIS bez zgadywania układu. | 10.6 |

## Katalog komunikatów (hipoteza, do potwierdzenia w wywiadach)

Każdy komunikat stanu z [wymagań do ekranów](wymagania-ekranow.md) w ostatecznym brzmieniu. Kolumna „Zmiana” odsyła do propozycji PW, gdy treść różni się od wymagań.

Komunikaty sprawdzimy w drugiej rozmowie (pytanie 6.3) i w prototypie papierowym, a przy komunikatach o zaufaniu słuchamy słów z pytań 4.3 i 4.4.

### Wszystkie ekrany

| Ekran i stan | Komunikat | Przyciski | Zmiana |
| --- | --- | --- | --- |
| każdy ekran, brak sieci | jedna linia „Bez internetu · dane z 12.11.2026” | — | PW-4; decyzja 54 |
| ekrany R1, R2, K1–K3, brak sieci | „Ta czynność wymaga internetu. Połącz się z internetem i spróbuj ponownie.” | „Spróbuj ponownie” | — |
| ekrany R1, R2, K1–K3, błąd serwera | „Serwer chwilowo nie odpowiada. Spróbuj ponownie za kilka minut.” | „Spróbuj ponownie” | PW-10 |
| ekrany R1, R2, K1–K3, brak uprawnień | „Nie masz już uprawnień do tej czynności. Jeśli to pomyłka, poproś Koordynatora o zaproszenie.” | „Wróć do mapy” | PW-10 |

### Gość i Odwiedzający

| Ekran i stan | Komunikat | Przyciski | Zmiana |
| --- | --- | --- | --- |
| V1, ładowanie | „Wczytujemy mapę kampusu…” | — | PW-9 |
| V1, brak wyniku | „Nie znaleźliśmy budynku »X«. Sprawdź zapis, np. C-13, albo wybierz budynek z listy.” | „Pokaż listę” | PW-9 |
| V1, brak sieci przy pierwszym otwarciu | bez komunikatu: jedna linia „Bez internetu” bez daty nad mapą z konturami i wejściami | — | PW-4; decyzja 84 |
| V1, brak mapy ulic | „Mapa ulic chwilowo się nie wczytuje. Budynki i bariery nadal możesz oglądać.” | — | — |
| V1, brak sali | „Nie znaleźliśmy sali »X« w budynku A-1. Sprawdź numer albo otwórz opis budynku.” | wiersz „Budynek A-1” | decyzja 44 |
| V1, sam numer sali | „Dopisz budynek do numeru sali. Na przykład: A-1 329.” | — | decyzja z 19.11.2026 |
| V1, sala bez drogi | „Nie znaleźliśmy w danych wejścia i windy, którymi dotrzesz do tej sali bez schodów.” | wiersz „Budynek A-1” | decyzja 48 |
| V1, arkusz wejścia z oznaczeniem „Brak danych” | „Nie mamy danych o dostępności tego wejścia.” | „Zgłoś barierę przy wejściu” | — |
| V2, ładowanie zdjęcia | „Wczytujemy zdjęcie…” | — | PW-9 |
| V2, brak barier | nagłówek „Brak zgłoszonych barier”, zdanie „Bariera pojawi się tutaj, gdy ktoś ją zgłosi i zostanie sprawdzona.” | „Zgłoś barierę” | PW-6; decyzja 48 |
| V2, brak wejść w danych | „Nie mamy jeszcze danych o wejściach do tego budynku.” | — | US3.1, US17.1; symbolu nie ma, bo podaje go nagłówek karty. Brak danych nie potwierdza niedostępności. |
| V2, brak planu (budynek podstawowy) | „Nie mamy planu pięter tego budynku.” | — | PW-6; lista barier stoi nad napisem (decyzja 54) |
| V2, plan jeszcze nieznany (bez danych z serwera) | „Plan pięter sprawdzimy, gdy telefon połączy się z internetem.” | — | PW-6; mówi, że plan nie jest jeszcze sprawdzony i kiedy będzie, zamiast twierdzić, że go nie ma |
| V2, zdjęcie bez internetu | „Zdjęcie zobaczysz po połączeniu z internetem.” | — | PW-6 |
| V2, budynku nie ma w telefonie | „Tego budynku nie ma jeszcze w telefonie. Połącz się z internetem, aby zobaczyć opis budynku.” | „Spróbuj ponownie” | PW-4 |
| V2, błąd zdjęcia | „Nie udało się wczytać zdjęcia. Spróbuj ponownie za chwilę.” | „Spróbuj ponownie” | PW-10 |
| V2, brak wejścia dostępnego | „Brak wejścia dostępnego”, pod nim „Żadne z 3 wejść nie jest dostępne.” | — | US3.1; liczba wejść z danych |
| V2, blokada przy jedynym wejściu dostępnym | „Brak wejścia dostępnego”, pod nim „Jedyne wejście dostępne ma blokadę.” | — | US3.1, BR-25; oznaczenie wejścia zostaje „Dostępne” |
| V4, krok 1 | „Ważne”, „Nie fotografuj twarzy ani tablic rejestracyjnych.”, „Zdjęcie zobaczą inni użytkownicy.” | „Zrób zdjęcie”, „Zrób nowe zdjęcie” | PW-8; decyzja 54 |
| V4, krok 3 | „Dołączymy miejsce, w którym teraz stoisz.” | „Wyślij” | — |
| V4, brak zgody na lokalizację | „Aby wysłać zdjęcie bariery, potrzebujemy jej miejsca. Sprawdzimy je tylko teraz i nie będziemy Cię śledzić.” | „Pozwól na lokalizację”, „Wróć do mapy” | PW-5 |
| V4, odmowa zgody | „Bez lokalizacji nie wyślesz zdjęcia bariery. Możesz ją włączyć w ustawieniach telefonu.” | „Otwórz ustawienia”, „Wróć do mapy” | PW-5 |
| V4, zgoda tylko przybliżona | „Telefon podaje tylko przybliżone miejsce, a to za mało, by wskazać barierę. Pozwól na dokładną lokalizację.” | „Pozwól na dokładną lokalizację”, „Wróć do mapy” | — |
| V4, lokalizacja wyłączona | „Lokalizacja w telefonie jest wyłączona. Włącz ją, aby wysłać zdjęcie bariery.” | „Otwórz ustawienia”, „Wróć do mapy” | PW-5 |
| V4, ustalanie miejsca | „Ustalamy, gdzie jesteś…” | „Wyślij” czeka | PW-9 |
| V4, brak pozycji | „Telefon nie ustalił, gdzie jesteś. Podejdź do okna albo wyjdź na zewnątrz i spróbuj ponownie.” | „Spróbuj ponownie”, „Zrezygnuj” | PW-5 |
| V4, potwierdzenie rezygnacji (po „Zrezygnuj” albo po „Wstecz” w kroku 1 ze zdjęciem) | „Zrezygnować ze zdjęcia?” „Jeśli zrezygnujesz, usuniemy zrobione zdjęcie i niczego nie wyślemy. Aby je zachować, wybierz »Wróć do zdjęcia«.” | „Tak, zrezygnuj”, „Wróć do zdjęcia” | nowy; recenzja B4, uwaga 17 |
| V4, potwierdzenie | „Dziękujemy. Sprawdzimy zdjęcie, a jeśli bariera się potwierdzi, pokażemy ją na mapie.” | „Wróć do mapy” | PW-5 |
| V4, potwierdzenie bez internetu | „Zapisaliśmy zdjęcie w telefonie. Wyślemy je sami, gdy wróci internet. Potem sprawdzimy zdjęcie, a jeśli bariera się potwierdzi, pokażemy ją na mapie.” | „Wróć do mapy” | PW-5 |
| V4, za mało miejsca | „W telefonie brakuje miejsca, więc nie zapisaliśmy zdjęcia bariery. Usuń niepotrzebne zdjęcia albo filmy i spróbuj ponownie.” | „Spróbuj ponownie” | PW-5 |
| V5, zdanie o koncie | „Aby zgłosić barierę, potrzebne jest konto. Możesz je założyć teraz w »Konto«.” | „Dalej”, „Pomiń instrukcję” | PW-5 |
| V5, zdanie o wejściu | „Napis »Dostępne« przy wejściu znaczy, że wejdziesz bez pokonywania stopni: z poziomu chodnika, pochylnią albo podnośnikiem.” | „Dalej”, „Pomiń instrukcję” | PW-15 |
| V5, tytuły kroków | „Znajdź budynek”, „Co znaczy »Dostępne«”, „Zgłoś barierę” | „Dalej”, „Pomiń instrukcję” | decyzja 89 |

### Logowanie i konto

| Ekran i stan | Komunikat | Przyciski | Zmiana |
| --- | --- | --- | --- |
| L1, zwykły z V4 | „Aby zgłosić barierę, potrzebne jest konto. Konto chroni mapę przed fałszywymi informacjami.” | „Zaloguj się”, „Załóż konto”, „Nie teraz” | PW-5 |
| L1, zwykły z „Konto” | „Zaloguj się, aby zgłaszać bariery i pracować w swojej roli. Konto chroni mapę przed fałszywymi informacjami.” | „Zaloguj się”, „Załóż konto”, „Nie teraz” | PW-5 |
| L1, wejście z V4 | „Po zalogowaniu od razu zrobisz zdjęcie. Całość to 3 krótkie kroki.” | jak wyżej | PW-5 |
| L1, brak sieci | „Logowanie wymaga internetu. Mapa i opisy budynków działają bez niego.” | „Wróć do mapy” | PW-4 |
| L1, błąd | „Logowanie się nie udało albo zostało przerwane. Sprawdź internet i spróbuj ponownie.” | „Spróbuj ponownie”, „Nie teraz” | — |
| strona logowania, blokada konta | „Konto jest chwilowo zablokowane po kilku błędnych hasłach. Spróbuj ponownie później.” | — | — |
| L2, potwierdzenie wycofania zgody | „Wylogujemy Cię i w ciągu miesiąca usuniemy Twoje dane osobowe. Wysłane zdjęcia barier zostaną, ale bez Twoich danych.” | „Wycofaj zgodę”, „Zostaw zgodę” | PW-5 |

### Zbierający

| Ekran i stan | Komunikat | Przyciski | Zmiana |
| --- | --- | --- | --- |
| C1, szukanie satelitów | „Szukamy satelitów. Na otwartej przestrzeni pomiar będzie dokładniejszy.” | „Powtórz pomiar” | PW-9 |
| C1, brak zgody na lokalizację | „Aby zapisać miejsce bariery, potrzebujemy lokalizacji. Sprawdzimy ją tylko teraz i nie będziemy Cię śledzić.” | „Pozwól na lokalizację” | — |
| C1, odmowa zgody | „Bez lokalizacji nie zapiszesz miejsca bariery. Możesz ją włączyć w ustawieniach telefonu.” | „Otwórz ustawienia” | — |
| C1, zgoda tylko przybliżona | „Telefon podaje tylko przybliżone miejsce, a to za mało, by wskazać barierę. Pozwól na dokładną lokalizację.” | „Pozwól na dokładną lokalizację” | — |
| C1, lokalizacja wyłączona | „Lokalizacja w telefonie jest wyłączona. Włącz ją, aby zapisać miejsce bariery.” | „Otwórz ustawienia” | — |
| C2, C6, C7, wyjście bez zapisu | „Wyjść bez zapisu? Wpisane pola nie zostaną zapisane.” | „Wyjdź bez zapisu”, „Wróć do formularza” | — |
| C2, zmiana zgłoszenia przyjętego | „Zapis utworzy nowe zgłoszenie, które znów sprawdzi Weryfikator.” | „Zapisz” | — |
| C2, błąd walidacji | „Brakuje typu bariery. Uzupełnij to pole, aby zapisać.” Ten sam wzór dla innych pól, np. „Brakuje opisu. Uzupełnij to pole, aby zapisać.” | — | PW-10 |
| C2, C6, C7, za mało miejsca | „Za mało miejsca w telefonie. Zwolnij miejsce i spróbuj ponownie.” | „Spróbuj ponownie” | — |
| C3, pusty | „Nie masz jeszcze zgłoszeń. Zmierz i zgłoś pierwszą barierę.” | „Zmierz i zgłoś barierę” | PW-12 |
| C3, ładowanie | „Sprawdzamy statusy…” | — | PW-9 |
| C3, błąd | „Nie udało się sprawdzić statusów, ale zgłoszenia są bezpieczne w telefonie. Spróbuj ponownie za chwilę.” | „Spróbuj ponownie” | PW-10 |
| C3, nieaktualne | „Ktoś już zmienił to zgłoszenie. Twoja zmiana trafi do jego aktualnej wersji.” Przy zmianie oznaczenia wejścia: „Oznaczenie tego wejścia już się zmieniło. Sprawdź je i wyślij swoją zmianę ponownie.” | „Wyślij ponownie” | PW-14 |
| C3, „Nie wysłano”, rola odebrana | „Nie masz już uprawnień do tej czynności. Jeśli to pomyłka, poproś Koordynatora o zaproszenie.” | „Otwórz” | US9.5, US14.1, PW-10 |
| C3, „Nie wysłano”, miejsce poza terenem PWr | „Miejsce zgłoszenia leży poza terenem PWr. Otwórz je i wybierz miejsce na terenie uczelni.” | „Otwórz” | US4.9, BR-G5, PW-10 |
| C3, „Nie wysłano”, serwer odrzucił treść albo zdjęcie | „Serwer nie przyjął zgłoszenia. Otwórz je, popraw i zapisz ponownie.” | „Otwórz” | US9.5, PW-10 |
| C3, „Nie wysłano”, zmieniane zgłoszenie nie jest już przyjęte | „Zgłoszenie, które zmieniasz, nie jest już przyjęte. Sprawdź jego obecną wersję.” | „Otwórz” | US9.5, BR-23, PW-10 |
| C3, nieaktualne po usunięciu bariery | „Bariery nie ma już na mapie. Jeśli nadal istnieje, zgłoś ją od nowa.” | „Zmierz i zgłoś barierę” | PW-12 |
| C4, pusty | „Wszystko wysłane. Ostatnia synchronizacja: 12.11.2026, 10:42.” | — | — |
| C4, wysyłanie | „Wysyłamy 2 z 5…” | — | PW-9 |
| C4, brak sieci | „Wyślemy wszystko sami, gdy internet wróci.” pod linią „Bez internetu” | — | decyzja 54 |
| C4, wygasłe zalogowanie | „Logowanie wygasło. Zaloguj się, a wyślemy zgłoszenia same.” | „Zaloguj się” | US9.4, PW-10 |
| pasek nad każdym ekranem poza C4, wygasłe zalogowanie | „Logowanie wygasło.” | „Zaloguj się” | US9.4, US14.4, PW-10 |
| C4, błąd serwera | „Serwer chwilowo nie odpowiada. Zgłoszenia czekają w telefonie i wyślą się później.” | — | — |
| C4, mało miejsca | „W telefonie zostało mniej niż 100 MB. Zwolnij miejsce, aby dalej robić zdjęcia.” | — | PW-10 |
| C4, konflikt | „Dwie wersje: wybierz jedną. Druga wersja zostanie usunięta.” Przy zgłoszeniu przyjętym drugie zdanie: „Przyjęte zgłoszenie zostanie, a Twoja wersja, jeśli ją wybierzesz, trafi do sprawdzenia jako nowe.” (UC11 3b) | „Zostaw moją wersję”, „Weź wersję z serwera”, „Zdecyduję później” | PW-12 |
| C5, potwierdzenie cofnięcia (Zbierający) | „Cofnąć znacznik: 2 piętro? Postęp budynku się zmniejszy.” | „Cofnij znacznik”, „Zostaw znacznik” | PW-12 |
| C5, potwierdzenie cofnięcia (Koordynator) | „Cofnąć znacznik: 2 piętro? Postęp budynku się zmniejszy, a znacznik postawi ponownie tylko Zbierający.” | „Cofnij znacznik”, „Zostaw znacznik” | PW-12 |
| C5, brak sieci | „Znacznik zapisany w telefonie. Wyślemy go, gdy wróci internet.” | — | — |
| C5, błąd zapisu | „Nie udało się zapisać znacznika w telefonie. Spróbuj ponownie, a jeśli to nie pomoże, zwolnij miejsce.” | „Spróbuj ponownie” | — |
| C6, wybór obecnej wartości | „Potwierdzasz obecne oznaczenie. Zmieni się data i źródło.” | — | — |
| C6, informacja | „Zmianę sprawdzi inna osoba. Do tego czasu karta budynku pokazuje obecne oznaczenie.” | „Wyślij do sprawdzenia” | — |
| C6, błąd walidacji | „Dodaj zdjęcie wejścia, aby wysłać zmianę.” albo „Wybierz: dostępne czy niedostępne.” | — | — |
| C6, brak sieci | „Zmiana zapisana w telefonie. Wyślemy ją, gdy wróci internet.” | — | — |
| C7, informacja | „Bariera zostanie na mapie, dopóki Weryfikator nie sprawdzi zgłoszenia.” | „Wyślij do sprawdzenia” | — |
| C7, błąd walidacji | „Dodaj zdjęcie miejsca, aby wysłać zgłoszenie.” | — | — |
| C7, brak sieci | „Zgłoszenie zapisane w telefonie. Wyślemy je, gdy wróci internet.” | — | — |

### Weryfikator i Koordynator

| Ekran i stan | Komunikat | Przyciski | Zmiana |
| --- | --- | --- | --- |
| R1, pusty | „Nie ma zgłoszeń do sprawdzenia. Zajrzyj tu później.” | — | PW-10 |
| R1, ładowanie | „Wczytujemy zgłoszenia…” | — | PW-9 |
| R1, zgłoszenie zajęte | „Ktoś inny wziął już to zgłoszenie. Wybierz inne.” | — | — |
| R1, własne zgłoszenie | „To Twoje zgłoszenie. Własne zgłoszenia sprawdza inny Weryfikator. Wybierz inne.” | — | PW-10 |
| R1, wzięcie za chwilę | „Nie udało się wziąć zgłoszenia. Serwer ma teraz dużo zapytań. Spróbuj ponownie za chwilę.” | — | PW-10 |
| R1, zdjęcia jeszcze nie dotarły | „Zdjęcia tego zgłoszenia jeszcze nie dotarły na serwer. Spróbuj później.” | — | — |
| R1, po decyzji na R2 | „Zgłoszenie przyjęte.” albo „Zgłoszenie odrzucone.” | — | — |
| R2, brak podobnych | „W promieniu 10 m nie ma podobnych zgłoszeń.” | — | — |
| R2, ładowanie zdjęcia | „Wczytujemy zdjęcie…” | — | PW-9 |
| R2, błąd przy przyjęciu | „Ustal typ bariery i uciążliwość, aby przyjąć zgłoszenie.” | — | — |
| R2, błąd przy odrzuceniu | „Podaj powód odrzucenia, aby autor wiedział, co poprawić.” | — | — |
| R2, nowa wersja | „Autor zmienił zgłoszenie. Sprawdź nową wersję przed decyzją.” | — | PW-10 |
| R2, zgłoszenie u innego Weryfikatora | „Zgłoszenie sprawdza już inny Weryfikator. Twoja decyzja nie została zapisana. Wróć do listy i wybierz inne zgłoszenie.” | — | BR-11, PW-10 |
| R2, decyzja nieprzyjęta | „Serwer nie przyjął decyzji. Sprawdź typ, uciążliwość i powód, a potem spróbuj ponownie.” | — | PW-10 |
| R2, brak sieci | „Decyzja wymaga internetu, a zgłoszenie czeka w »Wziętych przeze mnie«. Połącz się z internetem i podejmij decyzję ponownie.” | — | PW-10 |
| K1, ładowanie | „Wczytujemy postęp…” | — | PW-9 |
| K2, sukces | „Zaproszenie wysłane na podany adres.” | — | — |
| K2, konto istnieje | „To konto już istnieje. Dodaliśmy mu rolę Weryfikatora, dotychczasowe role zostają.” | — | — |
| K2, rola już jest | „Ta osoba ma już rolę Weryfikatora. Nic nie zmieniliśmy.” | — | — |
| K2, błąd walidacji | „Adres e-mail jest niepełny, np. brakuje znaku @. Popraw go i wyślij ponownie.” albo „Wybierz rolę.” | — | PW-10 |
| K3, ładowanie | „Przygotowujemy plik…” | — | PW-9 |
| K3, pusty | „Nie ma jeszcze przyjętych barier. Pobrany plik będzie pusty.” | „Pobierz plik” | — |
| K3, sukces | „Plik zapisany w pobranych plikach.” | — | — |
| K3, sukces na Androidzie 8–9 | „Plik zapisany w wybranym miejscu.” | — | — |
| K3, informacja | „Plik zawiera tylko obecne, sprawdzone bariery, bez danych autorów.” | „Pobierz plik” | — |

## Metafory i ikony

### Metafory

Metafora to obraz albo pojęcie, które osoba zna spoza aplikacji. Może nią być ikona, ale też słowo, układ ekranu albo sposób działania. Ikony z tej tabeli opisuje dokładnie podsekcja „Ikony”.

| Metafora ze świata użytkownika | Element aplikacji | Forma | Dlaczego zrozumiała | Wymaganie |
| --- | --- | --- | --- | --- |
| papierowa mapa kampusu | ekran „Mapa kampusu” i pozycja „Mapa” na pasku dolnym | ikona i słowo | Każdy zna mapę miasta i mapy w telefonie. | US1 |
| tablica informacyjna przy wejściu do budynku | góra karty budynku: wejście, winda i toaleta | układ ekranu | Najważniejsze fakty są na górze, jak na tablicy przy drzwiach. | US2 |
| kartka od córki z adresem | kroki do sali: wejście, winda, piętro, sala | lista kroków | Osoba starsza dostaje adres na kartce od rodziny (wywiady). Aplikacja dopisuje do adresu drogę do sali. | US18.2 |
| plan piętra na ścianie korytarza | plan piętra z windami i toaletami, „Pokaż na planie” | układ ekranu | Plany pięter, np. plan ewakuacji, wiszą na korytarzach wielu budynków. | US16.1 |
| aparat fotograficzny | „Zgłoś barierę” | ikona i słowo | Zdjęcie to znana czynność i nie wymaga pisania. | US4.1 |
| ptaszek, krzyżyk i znak zapytania z listy kontrolnej | „Dostępne”, „Niedostępne”, „Brak danych” | ikona i słowo | Ptaszek znaczy „tak”, krzyżyk „nie”, a znak zapytania „nie wiadomo”. | US17.1, NFR-21 |
| znaki drogowe: trójkąt ostrzegawczy, dwie osoby, zakaz wjazdu | uciążliwość „Utrudnienie”, „Tylko z pomocą”, „Blokada” | ikona i słowo, na mapie także barwa | Znaki drogowe zna każdy kierowca i pieszy. Barwy na mapie są jak na znakach bezpieczeństwa: żółty i pomarańczowy to „uwaga”, czerwony to „zakaz”. | NFR-21 |
| pieczątka z datą przeglądu, jak na gaśnicy | „Sprawdzone 12.11.2026” przy wejściu i barierze | słowo i data | Data mówi, kiedy ktoś to sprawdził, więc wiadomo, czy można ufać (N2). | US2.2, US17.3 |
| strzałka „wróć” | „Wstecz” ze strzałką w lewo | ikona i słowo | Strzałkę osoba zna z telefonu, a słowo mówi, co się stanie. | NFR-15 |
| instrukcja krok po kroku | „Krok 1 z 3” w zgłoszeniu | słowo i numer | Osoba wie, ile jeszcze zostało. | US4 |
| pytanie do portiera | pytania zamiast pól: „Czego dotyczy bariera?”, „Na którym piętrze?” z odpowiedzią „Nie wiem” | sposób działania | W kłopocie rozmówcy pytają ludzi (wywiady). Aplikacja też pyta, jak człowiek. | US4 |
| punkt informacji ze znakiem zapytania | „Pomoc” na pasku dolnym | ikona i słowo | Znak zapytania znaczy „mam pytanie”. | US5 |
| spis w książce telefonicznej | „Lista budynków” zamiast mapy | układ ekranu | Lista pomaga osobie, której mapa sprawia kłopot, i czytnikowi TalkBack. | NFR-19 |
| droga listu poleconego | statusy zgłoszenia: „W telefonie”, „Wysłane”, „W weryfikacji”, „Przyjęte” | ikona i słowo | Osoba śledzi zgłoszenie jak przesyłkę: jest u mnie, poszło, ktoś je ogląda, przyjęte. | US8, NFR-21 |
| legenda papierowej mapy | arkusz „Legenda” spod „ⓘ”: objaśnienie znaków wejść i barier słowami | słowo | Legendę ma każda papierowa mapa i plan miasta. | US1.4 |

Ikonami jest 7 z 15 metafor (47%). Pozostałe to słowa, układ ekranu i sposób działania.

### Ikony

Pinezka na V1 znaczy „to, co wybrałeś”, i wskazuje punkt z otwartym arkuszem. Pod znakiem stoi jego nazwa, na przykład „Wejście”, „Schody przy wejściu” albo „Winda”.

TalkBack podaje wybór, na przykład „Zaznaczona winda: 2 piętro, budynek A-1”. Zasady zaznaczenia opisują [wymagania wspólne](wymagania-ekranow.md#zaznaczenie-na-mapie).

Ikony pochodzą z zestawu OpenIconic dostępnego w PlantUML Salt [3], [4]. Każda ikona stoi obok tekstu, a tekst niesie znaczenie sam. Wyjątkiem są przyciski na samej mapie i znak zgłoszenia do sprawdzenia: zamiast napisu mają nazwę dla TalkBack. Kolor nigdy nie jest jedynym nośnikiem znaczenia: na znakach mapy i w legendzie barwa powtarza kształt i słowo (NFR-21) [5].

Zatwierdzone makiety hi-fi rysują znaki oznaczenia wejścia i uciążliwości własnymi kształtami, tymi samymi na mapie i w treści. Wyjątkiem jest „Brak danych” na mapie V1: ten sam romb, ale mniejszy i pusty w środku. Tabela podaje je po słowie „hi-fi”.

| Element | Ikona (nazwa z OpenIconic) | Tekst obok | Metafora / dlaczego zrozumiała |
| --- | --- | --- | --- |
| pasek dolny: mapa | `map` | „Mapa” | plan w ramce ze znacznikiem miejsca, jak w aplikacjach map |
| pasek dolny: zgłoszenie | `camera-slr` | „Zgłoś barierę”; ta sama ikona przy „Zgłoś barierę przy wejściu” (V2, arkusz wejścia) i przy przyciskach zgłoszenia w arkuszach toalety, schodów i windy | zgłoszenie zaczyna się od zdjęcia (US4.1) |
| pasek dolny: pomoc | `question-mark` | „Pomoc” | znak zapytania, czyli „mam pytanie” |
| pasek dolny: konto | `person` | „Konto” albo „Konto i praca” | sylwetka, czyli „ja”; ta sama ikona dla obu napisów |
| wskaźnik braku sieci | `wifi` | „Bez internetu” | znak internetu znany z telefonu i kawiarni (hipoteza) |
| oznaczenie „dostępne” | `check`; hi-fi: koło z ptaszkiem, na mapie i w legendzie zielononiebieskie | „Dostępne” | ptaszek, czyli „tak, da się” |
| oznaczenie „niedostępne” | `x`; hi-fi: ośmiokąt z krzyżykiem, w kolorze tekstu | „Niedostępne” | krzyżyk, czyli „nie”; ośmiokąt jak znak „stop” |
| oznaczenie „brak danych” | `minus`; hi-fi: romb ze znakiem ?, na mapie V1 mniejszy i pusty w środku | „Brak danych” | znak zapytania, czyli „nie wiadomo”; inny niż ptaszek i krzyżyk, jak w [tokenach](tokeny.md) (US17.1) |
| uciążliwość 1 | `warning`; hi-fi: trójkąt z „!”, na mapie i w legendzie żółty | „Utrudnienie” | trójkąt jak drogowy znak ostrzegawczy: uważaj |
| uciążliwość 2 | `people`; hi-fi: tarcza z dwiema osobami, na mapie i w legendzie pomarańczowa | „Tylko z pomocą” | dwie osoby: przejdziesz z drugą osobą |
| uciążliwość 3 | `ban`; hi-fi: zaokrąglona tablica z jedną poziomą belką, na mapie i w legendzie ciemnoczerwona z białą belką | „Blokada” | znak zakazu wjazdu: tędy nie; pojedyncza belka zostaje czytelna także w małym znaku na mapie |
| status „lokalne” | `phone` | „W telefonie” | kształt telefonu: zgłoszenie jest tylko w nim |
| status „wysłane” | `data-transfer-upload` | „Wysłane” | strzałka w górę: poszło dalej |
| status „w weryfikacji” | `eye` | „W weryfikacji” | oko: ktoś teraz ogląda |
| status „przyjęte” | `circle-check` | „Przyjęte” | ptaszek w kole: decyzja na tak |
| status „odrzucone” | `circle-x` | „Odrzucone” | krzyżyk w kole: decyzja na nie |
| status „Nie wysłano” | `circle-alert`; hi-fi: brak obrazu | „Nie wysłano” | wykrzyknik w kole: wymaga Twojej uwagi, a nie decyzji Weryfikatora |
| status „archiwalne” | `box` | „Archiwalne” | pudło na stare dokumenty |
| znacznik „obejrzane” | `task` | „Obejrzane” | odhaczona pozycja na liście kontrolnej |
| otwarcie pozycji listy (R1, K1, C3) | `chevron-right` | „Otwórz” | strzałka w prawo: dalej, do szczegółów |
| wiersz budynku w arkuszach V1 | `home`, po napisie `chevron-right`; hi-fi: budynek z oknami z Material Icons („Apartment”) | „Budynek A-1” | budynek z oknami, czyli „otwórz kartę tego budynku”; strzałka w prawo jak przy „Otwórz”. W lo-fi `home` to najbliższy znak OpenIconic. Przy skali czcionki co najmniej 1,5 znak budynku znika jak inne ikony obok słowa, a strzałka zostaje |
| przycisk „Wstecz” | `arrow-left` | „Wstecz” | strzałka w lewo: powrót do poprzedniego miejsca |
| przesuwanie mapy (V1, C1, R1) | `caret-top`, `caret-bottom`, `caret-left`, `caret-right` | brak; nazwa dla TalkBack „Przesuń mapę w górę” i dalsze kierunki | grot pokazuje, w którą stronę przesunie się mapa; inny znak niż strzałka „Wstecz” |
| legenda i źródła mapy (V1, C1, R1) | `info` | brak; nazwa dla TalkBack „Legenda i źródła mapy” | litera „i” jak w punkcie informacji; słowo „Legenda” nie mieści się obok pełnego podpisu OpenStreetMap (NFR-37) |
| znak zgłoszenia do sprawdzenia na mapie (R1) | `document`; hi-fi: kartka z zagiętym rogiem i dwiema liniami, z ostrzem w dół | brak; nazwa dla TalkBack „Zgłoszenie do sprawdzenia: próg, budynek C-13”. Wybrany znak jest większy i ma podpis z typem albo grupą barier, np. „Próg” | kartka zgłoszenia, czyli dokument do przeczytania; inny kształt niż znaki barier, wejść i szukanej sali (NFR-21, decyzja 95) |
| oznaczenie wejścia bez zmian od wysłania zmiany (R2) | `link-intact` | „Bez zmian od wysłania” | całe ogniwo: zmiana dotyczy obecnego oznaczenia |
| oznaczenie wejścia zmienione po wysłaniu zmiany (R2) | `link-broken` | „Zmienione po wysłaniu” | przerwane ogniwo: zmiana dotyczy oznaczenia, którego już nie ma |

Zasady ikon. Ikona stoi tylko w przypadkach z tabel w tej sekcji, a pozostałe elementy są bez ikony:

| Zasada | Skutek |
| --- | --- |
| Jeden znak ma jedno znaczenie. | W makietach lo-fi `question-mark` oznacza tylko pomoc, dlatego „Brak danych” ma tam `minus`. W hi-fi „Brak danych” to romb ze znakiem zapytania: od „Pomocy” różni go kształt rombu, a poza mapą także słowo obok. Lupa stoi tylko w polu wyszukiwania. |
| Ikonę mają elementy, dla których wymaga jej NFR-21 albo wymagania wspólne, oraz pasek dolny. | Status, oznaczenie wejścia, uciążliwość, znacznik i wskaźnik sieci mają ikonę. Pasek dolny ma ikony, bo widać go na 5 ekranach i osoba uczy się ich raz. |
| Przy zwykłej czcionce ikona może stać obok słowa w odnośnikach, chipach, wierszach L2 i częściach arkusza wejścia. | Ikona pomaga rozpoznać czynność, ale znaczenie niesie słowo. „Zgłoś barierę przy wejściu” powtarza ikonę paska, bo zaczyna to samo zgłoszenie. Przy skali czcionki co najmniej 1,5 te ikony znikają ([reguła 11](wymagania-ekranow.md#duza-czcionka)). |
| Strzałki zostają przy każdej czcionce. | Strzałka „Wstecz” i strzałka w dół przy rozwijanych piętrach i wyjściach ewakuacyjnych. Strzałka w prawo przy „Otwórz” w R1, K1 i C3 odróżnia otwarcie pozycji od czynności na niej (recenzja B5). Ta sama stoi w wierszach L2 i w wierszu budynku w arkuszach V1. Ołówek przy „Popraw zgłoszenie” (V2, Zbierający) odróżnia poprawę od nowego zgłoszenia. |
| Na V1, C1 i R1 sterowanie mapą, na V1 też lupa, a na C1 i R1 wybrana pozycja przełącznika mają ikony przy każdej czcionce. | Strzałki przesuwania, „+”, „−” i „ⓘ” stoją na mapie jako jeden zestaw. Lupa oznacza pole wyszukiwania. Sam ptaszek bez koła pokazuje wybraną pozycję przełącznika i nie myli się ze znakiem „Dostępne”. Ikona przy „Pokaż listę” jest ozdobna i znika przy dużej czcionce. |
| Nawigacja wstecz i przesuwanie mapy mają strzałkę. | „Wstecz” to strzałka w lewo i słowo. Przyciski przesuwania mapy to same strzałki na mapie z nazwą dla TalkBack, bo słowa pod mapą zabierały jej miejsce. „Powiększ” i „Pomniejsz” to w hi-fi znaki „+” i „−” na mapie, też z nazwą dla TalkBack. Wzorzec znają aplikacje map, a przesuwanie nadal nie wymaga przeciągania (WCAG 2.5.7). |
| Pozostałe elementy są bez ikony. | 6 grup barier, przyciski czynności, „Zrób zdjęcie” i „Zrób nowe zdjęcie” (V4, C2, C6, C7; decyzja 94), „Nieobejrzane”. Słowo jest dla PE-1 jaśniejsze niż strzałka albo symbol [6]. |
| Grupy barier w V4 są bez ikon. | OpenIconic nie ma ikon toalety, drzwi ani chodnika, a ikona na siłę myli. US4.3 wymaga tylko dużych przycisków (PW-7). |

### Rodzina znaków mapy {#rodzina-znakow-mapy}

Znaki wejść, barier, planu piętra i uwagi na ścieżce tworzą jedną rodzinę. Kształt niesie znaczenie, barwa go powtarza, a słowo obok (w legendzie albo w arkuszu) mówi, co znak znaczy. Kształty zostają dzisiejsze. Osobnych piktogramów „drzwi ze stanem” nie ma: w skali mapy są nieczytelne.

Każdy znak ma tę samą geometrię: siatkę 24 × 24, obwódkę papieru (4,2) wokół kształtu i kontur tuszu (1,4). Obwódka sprawia, że znak czyta się na każdym podkładzie mapy, w motywie jasnym i ciemnym. Barwy mają co najmniej 3:1 do swojego symbolu w obu motywach, także po symulacji daltonizmu.

- Wejścia, bariery i plan piętra mają wspólną geometrię. Grubości linii i rozmiary w dp podają [tokeny](tokeny.md#wymiary) (sekcja `mapa.znaki` i sekcja `ikony`).
- „Brak danych” na mapie jest cichy: pusty romb ze znakiem zapytania, na mapie V1 mniejszy (20 dp) niż „Dostępne” i „Niedostępne” (28 dp).
- Zaznaczony punkt pokazuje pinezkę, czubkiem w punkcie, z podpisem. Pinezka jest jedynym znakiem zaznaczenia: sam znak punktu się nie zmienia. Zaznaczony obiekt powierzchniowy ma grubszy obrys.
- Przy skali czcionki 200% znak w tekście rośnie razem z napisem, a znaki mapy V1 nie zasłaniają obrysów (NFR-20).

![Porównanie wariantów rodziny znaków: motyw jasny, ciemny i czcionka 200%, z zaznaczoną propozycją](obrazy/rodzina-znakow-porownanie.png)

*Porównanie wariantów: zaznaczona propozycja to rodzina znaków mapy. Wariant z drzwiami ze stanem został odrzucony.*

### Udział ikon

Kurs „Projektowanie doświadczeń użytkownika” w etapie 4.2 pozwala, by najwyżej 50% metafor było ikonami [7]. Tabela metafor spełnia to wymaganie: ikonami jest 7 z 15 metafor.

Zespół ma też własny, ostrzejszy limit: najwyżej 50% elementów interfejsu z ikoną. Ten udział liczymy tylko na zatwierdzonych makietach hi-fi (decyzja 60). Teraz to 42 stany ekranów partii 1, a po partii 2 cały interfejs.

Element to miejsce, które osoba czyta albo dotyka osobno: nagłówek, akapit, pozycja listy lub legendy, przycisk, pole albo chip. Element z ikoną ma ikonę w sobie albo tuż obok, a karta budynku z kilkoma znakami to jeden element. Zdjęcie ani rysunek nie są ikoną.

Każdy stan liczymy osobno i w całości, także treść pod krawędzią okna, przy zwykłej czcionce. Elementy powtarzane liczymy w każdym stanie, więc pasek dolny daje 4 elementy z ikoną wszędzie, gdzie jest. Znaki i napisy na samej mapie (symbole budynków, znaki wejść i barier) to treść mapy i ich nie liczymy, a przyciski na mapie liczymy.

| Ekran | Stany hi-fi | Elementy | Z ikoną | Udział |
| --- | --- | --- | --- | --- |
| V1 Mapa kampusu | 11 | 301 | 143 | 48% |
| V2 Budynek | 9 | 231 | 147 | 64% |
| V3 Którędy wejść | 3 | 40 | 26 | 65% |
| V4 Zgłoś barierę | 11 | 86 | 14 | 16% |
| V5 Jak korzystać z aplikacji | 2 | 27 | 12 | 44% |
| L1 Konto (Gość) | 2 | 14 | 3 | 21% |
| L2 Konto albo Konto i praca | 4 | 64 | 32 | 50% |
| **Partia 1** | **42** | **763** | **377** | **49%** |

Partia 1 mieści się w limicie z małym zapasem. Lista budynków V1 to 72 elementy, z czego 10 z ikoną, a bez niej udział wynosi 53%. Gdy partia 2 w hi-fi przekroczy limit, najpierw znikną ikony obok słów, bo słowo niesie znaczenie samo.

Oznaczenie wejścia i wskaźnik sieci zawsze mają tekst i ikonę (NFR-21 i kryterium WCAG o użyciu koloru [5]). Tych ikon ani ikon paska dolnego nie usuwamy, żeby zmieścić się w limicie: wymaga ich NFR-21, a pasek wygląda tak samo na każdym ekranie.

## Nazwa wejścia do pracy zespołu {#nazwa-wejscia}

Recenzja wymagań do ekranów (uwaga 24, spór) wskazała, że cała praca Zbierającego, Weryfikatora i Koordynatora zaczyna się w „Konto”. Osoba szukająca „Moich zgłoszeń” nie skojarzy ich z kontem. Strukturę nawigacji ocenia osobno mapa nawigacji (zadanie B4), a ta sekcja wybiera tylko nazwę.

| Wariant | Za | Przeciw |
| --- | --- | --- |
| „Konto” (bez zmian) | Jedna nazwa dla wszystkich ról. | Praca ról zespołu jest ukryta pod nazwą, która jej nie zapowiada (Nielsen 2, 6). |
| „Moja praca” | Nazywa główną czynność ról zespołu na L2. | Ukrywa „Wyloguj się” i „Informację o danych osobowych”. Zmienia drogę do klauzuli „Konto, Informacja o danych osobowych” (NFR-30). |
| **„Konto i praca” (wybrany)** | Zaczyna się od „Konto”, więc instrukcja V5 i droga do klauzuli zostają prawdziwe. Słowo „praca” zapowiada czynności ról. | Dłuższy napis, ale tej samej długości co „Zgłoś barierę” (13 znaków), więc pasek się nie zmienia. |

Decyzja: „Konto i praca” widzi każda osoba z co najmniej jedną rolą pracowniczą, na pasku dolnym i w nagłówku L2. Gość i Odwiedzający widzą „Konto”. Ikona `person` zostaje ta sama, więc pasek wygląda tak samo dla wszystkich ról. Sekcja na L2 nazywa się „Twoja praca”.

## Propozycje do wymagań ekranów {#propozycje}

Propozycje PW-1…PW-15 są wprowadzone w [wymaganiach do ekranów](wymagania-ekranow.md) w brzmieniu po recenzji. Kolumna „Przed zmianą” pokazuje stan wymagań sprzed fali B6.

| Nr | Ekran | Przed zmianą | Propozycja | Dlaczego |
| --- | --- | --- | --- | --- |
| PW-1 | pasek dolny, L2 | „Konto” dla wszystkich ról | „Konto i praca” dla ról pracowniczych; sekcja L2 „Twoja praca” zamiast „Twoje czynności” | spór z recenzji, uwaga 24 |
| PW-2 | V2 | dawna nazwa przycisku i ekranu V3 | przycisk „Sprawdź, którędy wejść”, nagłówek V3 „Którędy wejść do C-13”; od wycofania V3 przycisk „Pokaż wejście na mapie” | dawna nazwa brzmiała jak rezerwacja terminu; odpowiedź stoi teraz na karcie |
| PW-3 | V2, V3, C6, K1 | źródło „import” albo „obchód”; data weryfikacji bez słowa; K1 „Wejścia potwierdzone na obchodzie” | „Z map i opisów, stan z …”, „Sprawdzone na miejscu …”, „Sprawdzone …”; K1 „Wejścia sprawdzone na miejscu: x z y” | recenzja B3, uwaga 23; te same słowa dla Odwiedzającego i Koordynatora |
| PW-4 | wymagania wspólne, V1, V2, L1 | wskaźnik braku sieci bez napisu; „Do pierwszego uruchomienia”; „karta budynku” w komunikatach | „Bez internetu · dane z …”, a przy pierwszym otwarciu samo „Bez internetu” (decyzja 84); „opis budynku” | żargon dla osoby starszej |
| PW-5 | V4, V5, L1, L2 | rzeczownik „zgłoszenie” w komunikatach; „Anuluj zgłoszenie”; „Anuluj” w potwierdzeniu wycofania zgody | „zdjęcie bariery”, „bariera”; „Zrezygnuj”; „Zostaw zgodę”; treść według katalogu komunikatów | plan fazy B: bez słowa „zgłoszenie” dla Odwiedzającego |
| PW-6 | V2 | „Plan piętra niedostępny dla tego budynku”, „Zdjęcie niedostępne bez internetu”, zdanie o barierach „którą sprawdziliśmy” | „Nie mamy planu pięter tego budynku.”, „Zdjęcie zobaczysz po połączeniu z internetem.”, „Nie mamy jeszcze sprawdzonych barier w tym budynku…” | słowo „niedostępne” tylko o wejściu; prostsze zdanie |
| PW-7 | V4 | 6 przycisków grup barier z tekstem i ikoną; nazwy grup z klasyfikacji | pytanie „Czego dotyczy bariera?”, nazwy „Wejście i drzwi”, „Schody i windy”, „Przejścia i chodniki”, „Toalety”, „Napisy i oznaczenia”, „Coś innego”, bez ikon | NFR-21 nie obejmuje grup; brak trafnych ikon; limit 50% ikon |
| PW-8 | V4, C2, C6, C7, V1, V5 | „Zrób ponownie”; „+” i „−”; pole „Symbol budynku”; „Pomiń” | „Zrób nowe zdjęcie”; „Powiększ”, „Pomniejsz”; strzałki przesuwania mapy z nazwą „Przesuń mapę w górę” itd.; „Szukaj budynku, np. C-13”; „Pomiń instrukcję” | napis mówi, co się stanie |
| PW-9 | V1, V2, V4, C1, C3, C4, R1, R2, K1, K3 | ładowanie w 1. osobie liczby pojedynczej, np. „Wczytuję”, „Ustalam”; „Nie znaleziono” | 1. osoba liczby mnogiej: „Wczytujemy”, „Ustalamy, gdzie jesteś”, „Nie znaleźliśmy” | jeden głos aplikacji, jak w „Wyślemy”, „Dziękujemy” |
| PW-10 | stany wspólne, V2, V3, C2, C3, C4, R1, R2, K2 | komunikaty z 3 zdaniami albo bez rady, co zrobić | treść według katalogu komunikatów; „Spróbuj ponownie” także przy błędzie serwera | zasada „co się stało i co zrobić” w 2 zdaniach |
| PW-11 | wymagania wspólne, V1, C5, K1 | ikona przy „Wstecz” nieopisana; „nieobejrzane” tekstem i ikoną | „Wstecz” ze strzałką i słowem: wyjątek dla nawigacji wstecz. Przyciski przesuwania mapy to strzałki z nazwą dla TalkBack. „Nieobejrzane” bez ikony, „Obejrzane” z ikoną `task` | limit 50% ikon; NFR-21 nie obejmuje znacznika |
| PW-12 | V2, L2, C3, C4, C5, C7 | „Nowe zgłoszenie z pomiarem”, „Nowe zgłoszenie”, „Bariery już nie ma”, „Piętra obejrzane”, „Cofnij”, „lokalne”. Konflikt bez napisu o skutku, „Anuluj” w C5. | „Zmierz i zgłoś barierę”, „Zgłoś, że bariery nie ma”, „Oznacz obejrzane piętra”, „Cofnij znacznik”, „W telefonie”. Napis „Druga wersja zostanie usunięta.”, „Zostaw znacznik”. | czasownik na przycisku; skutek przed decyzją |
| PW-13 | V1, V2, V3, C2, R2 | uciążliwość 1–3 bez napisów | „Utrudnienie”, „Tylko z pomocą”, „Blokada” dla wszystkich ról | słowa z kryteriów skali uciążliwości |
| PW-14 | C3, L2, R1, K2, K3 | „Wyślij ponownie do bieżącego zgłoszenia”, „Wyloguj”. Nagłówki „Kolejka weryfikacji”, „Zaproszenie”, „Eksport”. | „Wyślij ponownie” ze zdaniem o aktualnej wersji, „Wyloguj się”. Nagłówki „Zgłoszenia do sprawdzenia”, „Zaproś osobę”, „Pobierz eksport”. | nagłówek równy napisowi przycisku |
| PW-15 | V5 | instrukcja bez objaśnienia oznaczenia wejścia | zdanie z katalogu komunikatów: „Napis »Dostępne« przy wejściu znaczy, że wejdziesz bez pokonywania stopni…” | „Dostępne” bez objaśnienia można odczytać jako „otwarte”; definicja wejścia dostępnego ze słownika pojęć |

## Źródła

1. Treść komunikatów o błędach: co się stało i jak to naprawić (Nielsen Norman Group): <https://www.nngroup.com/articles/error-message-guidelines/>
2. L. Kane, „Usability for Older Adults: Challenges and Changes”, NN/g: <https://www.nngroup.com/articles/usability-for-senior-citizens/>
3. Open Iconic, zestaw ikon: <https://useiconic.com/open>
4. PlantUML Salt, ikony OpenIconic w makietach: <https://plantuml.com/salt>
5. WCAG 2.1 (W3C), m.in. 1.4.1 „Use of Color”, 3.2.4 „Consistent Identification”: <https://www.w3.org/TR/WCAG21/>
6. A. Harley, „Icon Usability”, NN/g (ikona z etykietą tekstową): <https://www.nngroup.com/articles/icon-usability/>
7. Kurs „Projektowanie doświadczeń użytkownika” (PWr), wymagania etapu 4.2: najwyżej 50% metafor może być ikonami.

Wewnętrzne źródła: [Wymagania do ekranów](wymagania-ekranow.md), [Słownik pojęć](../biznes/slownik.md), [Persony](persony.md), [Scenariusz wywiadu](scenariusz-wywiadu.md).

Dostęp do źródeł: 27.10.2026.
