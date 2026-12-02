/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.domain;

import java.util.List;
import java.util.Optional;

/**
 * Wynik rozpoznania jednej wartości w wypowiedzi.
 *
 * <p>TODO(#4903) Podłączyć wynik do rozpoznawania encji.</p>
 *
 * @param <T> Typ rozpoznawanej wartości
 * @since 0.1.0
 */
public sealed interface SlotResolution<T>
    permits SlotResolution.Confident, SlotResolution.Uncertain,
        SlotResolution.Ambiguous, SlotResolution.Missing {

    /**
     * Jednoznacznie rozpoznana wartość.
     *
     * @param <T> Typ rozpoznanej wartości
     * @param candidate Rozpoznana wartość z pewnością
     * @since 0.1.0
     */
    record Confident<T>(Candidate<T> candidate) implements SlotResolution<T> {
    }

    /**
     * Rozpoznana wartość wymagająca potwierdzenia.
     *
     * @param <T> Typ rozpoznanej wartości
     * @param candidate Proponowana wartość z pewnością
     * @since 0.1.0
     */
    record Uncertain<T>(Candidate<T> candidate) implements SlotResolution<T> {
    }

    /**
     * Kilka różnych wartości do wyboru.
     *
     * @param <T> Typ rozpoznawanych wartości
     * @param candidates Propozycje w kolejności do wyświetlenia
     * @since 0.1.0
     */
    record Ambiguous<T>(List<Candidate<T>> candidates) implements SlotResolution<T> {

        /**
         * Utrwala co najmniej dwie różne propozycje.
         *
         * @param candidates Propozycje w kolejności do wyświetlenia
         * @throws IllegalArgumentException Gdy jest mniej niż dwóch kandydatów albo wartości
         *  się powtarzają
         */
        public Ambiguous {
            candidates = List.copyOf(candidates);
            if (candidates.size() < 2 || Ambiguous.repeatsValue(candidates)) {
                throw new IllegalArgumentException("Wybór wymaga różnych wartości");
            }
        }

        /**
         * Sprawdza wybór spośród zaproponowanych wartości.
         *
         * @param value Wybrana wartość
         * @return Właściwa propozycja albo pusty wynik, gdy wartości nie proponowano
         */
        public Optional<Candidate<T>> choose(final T value) {
            return this.candidates.stream().filter(item -> item.value().equals(value)).findFirst();
        }

        private static <T> boolean repeatsValue(final List<Candidate<T>> choices) {
            return choices.stream().map(Candidate::value).distinct().count() != choices.size();
        }
    }

    /**
     * Brak rozpoznanej wartości.
     *
     * @param <T> Typ rozpoznawanej wartości
     * @since 0.1.0
     */
    record Missing<T>() implements SlotResolution<T> {
    }

    /**
     * Wartość rozpoznana z określoną pewnością.
     *
     * @param <T> Typ rozpoznanej wartości
     * @param value Rozpoznana wartość
     * @param confidence Pewność rozpoznania z przedziału od zera do jednego
     * @since 0.1.0
     */
    record Candidate<T>(T value, double confidence) {

        /**
         * Tworzy wartość i sprawdza skalę pewności.
         *
         * @param value Rozpoznana wartość
         * @param confidence Pewność od zera do jednego
         * @throws IllegalArgumentException Gdy pewność wypada poza skalą lub nie jest liczbą
         */
        public Candidate {
            if (confidence < 0 || confidence > 1 || Double.isNaN(confidence)) {
                throw new IllegalArgumentException("Niepoprawna pewność rozpoznania");
            }
        }
    }
}
