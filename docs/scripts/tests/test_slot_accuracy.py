# Dostępny Kampus
# Author: Yevhenii Lukianenko
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
"""Testy trafności słów slotów (slot_accuracy.py) na wymyślonych zdaniach."""

from __future__ import annotations

import contextlib
import io
import sys
import tempfile
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))

import slot_accuracy  # noqa: E402  (ścieżka do skryptu dodana wyżej)

GROUP = slot_accuracy.SLOTS["grupa barier"]
COMMANDS = slot_accuracy.SLOTS["polecenia"]


class KeywordTest(unittest.TestCase):
    def test_matches_inflected_words_without_diacritics(self) -> None:
        for word, pattern in (("windzie", "wind*"), ("Łazienka", "lazien*"), ("próg", "prog"), ("Wróć", "wroc")):
            with self.subTest(word=word):
                self.assertEqual(slot_accuracy.keyword(word, GROUP + COMMANDS), pattern)

    def test_ignores_other_words(self) -> None:
        for word in ("program", "budynek", "taki"):
            with self.subTest(word=word):
                self.assertIsNone(slot_accuracy.keyword(word, GROUP + COMMANDS))


class SlotHitsTest(unittest.TestCase):
    def test_other_form_of_keyword_counts_as_recognized(self) -> None:
        self.assertEqual(slot_accuracy.slot_hits("winda nie działa", "windy nie działają", GROUP), (1, 1))

    def test_missed_keyword(self) -> None:
        self.assertEqual(slot_accuracy.slot_hits("za wąskie drzwi", "za wąskie trzy", GROUP), (0, 1))

    def test_transcript_word_counts_once(self) -> None:
        self.assertEqual(slot_accuracy.slot_hits("tak tak", "tak", COMMANDS), (1, 2))
        self.assertEqual(slot_accuracy.slot_hits("tak", "tak tak", COMMANDS), (1, 1))


class SlotAccuracyTest(unittest.TestCase):
    def test_counts_each_slot_separately(self) -> None:
        pairs = [
            ("Schody przy wejściu", "schody przy wejściu"),
            ("toaleta jest zamknięta", "to aleta jest zamknięta"),
            ("tak", "tak"),
            ("anuluj", "a nuluj"),
        ]
        self.assertEqual(
            slot_accuracy.slot_accuracy(pairs),
            {"grupa barier": (2, 3), "polecenia": (1, 2)},
        )

    def test_report_without_slot_words(self) -> None:
        totals = slot_accuracy.slot_accuracy([("dzień dobry", "dzień dobry"), ("nie", "nie")])
        self.assertEqual(slot_accuracy.report(totals), ["grupa barier: brak słów", "polecenia: 1/1 (100.0%)"])


class MainTest(unittest.TestCase):
    def test_prints_accuracy_of_csv_file(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "pary.csv"
            path.write_text("wzorzec,transkrypcja\nwinda,winda\nanuluj,anuluję\n", encoding="utf-8")
            output = io.StringIO()
            with contextlib.redirect_stdout(output):
                self.assertEqual(slot_accuracy.main([str(path)]), 0)
        self.assertEqual(output.getvalue(), "Pary: 2\ngrupa barier: 1/1 (100.0%)\npolecenia: 0/1 (0.0%)\n")

    def test_missing_column_is_an_error(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "pary.csv"
            path.write_text("wzorzec\nwinda\n", encoding="utf-8")
            with contextlib.redirect_stderr(io.StringIO()), self.assertRaises(SystemExit):
                slot_accuracy.main([str(path)])


if __name__ == "__main__":
    unittest.main()
