#!/usr/bin/env bash
# Dostępny Kampus
# Author: Vladyslav Yevkov
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
set -euo pipefail

# Porównuje rozmiar APK i liczbę metod z przebiegu PR (JSON z rozmiar-apk.sh) z wartością bazową: ostatnim poprawnym
# wpisem historii wydajności (wydajnosc.jsonl z gałęzi danych), który ma obie miary. Wzrost powyżej PROG procent
# (domyślnie 10) to błąd; spadek nie jest błędem. Brak wpisu bazowego to ostrzeżenie i kod 0, bo historia zaczyna się
# od przebiegów sprintu. Tabelę Markdown wypisuje na standardowe wyjście, nadaje się do podsumowania kroku.
# Użycie: PROG=10 wydajnosc-regresja.sh biezacy.json historia.jsonl. Kod wyjścia: 0 = w progu albo brak bazy, 1 = wzrost.
"${PYTHON:-python3}" - "$@" <<'PY'
import json
import os
import sys

sys.stdout.reconfigure(encoding="utf-8")

MIARY = (("apk_bajty", "Rozmiar APK (bajty)"), ("metody", "Liczba metod"))
prog = float(os.environ.get("PROG", "10"))
biezacy_path, historia_path = sys.argv[1], sys.argv[2]

with open(biezacy_path, encoding="utf-8") as file:
    biezacy = json.load(file)


def poprawny(wpis):
    return isinstance(wpis, dict) and all(
        isinstance(wpis.get(klucz), int) and wpis[klucz] > 0 for klucz, _ in MIARY
    )


baza = None
if os.path.exists(historia_path):
    with open(historia_path, encoding="utf-8") as file:
        for linia in file:
            try:
                wpis = json.loads(linia)
            except json.JSONDecodeError:
                continue
            if poprawny(wpis):
                baza = wpis

print("### Rozmiar APK i metody względem bazy")
if baza is not None:
    print(f"Baza: commit {str(baza.get('sha', '?'))[:12]} z {baza.get('data', '?')}.\n")
print("| Miara | Baza | PR | Zmiana |\n|---|---|---|---|")
bledy = []
for klucz, nazwa in MIARY:
    teraz = biezacy.get(klucz)
    przed = baza.get(klucz) if baza is not None else None
    zmiana = "-"
    if isinstance(teraz, int) and isinstance(przed, int) and przed > 0:
        procent = 100 * (teraz - przed) / przed
        zmiana = f"{procent:+.1f}%"
        if procent > prog:
            bledy.append(f"{nazwa}: {zmiana} (próg {prog:g}%)")
    print(f"| {nazwa} | {przed if przed is not None else '-'} | {teraz if teraz is not None else '-'} | {zmiana} |")

if baza is None:
    print("::warning title=Regresja rozmiaru::Brak wartości bazowej w historii, kontrola pominięta.")
    sys.exit(0)
for tekst in bledy:
    print(f"::error title=Regresja rozmiaru::{tekst}")
if bledy:
    sys.exit(1)
print(f"Miary w progu {prog:g}%.")
PY
