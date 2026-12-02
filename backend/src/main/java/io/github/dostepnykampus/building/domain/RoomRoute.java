/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.domain;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Deterministyczne kroki dojścia bez schodów od zalecanego wejścia do sali budynku.
 *
 * <p>Wymagania: BR-25, US18.2, US18.3</p>
 *
 * @param floors Piętra budynku
 * @param lifts Punkty wind budynku na poszczególnych piętrach
 * @since 0.1.0
 */
public record RoomRoute(List<Floor> floors, List<Lift> lifts) {

    /**
     * Utrwala listy pięter i wind budynku.
     *
     * @param floors Piętra budynku
     * @param lifts Punkty wind budynku na poszczególnych piętrach
     */
    public RoomRoute {
        floors = List.copyOf(floors);
        lifts = List.copyOf(lifts);
    }

    /**
     * Wyznacza kroki dojścia do sali albo powód braku dojścia bez schodów.
     *
     * @param target Docelowa sala z piętrem i położeniem
     * @param entry Zalecane wejście budynku
     * @return Kroki na jednym piętrze, kroki przez windę albo powód braku drogi
     */
    public Outcome plan(final Target target, final Entry entry) {
        final Optional<Floor> known = this.floorById(entry.floorId());
        final Optional<Floor> floor = known.or(this::groundFloor);
        final Outcome result;
        if (floor.isEmpty()) {
            result = new Outcome.NoEntrance();
        } else if (floor.get().id().equals(target.floor().id())) {
            result = new Outcome.SameFloor(
                entry, floor.get(), known.isEmpty(),
                entry.spot().roundedMetersTo(target.spot())
            );
        } else {
            result = this.viaLift(target, entry, floor.get(), known.isEmpty());
        }
        return result;
    }

    private Outcome viaLift(
        final Target target, final Entry entry, final Floor floor, final boolean assumed
    ) {
        return this.lifts.stream()
            .filter(item -> item.floorId().equals(floor.id()))
            .filter(item -> item.floorIds().contains(target.floor().id()))
            .min(Comparator.comparingDouble(item -> item.spot().metersTo(entry.spot())))
            .<Outcome>map(
                chosen -> new Outcome.ViaLift(
                    entry, floor, assumed,
                    new LiftStep(
                        chosen.shaftId(), this.stops(chosen.floorIds()),
                        entry.spot().roundedMetersTo(chosen.spot())
                    ),
                    this.liftOnFloor(chosen.shaftId(), target.floor().id())
                        .orElse(chosen).spot().roundedMetersTo(target.spot())
                )
            )
            .orElseGet(Outcome.NoLift::new);
    }

    private Optional<Floor> floorById(final String id) {
        return this.floors.stream().filter(item -> item.id().equals(id)).findFirst();
    }

    private Optional<Floor> groundFloor() {
        return this.floors.stream().filter(item -> item.order() == 0).findFirst();
    }

    private Optional<Lift> liftOnFloor(final String shaft, final String floor) {
        return this.lifts.stream()
            .filter(item -> item.floorId().equals(floor) && item.shaftId().equals(shaft))
            .findFirst();
    }

    private List<String> stops(final Set<String> served) {
        return this.floors.stream()
            .filter(item -> served.contains(item.id()))
            .sorted(Comparator.comparingInt(Floor::order))
            .map(Floor::label)
            .toList();
    }

    /**
     * Punkt w układzie WGS84 z przybliżoną odległością w metrach zaokrągloną do 5 m.
     *
     * @param longitude Długość geograficzna w stopniach
     * @param latitude Szerokość geograficzna w stopniach
     * @since 0.1.0
     */
    public record Spot(double longitude, double latitude) {

        /**
         * Odległość po powierzchni Ziemi w metrach.
         *
         * @param other Drugi punkt
         * @return Odległość w metrach
         */
        public double metersTo(final Spot other) {
            final double sinlat = Math.sin(Math.toRadians(other.latitude() - this.latitude) / 2.0d);
            final double sinlon = Math.sin(
                Math.toRadians(other.longitude() - this.longitude) / 2.0d
            );
            return 12_742_017.6d * Math.asin(
                Math.sqrt(
                    sinlat * sinlat
                        + Math.cos(Math.toRadians(this.latitude))
                        * Math.cos(Math.toRadians(other.latitude()))
                        * sinlon * sinlon
                )
            );
        }

