/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.application;

import io.github.dostepnykampus.building.api.CampusGuidance;
import io.github.dostepnykampus.dialogue.domain.ClientAction;
import io.github.dostepnykampus.dialogue.domain.DialogSession;
import io.github.dostepnykampus.dialogue.domain.SessionStore;
import io.github.dostepnykampus.dialogue.emotion.RuleEmotionDetector;
import io.github.dostepnykampus.speech.api.AsrOutcome;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy serwisu orkiestrującego tury dialogu, syntezę audio oraz reset rozmowy
 * ({@link DialogueService}).
 *
 * @since 0.1.0
 */
final class DialogueServiceTest {

    @Test
    void processesAudioAndTextTurnsSynthesizesWhenRequestedAndTracksHistory() {
        final DialogueService service = new DialogueService(
            new TranscriptResolver(
                wav -> new AsrOutcome.Transcribed("Czy przed C-13 są bariery?", 0.94d, 0.04d)
            ),
            new DialogueServiceTest.InMemoryStore(),
            new RuleEmotionDetector()::detect,
            new CampusFactsReader(new DialogueServiceTest.StubGuidance(), symbol -> List.of()),
            text -> new byte[] {82, 73, 70, 70}
        );
        final UUID id = UUID.fromString("99999999-9999-9999-9999-999999999999");
        final TurnOutcome voice = service.process(
            new TurnCommand(id, "user-1", true, "", true, new TurnSource.Audio(new byte[] {1}))
        );
        final TurnOutcome text = service.process(
            new TurnCommand(
                id, "user-1", true, "", false, new TurnSource.Text("A czy działa tam winda?")
            )
        );
        final int count = service.current("user-1").orElseThrow().history().size();
        service.reset("user-1");
        Assertions.assertEquals(
            List.of(
                "Czy przed C-13 są bariery?", "UklGRg==", "",
                new ClientAction.FocusBuilding("C-13"), 2, false
            ),
            List.of(
                voice.transcript(), voice.audio(), text.audio(),
                text.action(), count, service.current("user-1").isPresent()
            ),
            "Serwis powinien obsłużyć audio z syntezą, anaforę tekstu, historię i reset rozmowy"
        );
    }

    @Test
    void seedsScreenBuildingAndBlocksGuestReport() {
        final DialogueService service = new DialogueService(
            new TranscriptResolver(wav -> new AsrOutcome.Silence()),
            new DialogueServiceTest.InMemoryStore(),
            new RuleEmotionDetector()::detect,
            new CampusFactsReader(new DialogueServiceTest.StubGuidance(), symbol -> List.of()),
            text -> new byte[0]
        );
        Assertions.assertEquals(
            List.of(new ClientAction.FocusBuilding("C-13"), new ClientAction.RequireSignIn()),
            List.of(
                service.process(
                    new TurnCommand(
                        UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"),
                        "", false, "C-13", false, new TurnSource.Text("Czy są bariery?")
                    )
                ).action(),
                service.process(
                    new TurnCommand(
                        UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"),
                        "", false, "C-13", false, new TurnSource.Text("Zgłoś uszkodzoną windę")
                    )
                ).action()
            ),
            "Serwis powinien przejąć budynek ekranu i wymagać logowania przy zgłoszeniu gościa"
        );
    }

    /**
     * Prosty pamięciowy magazyn sesji używany wyłącznie w teście jednostkowym.
     *
     * @since 0.1.0
     */
    private static final class InMemoryStore implements SessionStore {

        /** Mapa sesji po identyfikatorze. */
        private final Map<UUID, DialogSession> data = new HashMap<>(0);

        /** Indeks aktywnych sesji zalogowanych kont. */
        private final Map<String, UUID> active = new HashMap<>(0);

        @Override
        public Optional<DialogSession> find(final UUID id, final String owner) {
            return Optional.ofNullable(this.data.get(id)).filter(item -> item.ownedBy(owner));
        }

        @Override
        public Optional<DialogSession> current(final String owner) {
            return Optional.ofNullable(this.active.get(owner))
                .flatMap(id -> this.find(id, owner));
        }

        @Override
        public DialogSession update(
            final UUID id, final String owner, final UnaryOperator<DialogSession> step
        ) {
            final DialogSession next = step.apply(
                this.find(id, owner).orElseGet(() -> new DialogSession(id, owner))
            );
            this.data.put(next.id(), next);
            if (!owner.isEmpty()) {
                this.active.put(owner, next.id());
            }
            return next;
        }

        @Override
        public void reset(final String owner) {
            Optional.ofNullable(this.active.remove(owner)).ifPresent(this.data::remove);
        }
    }

    /**
     * Minimalny zamiennik {@link CampusGuidance} dla testu serwisu dialogu.
     *
     * @since 0.1.0
     */
    private static final class StubGuidance implements CampusGuidance {

        @Override
        public Set<String> symbols() {
            return Set.of("C-13");
        }

        @Override
        public Optional<BuildingSummary> building(final String symbol) {
            return Optional.of(new BuildingSummary(symbol, symbol));
        }

        @Override
        public Optional<EntranceView> entrance(
            final String symbol, final Map<String, Integer> severities
        ) {
            return Optional.empty();
        }

        @Override
        public List<RoomMatch> rooms(final String symbol, final String number) {
            return List.of();
        }

        @Override
        public List<Facility> facilities(final String symbol) {
            return List.of(new LiftStop("s-1", "L0", "Parter"));
        }
    }
}
