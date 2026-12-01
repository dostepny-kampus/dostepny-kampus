/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.barrier.submission.application;

import io.github.dostepnykampus.barrier.api.ActiveBarriers;
import io.github.dostepnykampus.barrier.submission.Reader;
import io.github.dostepnykampus.barrier.submission.Submission;
import io.github.dostepnykampus.barrier.submission.SubmissionChange;
import io.github.dostepnykampus.barrier.submission.SubmissionFinder;
import io.github.dostepnykampus.barrier.submission.SubmissionQuery;
import io.github.dostepnykampus.barrier.submission.SubmissionStatus;
import io.github.dostepnykampus.barrier.submission.content.BarrierDetails;
import io.github.dostepnykampus.barrier.submission.content.BarrierGroup;
import io.github.dostepnykampus.barrier.submission.content.BarrierType;
import io.github.dostepnykampus.barrier.submission.content.NewEntranceMarking;
import io.github.dostepnykampus.barrier.submission.content.SubmissionContent;
import io.github.dostepnykampus.barrier.submission.content.SubmissionFloor;
import io.github.dostepnykampus.barrier.submission.content.SubmissionKind;
import io.github.dostepnykampus.barrier.submission.content.SubmissionPlace;
import io.github.dostepnykampus.barrier.submission.content.SubmissionPoint;
import io.github.dostepnykampus.building.api.KnownBuildings;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy odczytu aktywnych barier przez {@link ActiveBarrierReading}.
 *
 * @since 0.1.0
 */
final class ActiveBarrierReadingTest {

    /** Punkt kampusu używany w testowych zgłoszeniach. */
    private static final SubmissionPoint POINT = new SubmissionPoint(51.1079d, 17.0622d);

    /** Przykładowa chwila utworzenia i przyjęcia. */
    private static final Instant MOMENT = Instant.parse("2026-11-01T10:00:00Z");

    /** Przykładowy identyfikator zdjęcia. */
    private static final List<UUID> PHOTOS = List.of(
        UUID.fromString("00000000-0000-0000-0000-000000000011")
    );

    @Test
    void filtersRemovedAndMarkingAndMapsActiveBarrier() {
        final UUID active = UUID.fromString("00000000-0000-0000-0000-000000000001");
        Assertions.assertEquals(
            List.of(
                new ActiveBarriers.Barrier(
                    active, "E-1", "2 piętro", "VERTICAL", "TB-12", 3,
                    "Awaria windy", ActiveBarrierReadingTest.MOMENT
                )
            ),
            new ActiveBarrierReading(
                new StubFinder(
                    List.of(
                        ActiveBarrierReadingTest.precise(active, "E-1", "F-2", 2, false),
                        ActiveBarrierReadingTest.precise(
                            UUID.fromString("00000000-0000-0000-0000-000000000002"),
                            "E-1", "F-2", 2, true
                        ),
                        ActiveBarrierReadingTest.marking(
                            UUID.fromString("00000000-0000-0000-0000-000000000003")
                        )
                    )
                ),
                new KnownBuildings() {
                    @Override
                    public boolean known(final String symbol) {
                        return true;
                    }

                    @Override
                    public Optional<String> floorLabel(
                        final @Nullable String symbol, final @Nullable String id
                    ) {
                        return Optional.of("2 piętro");
                    }
                }
            ).byBuilding("C-13"),
            "Aktywna bariera nie została poprawnie przefiltrowana albo zmapowana"
        );
    }

