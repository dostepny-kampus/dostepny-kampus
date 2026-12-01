# language: pl
@BR-8
Funkcja: Zgłoszenie szybkie głosem
  Odwiedzający zgłasza barierę głosem zamiast pisać i szukać przycisków (N11).
  Dialog składa to samo zgłoszenie szybkie co ekran V4: zdjęcie, grupę barier i pozycję.

  # @do-zrobienia #1494: przycisku mikrofonu na V4 jeszcze nie ma.
  @US19.1 @NFR-27 @aplikacja @do-zrobienia
  Scenariusz: Dialog głosowy zaczyna się na V4 i bierze pozycję z V4
    Zakładając, że Odwiedzający jest zalogowany z rolą Odwiedzającego
    Oraz otworzył zgłoszenie szybkie V4
    Jeżeli wybierze zgłoszenie głosem
    Wtedy dialog używa bieżącej pozycji z V4 i tego samego aparatu do zdjęcia

  # @do-zrobienia #1494: dialog działa w modelu widoku; pełny test przyjdzie z przyciskiem mikrofonu na V4.
  @US19.2 @aplikacja @do-zrobienia
  Scenariusz: Dialog pyta o grupę barier tylko wtedy, gdy jej brakuje
    Zakładając, że Odwiedzający zaczął zgłoszenie głosem
    Jeżeli powie „Zgłoś barierę”
    Wtedy aplikacja pyta o grupę barier
    Jeżeli odpowie „Schody”
    Wtedy grupą jest „komunikacja pionowa”, a aplikacja prosi o zdjęcie
    Ale gdy pierwsze zdanie brzmi „Zgłoś za wąskie drzwi”, aplikacja od razu prosi o zdjęcie

  # @do-zrobienia #1494: dialog działa w modelu widoku; pełny test przyjdzie z przyciskiem mikrofonu na V4.
  @US19.3 @aplikacja @do-zrobienia
  Scenariusz: Zgłoszenie wychodzi dopiero po potwierdzeniu
    Zakładając, że dialog ma grupę barier i zdjęcie
    Jeżeli aplikacja zapyta o wysłanie, a Odwiedzający odpowie „nie”
    Wtedy aplikacja wraca do pytania o grupę, a zdjęcie zostaje
    Jeżeli poda nową grupę i odpowie „tak”
    Wtedy zgłoszenie jest potwierdzone z nową grupą i tym samym zdjęciem

  # @do-zrobienia #1494: dialog działa w modelu widoku; pełny test przyjdzie z przyciskiem mikrofonu na V4.
  @US19.4 @aplikacja @do-zrobienia
  Scenariusz: „Anuluj” w każdym kroku kończy dialog bez wysłania
    Zakładając, że Odwiedzający jest w dowolnym kroku dialogu zgłoszenia głosem
    Jeżeli powie „Anuluj zgłoszenie”
    Wtedy dialog się kończy, a zgłoszenie nie zostaje wysłane

  # @do-zrobienia #1494: dialog działa w modelu widoku; pełny test przyjdzie z przyciskiem mikrofonu na V4.
  @US19.5 @aplikacja @do-zrobienia
  Scenariusz: Po dwóch nierozpoznanych odpowiedziach aplikacja przechodzi do kroków V4
    Zakładając, że dialog ma grupę barier i zdjęcie i pyta o wysłanie
    Jeżeli Odwiedzający dwa razy odpowie czymś, czego aplikacja nie rozpozna
    Wtedy aplikacja przechodzi do kroków V4 z grupą barier i zdjęciem z dialogu
