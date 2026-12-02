/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.application;

import io.github.dostepnykampus.barrier.api.ActiveBarriers;
import io.github.dostepnykampus.building.api.CampusGuidance;
import io.github.dostepnykampus.dialogue.domain.ClientAction;
import io.github.dostepnykampus.dialogue.nlg.ReplyFacts;
import io.github.dostepnykampus.dialogue.policy.TurnDecision;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Wzbogaca decyzję polityki dialogu o fakty z odczytu budynków i aktywnych barier
 * (zalecane wejście, sala na piętrze, windy, toalety oraz liczba barier).
 *
 * <p>Wymagania: BR-25, US18.1, US18.2, NFR-42</p>
 *
 * @since 0.1.0
 */
@Component
final class CampusFactsReader {

    /** Publiczne API wskazówek budynkowych. */
    private final CampusGuidance guidance;

    /** Publiczne API aktywnych barier. */
    private final ActiveBarriers barriers;

    /**
     * Tworzy odczyt faktów kampusu dla odpowiedzi asystenta.
     *
     * @param guidance Publiczne API wskazówek budynkowych
     * @param barriers Publiczne API aktywnych barier
     */
    CampusFactsReader(final CampusGuidance guidance, final ActiveBarriers barriers) {
        this.guidance = guidance;
        this.barriers = barriers;
    }

    /**
     * Zwraca zbiór znanych symboli budynków dla analizatora NLU.
     *
     * @return Zbiór symboli budynków kampusu
     */
    Set<String> symbols() {
        return this.guidance.symbols();
    }

    /**
     * Uzupełnia decyzję dialogu o dane z bazy i doprecyzowuje czynność klienta.
     *
     * @param decision Decyzja polityki dialogu
     * @return Wzbogacona decyzja oraz fakty domenowe dla generatora NLG
     */
    Enriched enrich(final TurnDecision decision) {
        final String symbol = decision.session().building();
        final Enriched result;
        if (symbol.isEmpty()) {
            result = new Enriched(decision, ReplyFacts.EMPTY);
        } else {
            result = switch (decision.topic()) {
                case FIND_ENTRANCE -> this.entrance(decision, symbol);
                case FIND_ROOM -> this.room(decision, symbol);
                case CHECK_BARRIERS -> this.barriers(decision, symbol);
                case CHECK_FACILITY -> this.facilities(decision, symbol);
                default -> new Enriched(decision, new ReplyFacts(symbol, ""));
            };
        }
        return result;
    }

    private Enriched entrance(final TurnDecision decision, final String symbol) {
        final Map<String, Integer> severities = new HashMap<>(0);
        for (final ActiveBarriers.Barrier item : this.barriers.byBuilding(symbol)) {
            if (!item.entrance().isEmpty()) {
                severities.merge(item.entrance(), item.severity(), Math::max);
            }
        }
        final Optional<CampusGuidance.EntranceView> found = this.guidance.entrance(
            symbol, severities
        );
        final Enriched result;
        if (found.isPresent()) {
            final CampusGuidance.EntranceView view = found.get();
            result = new Enriched(
                CampusFactsReader.withAction(
                    decision, new ClientAction.OpenEntrance(symbol, view.id())
                ),
                new ReplyFacts(
                    symbol,
                    String.format(
                        Locale.ROOT, "Polecamy wejście „%s” do budynku %s.", view.label(), symbol
                    )
                )
            );
        } else {
            result = new Enriched(decision, new ReplyFacts(symbol, ""));
        }
        return result;
    }

    private Enriched room(final TurnDecision decision, final String symbol) {
        final List<CampusGuidance.RoomMatch> found = this.guidance.rooms(symbol, decision.target());
        final Enriched result;
        if (decision.target().isEmpty() || found.isEmpty()) {
            result = new Enriched(decision, new ReplyFacts(symbol, ""));
        } else {
            final CampusGuidance.RoomMatch match = found.getFirst();
            result = new Enriched(
                CampusFactsReader.withAction(
                    decision,
                    new ClientAction.OpenRoomCard(symbol, match.id(), match.number())
                ),
                new ReplyFacts(
                    symbol,
                    String.format(
                        Locale.ROOT, "Sala %s w budynku %s znajduje się na poziomie %s.",
                        match.number(), symbol, match.floorLabel()
                    )
                )
            );
        }
        return result;
    }

    private Enriched barriers(final TurnDecision decision, final String symbol) {
        final int count = this.barriers.byBuilding(symbol).size();
        final String text;
        if (count == 0) {
            text = String.format(
                Locale.ROOT, "W budynku %s nie ma teraz aktywnych barier.", symbol
            );
        } else {
            text = String.format(
                Locale.ROOT, "W budynku %s liczba aktywnych barier wynosi %d.", symbol, count
            );
        }
        return new Enriched(
            CampusFactsReader.withAction(decision, new ClientAction.FocusBuilding(symbol)),
            new ReplyFacts(symbol, text)
        );
    }

    private Enriched facilities(final TurnDecision decision, final String symbol) {
        final List<CampusGuidance.Facility> list = this.guidance.facilities(symbol);
        return new Enriched(
            CampusFactsReader.withAction(decision, new ClientAction.FocusBuilding(symbol)),
            new ReplyFacts(
                symbol,
                String.format(
                    Locale.ROOT, "W budynku %s: %s, %s.",
                    symbol,
                    CampusFactsReader.label(
                        list.stream().anyMatch(CampusGuidance.LiftStop.class::isInstance),
                        "jest winda",
                        "brak danych o windzie"
                    ),
                    CampusFactsReader.label(
                        list.stream().anyMatch(
                            item -> item instanceof CampusGuidance.ToiletFloor floor
                                && floor.accessible()
                        ),
                        "jest dostępna toaleta",
                        "brak danych o dostępnej toalecie"
                    )
                )
            )
        );
    }

    private static String label(final boolean present, final String yes, final String absent) {
        final String result;
        if (present) {
            result = yes;
        } else {
            result = absent;
        }
        return result;
    }

    private static TurnDecision withAction(
        final TurnDecision base, final ClientAction action
    ) {
        return new TurnDecision(
            base.session(), base.state(), action, base.tone(),
            base.topic(), base.target(), base.chips()
        );
    }

    /**
     * Decyzja dialogu po wzbogaceniu o dane z bazy i gotowe fakty dla generatora odpowiedzi.
     *
     * @param decision Zaktualizowana decyzja tury
     * @param facts Fakty tekstowe dla generatora NLG
     * @since 0.1.0
     */
    record Enriched(TurnDecision decision, ReplyFacts facts) {
    }
}
