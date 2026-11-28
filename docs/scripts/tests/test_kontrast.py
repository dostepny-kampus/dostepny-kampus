# Dostępny Kampus
# Author: Yevhenii Lukianenko
# Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
"""Testy par kontrastu mapy (kontrast.py) na małym, wymyślonym pliku tokenów i na tokeny.yml."""

from __future__ import annotations

import copy
import sys
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))

import kontrast  # noqa: E402  (ścieżka do skryptu dodana wyżej)


def color(light: str, dark: str) -> dict[str, str]:
    return {"jasny": light, "ciemny": dark}


BASE = {
    "kolory": {"onSurface": color("#000000", "#FFFFFF"), "surface": color("#FFFFFF", "#000000")},
    "kontrast": {
        "progi": {"tekst": 7.0, "komponent": 3.0},
        "pary": [{"kolor": "onSurface", "tlo": "surface", "rodzaj": "tekst"}],
    },
    "mapa": {
        "kolory": {
            "napis": color("#111111", "#EEEEEE"),
            "obwodka": color("#FFFFFF", "#202020"),
            "woda": color("#A7CADD", "#1B3344"),
        },
        "bez_pary": ["woda"],
        "pary": [{"kolor": "napis", "tlo": "obwodka", "rodzaj": "tekst"}],
    },
}


def map_errors(tokens: dict) -> list[str]:
    results, errors = kontrast.evaluate_pairs(tokens)
    low = [f"{r.section} {r.theme} {r.color}" for r in results if not r.ok]
    return low + errors + kontrast.unpaired_colors(tokens)


class MapPairsTest(unittest.TestCase):
    def test_map_pairs_pass_in_both_themes(self) -> None:
        results, errors = kontrast.evaluate_pairs(BASE)
        sections = sorted({(r.section, r.theme) for r in results})
        self.assertEqual(sections, [("kontrast", "ciemny"), ("kontrast", "jasny"), ("mapa", "ciemny"), ("mapa", "jasny")])
        self.assertEqual(map_errors(BASE), [])

    def test_low_map_pair_fails_with_ui_threshold(self) -> None:
        tokens = copy.deepcopy(BASE)
        tokens["mapa"]["kolory"]["napis"] = color("#777777", "#EEEEEE")
        self.assertEqual(map_errors(tokens), ["mapa jasny napis"])

    def test_simulation_counts_for_map_pairs(self) -> None:
        tokens = copy.deepcopy(BASE)
        tokens["mapa"]["kolory"].update(znak=color("#D55E00", "#D55E00"), tlo=color("#009E73", "#009E73"))
        tokens["mapa"]["pary"].append({"kolor": "znak", "tlo": "tlo", "rodzaj": "komponent"})
        result = next(r for r in kontrast.evaluate_pairs(tokens)[0] if r.color == "znak")
        self.assertLess(result.simulated, result.normal)

    def test_unknown_map_color_is_error(self) -> None:
        tokens = copy.deepcopy(BASE)
        tokens["mapa"]["pary"].append({"kolor": "brak", "tlo": "obwodka", "rodzaj": "tekst"})
        self.assertIn("mapa: para 2", kontrast.evaluate_pairs(tokens)[1][0])

    def test_map_color_without_pair_is_error(self) -> None:
        tokens = copy.deepcopy(BASE)
        tokens["mapa"]["bez_pary"] = []
        self.assertEqual(kontrast.unpaired_colors(tokens), ["barwa mapy woda nie występuje w żadnej parze kontrastu"])

    def test_unknown_exempt_color_is_error(self) -> None:
        tokens = copy.deepcopy(BASE)
        tokens["mapa"]["bez_pary"].append("rzeka")
        self.assertEqual(kontrast.unpaired_colors(tokens), ["barwa mapy rzeka z `bez_pary` nie występuje w kolorach"])

    def test_bad_map_hex_fails_check_all(self) -> None:
        tokens = copy.deepcopy(BASE)
        tokens["mapa"]["kolory"]["woda"] = color("#A7CADD", "niebieski")
        self.assertEqual(kontrast.check_all(tokens)[1], ["mapa: kolor woda.ciemny: oczekiwano #RRGGBB, jest 'niebieski'"])

    def test_repository_tokens_pass(self) -> None:
        tokens = kontrast.load_tokens(kontrast.DEFAULT_TOKENS)
        self.assertEqual(kontrast.check_all(tokens)[1], [])


if __name__ == "__main__":
    unittest.main()
