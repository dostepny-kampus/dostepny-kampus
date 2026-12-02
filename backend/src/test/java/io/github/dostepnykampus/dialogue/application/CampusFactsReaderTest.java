/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.application;

import io.github.dostepnykampus.barrier.api.ActiveBarriers;
import io.github.dostepnykampus.building.api.CampusGuidance;
import io.github.dostepnykampus.dialogue.domain.ClientAction;
import io.github.dostepnykampus.dialogue.domain.DialogSession;
import io.github.dostepnykampus.dialogue.domain.DialogState;
import io.github.dostepnykampus.dialogue.emotion.ResponseTone;
import io.github.dostepnykampus.dialogue.policy.PromptTopic;
import io.github.dostepnykampus.dialogue.policy.TurnDecision;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy wzbogacania decyzji dialogu faktami kampusu ({@link CampusFactsReader}).
 *
 * @since 0.1.0
 */
final class CampusFactsReaderTest {

    @Test
    void enrichesEntranceRoomBarriersAndFacilitiesFromCampusPorts() {
        final CampusFactsReader reader = new CampusFactsReader(
            new CampusFactsReaderTest.FakeGuidance(),
            symbol -> List.of(
                new ActiveBarriers.Barrier(
                    UUID.fromString("77777777-7777-7777-7777-777777777777"),
                    "e-1", "0", "VERTICAL", "LIFT", 3, "Awaria", Instant.EPOCH
                )
            )
        );
        final CampusFactsReader.Enriched ent = reader.enrich(
            CampusFactsReaderTest.decision(PromptTopic.FIND_ENTRANCE, "C-13", "C-13")
        );
        final CampusFactsReader.Enriched room = reader.enrich(
            CampusFactsReaderTest.decision(PromptTopic.FIND_ROOM, "C-13", "1.14")
        );
        Assertions.assertEquals(
            List.of(
                new ClientAction.OpenEntrance("C-13", "e-2"),
                "Polecamy wejście „Od południa” do budynku C-13.",
                new ClientAction.OpenRoomCard("C-13", "r-14", "1.14"),
                "Sala 1.14 w budynku C-13 znajduje się na poziomie 1 piętro.",
                "W budynku C-13 liczba aktywnych barier wynosi 1.",
                "W budynku C-13: jest winda, jest dostępna toaleta."
            ),
            List.of(
                ent.decision().action(),
                ent.facts().detail(),
                room.decision().action(),
                room.facts().detail(),
                reader.enrich(
                    CampusFactsReaderTest.decision(PromptTopic.CHECK_BARRIERS, "C-13", "C-13")
                ).facts().detail(),
                reader.enrich(
                    CampusFactsReaderTest.decision(PromptTopic.CHECK_FACILITY, "C-13", "C-13")
                ).facts().detail()
            ),
            "Czytnik powinien wzbogacić decyzję o wejście BR-25, salę, bariery i wyposażenie"
        );
    }

    private static TurnDecision decision(
        final PromptTopic topic, final String building, final String target
    ) {
        return new TurnDecision(
            new DialogSession(UUID.fromString("88888888-8888-8888-8888-888888888888"), "")
                .withBuilding(building),
            DialogState.COMPLETED, new ClientAction.OpenBuildingCard(building),
            ResponseTone.NEUTRAL, topic, target, List.of()
        );
    }

    /**
     * Prosty zamiennik publicznego API wskazówek budynkowych na potrzeby testu.
     *
     * @since 0.1.0
     */
    private static final class FakeGuidance implements CampusGuidance {

        @Override
        public Set<String> symbols() {
            return Set.of("C-13", "A-1");
        }

        @Override
        public Optional<BuildingSummary> building(final String symbol) {
            return Optional.of(new BuildingSummary(symbol, symbol));
        }

        @Override
        public Optional<EntranceView> entrance(
            final String symbol, final Map<String, Integer> severities
        ) {
            final EntranceView chosen;
            if (severities.containsKey("e-1")) {
                chosen = new EntranceView("e-2", "Od południa");
            } else {
                chosen = new EntranceView("e-1", "Główne");
            }
            return Optional.of(chosen);
        }

        @Override
        public List<RoomMatch> rooms(final String symbol, final String number) {
            return List.of(new RoomMatch("r-14", number, "L1", "1 piętro"));
        }

        @Override
        public List<Facility> facilities(final String symbol) {
            return List.of(
                new LiftStop("shaft-1", "L0", "Parter"),
                new ToiletFloor("L0", "Parter", true)
            );
        }
    }
}