    @Test
    void mapsQuickBarrierOptionalFieldsToEmptyAndZero() {
        final UUID quick = UUID.fromString("00000000-0000-0000-0000-000000000004");
        Assertions.assertEquals(
            List.of(
                new ActiveBarriers.Barrier(
                    quick, "", "", "VERTICAL", "", 0, "", ActiveBarrierReadingTest.MOMENT
                )
            ),
            new ActiveBarrierReading(
                new StubFinder(
                    List.of(
                        new Submission(
                            quick, 1, SubmissionStatus.ACCEPTED, ActiveBarrierReadingTest.MOMENT,
                            new SubmissionContent(
                                SubmissionKind.QUICK,
                                new SubmissionPlace(
                                    ActiveBarrierReadingTest.POINT, null, false, "C-13", null
                                ),
                                new BarrierDetails(BarrierGroup.VERTICAL, null, null, null, false),
                                null, null, null, ActiveBarrierReadingTest.PHOTOS
                            ),
                            ActiveBarrierReadingTest.MOMENT
                        )
                    )
                ),
                symbol -> true
            ).byBuilding("C-13"),
            "Brakujące pola szybkiego zgłoszenia powinny mapować się na pusty napis i zero"
        );
    }

    @Test
    void fallsBackToNumericFloorWhenLabelIsMissing() {
        Assertions.assertEquals(
            "3",
            new ActiveBarrierReading(
                new StubFinder(
                    List.of(
                        ActiveBarrierReadingTest.precise(
                            UUID.fromString("00000000-0000-0000-0000-000000000005"),
                            "E-2", null, 3, false
                        )
                    )
                ),
                symbol -> true
            ).byBuilding("C-13").getFirst().floor(),
            "Brak etykiety piętra powinien cofać się do numeru piętra"
        );
    }

    private static Submission precise(
        final UUID id, final String entrance, final @Nullable String floor,
        final int number, final boolean removed
    ) {
        final UUID repl;
        if (removed) {
            repl = UUID.fromString("00000000-0000-0000-0000-000000000099");
        } else {
            repl = null;
        }
        return new Submission(
            id, 1, SubmissionStatus.ACCEPTED, ActiveBarrierReadingTest.MOMENT,
            new SubmissionContent(
                SubmissionKind.PRECISE,
                new SubmissionPlace(
                    ActiveBarrierReadingTest.POINT, 5.0d, false, "C-13",
                    new SubmissionFloor(floor, number, false)
                ),
                new BarrierDetails(
                    BarrierGroup.VERTICAL, new BarrierType(12), 3, "Awaria windy", removed
                ),
                entrance, null, repl, ActiveBarrierReadingTest.PHOTOS
            ),
            ActiveBarrierReadingTest.MOMENT
        );
    }

    private static Submission marking(final UUID id) {
        return new Submission(
            id, 1, SubmissionStatus.ACCEPTED, ActiveBarrierReadingTest.MOMENT,
            new SubmissionContent(
                SubmissionKind.ENTRANCE_MARKING,
                new SubmissionPlace(ActiveBarrierReadingTest.POINT, 5.0d, false, "C-13", null),
                new BarrierDetails(null, null, null, null, false),
                "E-1", NewEntranceMarking.ACCESSIBLE, null, ActiveBarrierReadingTest.PHOTOS
            ),
            ActiveBarrierReadingTest.MOMENT
        );
    }

    /**
     * Atrapa {@link SubmissionFinder} zwracająca zadaną listę zgłoszeń.
     *
     * @param items Lista zgłoszeń
     * @since 0.1.0
     */
    private record StubFinder(List<Submission> items) implements SubmissionFinder {

        @Override
        public Optional<Submission> find(final UUID id) {
            return Optional.empty();
        }

        @Override
        public Optional<Submission> visible(final UUID id, final Reader rdr) {
            return Optional.empty();
        }

        @Override
        public boolean foreign(final UUID id, final String acc) {
            return false;
        }

        @Override
        public boolean authorOnly(final UUID id, final String acc) {
            return false;
        }

        @Override
        public List<Submission> list(final SubmissionQuery query) {
            return this.items;
        }

        @Override
        public List<Submission> own(final String acc, final SubmissionQuery qry) {
            return List.of();
        }

        @Override
        public List<SubmissionChange> changedSince(final Instant since, final String acc) {
            return List.of();
        }
    }
}
