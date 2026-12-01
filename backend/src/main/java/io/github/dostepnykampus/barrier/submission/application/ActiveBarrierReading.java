/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.barrier.submission.application;

import io.github.dostepnykampus.barrier.api.ActiveBarriers;
import io.github.dostepnykampus.barrier.submission.Submission;
import io.github.dostepnykampus.barrier.submission.SubmissionFinder;
import io.github.dostepnykampus.barrier.submission.SubmissionQuery;
import io.github.dostepnykampus.barrier.submission.SubmissionStatus;
import io.github.dostepnykampus.barrier.submission.content.BarrierDetails;
import io.github.dostepnykampus.barrier.submission.content.BarrierGroup;
import io.github.dostepnykampus.barrier.submission.content.BarrierType;
import io.github.dostepnykampus.barrier.submission.content.SubmissionContent;
import io.github.dostepnykampus.barrier.submission.content.SubmissionFloor;
import io.github.dostepnykampus.barrier.submission.content.SubmissionKind;
import io.github.dostepnykampus.building.api.KnownBuildings;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

/**
 * Adapter {@link ActiveBarriers} oparty na {@link SubmissionFinder} i etykietach pięter.
 *
 * <p>Wymagania: BR-25, US8</p>
 *
 * @since 0.1.0
 */
@Service
public final class ActiveBarrierReading implements ActiveBarriers {

    /** Port odczytu zgłoszeń. */
    private final SubmissionFinder finder;

    /** Etykiety pięter budynku. */
    private final KnownBuildings floors;

    /**
     * Tworzy usługę odczytu aktywnych barier.
     *
     * @param finder Port odczytu zgłoszeń
     * @param floors Etykiety pięter
     */
    public ActiveBarrierReading(final SubmissionFinder finder, final KnownBuildings floors) {
        this.finder = finder;
        this.floors = floors;
    }

    @Override
    public List<ActiveBarriers.Barrier> byBuilding(final String symbol) {
        return this.finder
            .list(new SubmissionQuery(Set.of(SubmissionStatus.ACCEPTED), symbol, null))
            .stream()
            .filter(item -> !item.content().barrier().removed())
            .filter(item -> item.content().kind() != SubmissionKind.ENTRANCE_MARKING)
            .map(item -> this.toBarrier(symbol, item))
            .toList();
    }

    private ActiveBarriers.Barrier toBarrier(final String symbol, final Submission item) {
        final SubmissionContent body = item.content();
        final BarrierDetails info = body.barrier();
        return new ActiveBarriers.Barrier(
            item.id(),
            Objects.requireNonNullElse(body.entranceId(), ""),
            this.floorText(symbol, body.place().floor()),
            ActiveBarrierReading.groupName(info.group()),
            ActiveBarrierReading.typeCode(info.type()),
            Objects.requireNonNullElse(info.severity(), 0),
            Objects.requireNonNullElse(info.description(), ""),
            item.verification()
        );
    }

    private String floorText(final String symbol, final @Nullable SubmissionFloor floor) {
        final String text;
        if (floor == null) {
            text = "";
        } else {
            text = this.floors.floorLabel(symbol, floor.floorId())
                .orElseGet(() -> ActiveBarrierReading.floorNumber(floor.number()));
        }
        return text;
    }

    private static String floorNumber(final @Nullable Integer number) {
        final String text;
        if (number == null) {
            text = "";
        } else {
            text = number.toString();
        }
        return text;
    }

    private static String groupName(final @Nullable BarrierGroup group) {
        final String name;
        if (group == null) {
            name = "";
        } else {
            name = group.name();
        }
        return name;
    }

    private static String typeCode(final @Nullable BarrierType type) {
        final String code;
        if (type == null) {
            code = "";
        } else {
            code = String.format("TB-%d", type.number());
        }
        return code;
    }
}
