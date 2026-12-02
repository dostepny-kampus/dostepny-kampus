# Raport UX (PDU)

Raport zbiera prace projektowe do kursu „Projektowanie doświadczeń użytkownika”. Tabela podaje etapy 1–9 kursu, wymaganie każdego etapu i strony dokumentacji, w których jest wynik. Stan z 30 października 2026 roku.

| Etap | Co wymaga kurs | Gdzie w dokumentacji | Stan |
| --- | --- | --- | --- |
| 1 | Poznać nową aplikację, ocenić serwis gov.pl i opisać problem. | praca oddana osobno 22.10.2026; problem projektu: [Wizja produktu](../../biznes/wizja.md#problem) | gotowe |
| 2 | Zebrać potrzeby od co najmniej 2 użytkowników na członka grupy i opisać specyfikację: cel, zadania, grupę i technologię. | [Wizja produktu](../../biznes/wizja.md), [Potrzeby i historyjki](../../wymagania/potrzeby-i-historie.md), [Scenariusz wywiadu](../../ux/scenariusz-wywiadu.md), [ADR-0001 Stos technologiczny](../../architektura/decyzje/0001-stos-technologiczny.md) | gotowe: wywiady z 6 osobami 60+ i analiza źródeł o osobach na wózku, wyniki w raporcie PDU |
| 3 | Opisać 2–3 persony, historyjki, przypadki użycia, scenariusze, funkcje, SWOT i QFD. | [Persony](../../ux/persony.md), [Potrzeby i historyjki](../../wymagania/potrzeby-i-historie.md), [Przypadki użycia](../../wymagania/przypadki-uzycia.md), [Mapy ścieżki](../../ux/journey.md), [SWOT](../../ux/swot.md), [QFD](../../ux/qfd.md) | gotowe: PE-1 po wywiadach, nowa PE-4, PE-2 i PE-3 to nadal hipotezy |
| 4 | Ułożyć słownik i metafory, zadania i widoki, zebrać prototypy papierowe od użytkowników i je omówić. | [Słownik użytkownika](../../ux/slownik-uzytkownika.md), [Metafory i ikony](../../ux/slownik-uzytkownika.md#metafory-i-ikony), [Makiety low-fi](../../ux/makiety/index.md), [Mapa nawigacji](../../ux/mapa-nawigacji.md) | w toku |
| 5 | Zrobić makietę elektroniczną, przegląd kognitywny, GOMS i KLM lub TLM oraz listę problemów i poprawek. | [Ekrany (makiety hi-fi)](../../ux/ekrany/index.md), [Dostępność w aplikacji](../../ux/dostepnosc.md), [Przegląd kognitywny](przeglad-kognitywny.md) | w toku |
| 6 | Zrealizować projekt z instrukcją, pomocą dla nowej osoby, scenariuszami testów i metrykami. | [Etap 6: pomoc, scenariusze i metryki](etap-6.md), [V5 Pomoc](../../ux/ekrany/odwiedzajacy.md#v5-pomoc), [Mierzalne cele](../../biznes/wizja.md#mierzalne-cele) | gotowe bez testu: test z użytkownikami to etap 7 |
| 7 | Przeprowadzić test z użytkownikami i opisać wyniki. | — | później |
| 8 | Przeprowadzić test z osobami z innych grup. | — | później |
| 9 | Oddać raport końcowy, prezentację i poprawki. | — | później |

## Uwagi do stanu

- **Etap 2.** Przeprowadziliśmy krótkie wywiady z 6 osobami w wieku 61–75 lat, prostsze niż pełny [scenariusz wywiadu](../../ux/scenariusz-wywiadu.md). Potrzeby osób na wózku zbadaliśmy analizą źródeł, za zgodą prowadzącej. Wyniki są w raporcie PDU i na stronie [Persony](../../ux/persony.md#co-sprawdziy-wywiady). Statusy N1–N4 na stronie [Potrzeby i historyjki](../../wymagania/potrzeby-i-historie.md) zaktualizujemy osobno.
- **Etap 4.** Słownik, metafory i makiety low-fi są gotowe. Prototypy papierowe od użytkowników powstaną podczas wywiadów.
- **Etap 5.** Makiety hi-fi i przegląd kognitywny są gotowe. Modele GOMS i KLM dla tych samych zadań dodamy w osobnej części raportu.
- **Etap 6.** Aplikacja z `sprint/5` ma ekrany wszystkich ról i instrukcję V5. Strona etapu opisuje pomoc w aplikacji oraz scenariusze i metryki testu, bez przeprowadzenia testu.
- **Etapy 7–9.** Test z użytkownikami prowadzimy według planu z [etapu 6](etap-6.md).