        /**
         * Przybliżona odległość zaokrąglona do 5 m, nie mniejsza niż 5 m.
         *
         * @param other Drugi punkt
         * @return Zaokrąglona odległość w metrach
         */
        public int roundedMetersTo(final Spot other) {
            return Math.max(1, (int) Math.round(this.metersTo(other) / 5.0d)) * 5;
        }
    }

    /**
     * Zalecane wejście budynku przekazane jako początek drogi.
     *
     * @param id Identyfikator wejścia
     * @param label Etykieta wejścia
     * @param floorId Identyfikator piętra wejścia albo pusty napis, gdy dane go nie podają
     * @param spot Położenie wejścia
     * @since 0.1.0
     */
    public record Entry(String id, String label, String floorId, Spot spot) { }

    /**
     * Punkt windy na jednym piętrze z listą obsługiwanych pięter.
     *
     * @param shaftId Identyfikator szybu windy
     * @param floorId Identyfikator piętra punktu
     * @param spot Położenie windy na tym piętrze
     * @param floorIds Identyfikatory pięter obsługiwanych przez szyb
     * @since 0.1.0
     */
    public record Lift(String shaftId, String floorId, Spot spot, Set<String> floorIds) {

        /**
         * Utrwala zbiór obsługiwanych pięter.
         *
         * @param shaftId Identyfikator szybu windy
         * @param floorId Identyfikator piętra punktu
         * @param spot Położenie windy na tym piętrze
         * @param floorIds Identyfikatory pięter obsługiwanych przez szyb
         */
        public Lift {
            floorIds = Set.copyOf(floorIds);
        }
    }

    /**
     * Docelowa sala budynku.
     *
     * @param roomId Identyfikator sali
     * @param number Numer sali
     * @param floor Piętro sali
     * @param spot Położenie sali
     * @since 0.1.0
     */
    public record Target(String roomId, String number, Floor floor, Spot spot) { }

    /**
     * Krok przejazdu windą z piętra wejścia na piętro sali.
     *
     * @param shaftId Identyfikator szybu windy
     * @param stops Etykiety obsługiwanych pięter w kolejności od najniższego
     * @param entryMeters Przybliżona odległość windy od wejścia w metrach
     * @since 0.1.0
     */
    public record LiftStep(String shaftId, List<String> stops, int entryMeters) {

        /**
         * Utrwala listę przystanków windy.
         *
         * @param shaftId Identyfikator szybu windy
         * @param stops Etykiety obsługiwanych pięter w kolejności od najniższego
         * @param entryMeters Przybliżona odległość windy od wejścia w metrach
         */
        public LiftStep {
            stops = List.copyOf(stops);
        }
    }

    /**
     * Wynik wyznaczenia drogi do sali bez schodów.
     *
     * @since 0.1.0
     */
    public sealed interface Outcome
        permits Outcome.SameFloor, Outcome.ViaLift, Outcome.NoEntrance, Outcome.NoLift {

        /**
         * Dojście do sali na tym samym piętrze co wejście, bez windy.
         *
         * @param entrance Zalecane wejście budynku
         * @param entranceFloor Piętro wejścia z danych albo przyjęty parter
         * @param floorAssumed Prawda, gdy piętro wejścia przyjęto jako parter
         * @param roomMeters Przybliżona odległość od wejścia do sali w metrach
         * @since 0.1.0
         */
        record SameFloor(
            Entry entrance, Floor entranceFloor, boolean floorAssumed, int roomMeters
        ) implements Outcome { }

        /**
         * Dojście do sali na innym piętrze przez windę obsługującą oba piętra.
         *
         * @param entrance Zalecane wejście budynku
         * @param entranceFloor Piętro wejścia z danych albo przyjęty parter
         * @param floorAssumed Prawda, gdy piętro wejścia przyjęto jako parter
         * @param lift Wybrana winda najbliższa wejściu
         * @param roomMeters Przybliżona odległość od windy na piętrze sali do sali w metrach
         * @since 0.1.0
         */
        record ViaLift(
            Entry entrance, Floor entranceFloor, boolean floorAssumed,
            LiftStep lift, int roomMeters
        ) implements Outcome { }

        /**
         * Brak zalecanego wejścia albo brak danych o jego piętrze i parterze.
         *
         * @since 0.1.0
         */
        record NoEntrance() implements Outcome { }

        /**
         * Brak windy łączącej piętro wejścia z piętrem sali.
         *
         * @since 0.1.0
         */
        record NoLift() implements Outcome { }
    }
}
