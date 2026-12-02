/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.specs;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.github.dostepnykampus.dialogue.domain.DialogSession;
import io.github.dostepnykampus.dialogue.emotion.RuleEmotionDetector;
import io.github.dostepnykampus.dialogue.nlu.UtteranceParser;
import io.github.dostepnykampus.dialogue.policy.DialogPolicy;
import io.github.dostepnykampus.dialogue.policy.TurnDecision;
import io.github.dostepnykampus.dialogue.policy.TurnInput;
import java.util.Set;
import java.util.UUID;

/**
 * Kroki przygotowania i wypowiedzi dla scenariuszy serwera z pliku
 * {@code specs/glos-zgloszenie-szybkie.feature} na polityce {@link DialogPolicy}.
 *
 * <p>Wymagania: US19.2, US19.3, US19.4, US19.5, BR-8</p>
 *
 * @since 0.1.0
 */
public final class VoiceQuickReportSteps {

    /** Parser wypowiedzi z katalogiem przykładowych budynków. */
    private static final UtteranceParser PARSER = new UtteranceParser(Set.of("A-1", "C-13"));

    /** Regułowy detektor emocji. */
    private static final RuleEmotionDetector EMOTION = new RuleEmotionDetector();

    /** Badana polityka dialogu. */
    private static final DialogPolicy POLICY = new DialogPolicy();

    /** Wysoka pewność transkrypcji dla rozpoznanej wypowiedzi. */
    private static final double HIGH_CONFIDENCE = 0.95d;

    /** Niska pewność transkrypcji dla nierozpoznanej wypowiedzi. */
    private static final double LOW_CONFIDENCE = 0.20d;

    /** Bieżący stan sesji rozmowy. */
    private DialogSession session;

    /** Ostatnia decyzja polityki. */
    private TurnDecision decision;

    /** Zachowany identyfikator zdjęcia między turami. */
    private String photo;

    /**
     * Tworzy pusty stan scenariusza dialogu głosowego.
     */
    public VoiceQuickReportSteps() {
        this.photo = "";
    }

    /** Rozpoczyna sesję zgłoszenia głosowego dla zalogowanego Odwiedzającego. */
    @Given("Odwiedzający zaczął zgłoszenie głosem")
    public void startedVoiceReport() {
        this.session = new DialogSession(UUID.randomUUID(), "odwiedzajacy").withBuilding("C-13");
    }

    /** Przygotowuje dialog z wybraną grupą barier i zrobionym zdjęciem. */
    @Given("^dialog ma grupę barier i zdjęcie(?: i pyta o wysłanie)?$")
    public void hasGroupAndPhoto() {
        this.session = new DialogSession(UUID.randomUUID(), "odwiedzajacy")
            .withDraft(new DialogSession.Draft("C-13", "VERTICAL"));
        this.photo = "zdjecie-1";
    }

    /** Przygotowuje dialog w dowolnym kroku zgłoszenia. */
    @Given("Odwiedzający jest w dowolnym kroku dialogu zgłoszenia głosem")
    public void inAnyReportStep() {
        this.hasGroupAndPhoto();
    }

    /**
     * Przetwarza wypowiedź albo odpowiedź użytkownika przez politykę dialogu.
     *
     * @param utterance Treść wypowiedzi użytkownika
     */
    @When("^(?:powie|odpowie) „(.+)”$")
    public void says(final String utterance) {
        this.turn(utterance, VoiceQuickReportSteps.HIGH_CONFIDENCE);
    }

    /** Użytkownik odmawia wysłania na pytaniu o potwierdzenie. */
    @When("aplikacja zapyta o wysłanie, a Odwiedzający odpowie „nie”")
    public void rejectsSending() {
        this.turn("nie", VoiceQuickReportSteps.HIGH_CONFIDENCE);
    }

    /** Użytkownik podaje nową grupę barier i potwierdza wysłanie. */
    @When("poda nową grupę i odpowie „tak”")
    public void givesNewGroupAndConfirms() {
        this.turn("Zgłoś za wąskie drzwi", VoiceQuickReportSteps.HIGH_CONFIDENCE);
        this.turn("tak", VoiceQuickReportSteps.HIGH_CONFIDENCE);
    }

    /** Symuluje dwie nierozpoznane wypowiedzi z rzędu. */
    @When("Odwiedzający dwa razy odpowie czymś, czego aplikacja nie rozpozna")
    public void failsRecognitionTwice() {
        this.turn("niezrozumiały szum", VoiceQuickReportSteps.LOW_CONFIDENCE);
        this.turn("kolejny szum", VoiceQuickReportSteps.LOW_CONFIDENCE);
    }

    /**
     * Zwraca ostatnią decyzję polityki w bieżącym scenariuszu.
     *
     * @return Ostatnia decyzja polityki
     */
    TurnDecision lastDecision() {
        return this.decision;
    }

    /**
     * Zwraca identyfikator zachowanego zdjęcia.
     *
     * @return Identyfikator zdjęcia albo pusty napis
     */
    String currentPhoto() {
        return this.photo;
    }

    private void turn(final String utterance, final double confidence) {
        this.decision = VoiceQuickReportSteps.POLICY.decide(
            this.session,
            new TurnInput(
                VoiceQuickReportSteps.PARSER.parse(utterance),
                VoiceQuickReportSteps.EMOTION.detect(utterance),
                confidence,
                true
            )
        );
        this.session = this.decision.session();
    }
}
