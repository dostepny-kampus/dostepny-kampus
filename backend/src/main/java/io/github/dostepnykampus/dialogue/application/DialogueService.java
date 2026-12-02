/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.application;

import io.github.dostepnykampus.dialogue.domain.DialogSession;
import io.github.dostepnykampus.dialogue.domain.SessionStore;
import io.github.dostepnykampus.dialogue.domain.SpeechSynthesis;
import io.github.dostepnykampus.dialogue.emotion.EmotionDetector;
import io.github.dostepnykampus.dialogue.nlg.GeneratedReply;
import io.github.dostepnykampus.dialogue.nlg.ResponseGenerator;
import io.github.dostepnykampus.dialogue.nlu.UtteranceParser;
import io.github.dostepnykampus.dialogue.policy.DialogPolicy;
import io.github.dostepnykampus.dialogue.policy.TurnDecision;
import io.github.dostepnykampus.dialogue.policy.TurnInput;
import java.util.Base64;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Service;

/**
 * Główny serwis orkiestrujący pojedynczą turę dialogu, odczyt bieżącej historii rozmowy
 * oraz jej czyszczenie bez przenoszenia logiki do warstwy sieciowej.
 *
 * <p>Wymagania: US4.2, US4.3, US18.2, US19.1, BR-8, BR-25, NFR-42, NFR-57</p>
 *
 * @since 0.1.0
 */
@Service
public final class DialogueService {

    /** Resolver tekstu albo nagrania WAV. */
    private final TranscriptResolver transcripts;

    /** Magazyn sesji i historii bieżącej rozmowy. */
    private final SessionStore sessions;

    /** Detektor emocji wypowiedzi. */
    private final EmotionDetector emotions;

    /** Czytnik faktów kampusu z modułów building i barrier. */
    private final CampusFactsReader facts;

    /** Port syntezy mowy WAV (Piper). */
    private final SpeechSynthesis synthesis;

    /**
     * Tworzy serwis orkiestrujący silnik dialogu.
     *
     * @param transcripts Resolver transkrypcji mowy i tekstu
     * @param sessions Magazyn sesji dialogowych
     * @param emotions Detektor emocji
     * @param facts Czytnik faktów kampusu
     * @param synthesis Port syntezy mowy
     */
    DialogueService(
        final TranscriptResolver transcripts, final SessionStore sessions,
        final EmotionDetector emotions, final CampusFactsReader facts,
        final SpeechSynthesis synthesis
    ) {
        this.transcripts = transcripts;
        this.sessions = sessions;
        this.emotions = emotions;
        this.facts = facts;
        this.synthesis = synthesis;
    }

    /**
     * Przetwarza jedną turę dialogu i zwraca kompletną odpowiedź wraz z opcjonalnym audio WAV.
     *
     * @param command Zlecenie tury dialogu z warstwy sieciowej
     * @return Kompletny wynik tury dialogu
     */
    public TurnOutcome process(final TurnCommand command) {
        final TranscriptResolver.Resolved heard = this.transcripts.resolve(command.source());
        final CampusFactsReader.Enriched enriched = this.facts.enrich(
            this.evaluate(command, heard)
        );
        final GeneratedReply reply = new ResponseGenerator().reply(
            enriched.decision(), enriched.facts()
        );
        return new TurnOutcome(
            this.remember(enriched.decision(), heard.text(), reply.reply()).id(),
            heard.text(), reply, this.audioFor(command.wantaudio(), reply.tts()),
            enriched.decision().tone(), enriched.decision().state(),
            enriched.decision().chips(), enriched.decision().action()
        );
    }

    /**
     * Zwraca bieżącą rozmowę zalogowanego użytkownika.
     *
     * @param owner Identyfikator konta z tokenu JWT albo pusty napis dla gościa
     * @return Aktywna sesja z historią albo pusty wynik
     */
    public Optional<DialogSession> current(final String owner) {
        return this.sessions.current(owner);
    }

    /**
     * Czyści bieżącą rozmowę użytkownika („Nowa rozmowa”).
     *
     * @param owner Identyfikator konta z tokenu JWT albo pusty napis dla gościa
     */
    public void reset(final String owner) {
        this.sessions.reset(owner);
    }

    private TurnDecision evaluate(
        final TurnCommand command, final TranscriptResolver.Resolved heard
    ) {
        final TurnInput input = new TurnInput(
            new UtteranceParser(this.facts.symbols()).parse(heard.text()),
            this.emotions.detect(heard.text()),
            heard.confidence(),
            command.signedin()
        );
        final AtomicReference<TurnDecision> holder = new AtomicReference<>();
        this.sessions.update(
            command.session(),
            command.owner(),
            current -> {
                final TurnDecision decided = new DialogPolicy().decide(
                    DialogueService.seedScreen(current, command.screen()), input
                );
                holder.set(decided);
                return decided.session();
            }
        );
        return Objects.requireNonNull(holder.get());
    }

    private DialogSession remember(
        final TurnDecision decision, final String user, final String reply
    ) {
        return this.sessions.update(
            decision.session().id(),
            decision.session().owner(),
            current -> current.withExchange(user, reply)
        );
    }

    private String audioFor(final boolean wanted, final String tts) {
        final String result;
        if (wanted) {
            final byte[] wav = this.synthesis.synthesize(tts);
            if (wav.length == 0) {
                result = "";
            } else {
                result = Base64.getEncoder().encodeToString(wav);
            }
        } else {
            result = "";
        }
        return result;
    }

    private static DialogSession seedScreen(final DialogSession session, final String screen) {
        final DialogSession result;
        if (session.building().isEmpty() && !screen.isEmpty()) {
            result = session.withBuilding(screen);
        } else {
            result = session;
        }
        return result;
    }
}
