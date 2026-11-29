# Dostępny Kampus
# Author: Yevhenii Lukianenko
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
"""Dostępny Kampus — trafność słów kluczowych slotów dialogu na transkrypcjach. Version: 0.1.0."""

from __future__ import annotations

import argparse
import unicodedata
from collections import Counter
from collections.abc import Iterable
from pathlib import Path

from wer import read_pairs, words

# Słowa kluczowe slotów w zapisie słowników dialogu (BarrierGroupSpeech.kt, SpeechCommand.kt):
# litery bez znaków diakrytycznych, `*` na końcu to dowolna odmiana.
SLOTS: dict[str, tuple[str, ...]] = {
    "grupa barier": (
        "drzwi", "wejsci*", "domofon*", "klamk*",
        "schod*", "stopni*", "porecz*", "wind*", "pochylni*", "podjazd*", "rampa", "rampy", "podnosnik*",
        "prog", "progu", "progi", "korytarz*", "przejsci*", "przeszkod*", "nawierzchni*", "kraweznik*",
        "toalet*", "wc", "lazien*", "ubikacj*",
        "oznakowani*", "oznaczen*", "tabliczk*", "napis*", "kontrast*", "plan", "planu", "indukcyj*",
        "parking*", "ewakuac*", "okienk*", "recepcj*", "dziekanat*",
    ),
    "polecenia": ("tak", "nie", "anuluj", "powtorz", "wroc", "cofnij"),
}


def fold(word: str) -> str:
    """Słowo małymi literami bez znaków diakrytycznych, jak w normalizacji dialogu (ł → l)."""
    decomposed = unicodedata.normalize("NFD", word.lower())
    return "".join(char for char in decomposed if not unicodedata.combining(char)).replace("ł", "l")


def keyword(word: str, patterns: Iterable[str]) -> str | None:
    """Wzorzec słowa kluczowego, do którego pasuje `word`, albo `None`."""
    folded = fold(word)
    for pattern in patterns:
        if folded == pattern or (pattern.endswith("*") and folded.startswith(pattern[:-1])):
            return pattern
    return None


def slot_hits(reference: str, transcript: str, patterns: Iterable[str]) -> tuple[int, int]:
    """(rozpoznane, oczekiwane) słowa kluczowe wzorca; każde słowo transkrypcji liczy się raz."""
    patterns = tuple(patterns)
    expected = Counter(k for k in (keyword(w, patterns) for w in words(reference)) if k)
    found = Counter(k for k in (keyword(w, patterns) for w in words(transcript)) if k)
    return sum((expected & found).values()), sum(expected.values())


def slot_accuracy(pairs: Iterable[tuple[str, str]]) -> dict[str, tuple[int, int]]:
    """Dla każdego slotu (rozpoznane, oczekiwane) słowa kluczowe w zbiorze par (wzorzec, transkrypcja)."""
    totals = {slot: (0, 0) for slot in SLOTS}
    for reference, transcript in pairs:
        for slot, patterns in SLOTS.items():
            hit, expected = slot_hits(reference, transcript, patterns)
            totals[slot] = (totals[slot][0] + hit, totals[slot][1] + expected)
    return totals


def report(totals: dict[str, tuple[int, int]]) -> list[str]:
    """Wiersze wyniku: trafność slotu w procentach albo „brak słów”, gdy wzorce nie mają słów slotu."""
    lines = []
    for slot, (hit, expected) in totals.items():
        result = f"{hit}/{expected} ({hit / expected:.1%})" if expected else "brak słów"
        lines.append(f"{slot}: {result}")
    return lines


def main(argv: list[str] | None = None) -> int:
    """Wypisuje liczbę par i trafność słów każdego slotu; zwraca kod wyjścia."""
    parser = argparse.ArgumentParser(description="Trafność słów kluczowych slotów z pliku CSV.")
    parser.add_argument("path", type=Path, help="plik CSV z kolumnami wzorzec i transkrypcja")
    path = parser.parse_args(argv).path
    try:
        pairs = read_pairs(path)
    except (OSError, ValueError) as error:
        parser.error(f"{path}: {error}")
    print(f"Pary: {len(pairs)}")
    print("\n".join(report(slot_accuracy(pairs))))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
