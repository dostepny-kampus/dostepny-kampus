/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.policy;

import io.github.dostepnykampus.dialogue.domain.ClientAction;
import io.github.dostepnykampus.dialogue.domain.DialogSession;
import io.github.dostepnykampus.dialogue.domain.DialogState;
import io.github.dostepnykampus.dialogue.emotion.ResponseTone;
import io.github.dostepnykampus.dialogue.emotion.RuleEmotionDetector;
import io.github.dostepnykampus.dialogue.nlu.UtteranceParser;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy routingu intencji, anafory budynku, pamięci emocji i strażnika logowania
 * ({@link DialogPolicy}).
 *
 * <p>Wymagania: US4.2, US4.3, US19.2, US19.3, US19.4, US19.5</p>
 *
 * @since 0.1.0
 */
final class DialogPolicyTest {

    /** Parser skonfigurowany dla testowych symboli budynków PWr. */
    private static final UtteranceParser PARSER = new UtteranceParser(
        Set.of("A-1", "C-13", "D-21")
    );

    /** Detektor emocji używany w scenariuszach polityki. */
    private static final RuleEmotionDetector EMOTION = new RuleEmotionDetector();

    /** Badana polityka dialogu. */
    private static final DialogPolicy POLICY = new DialogPolicy();

    @Test
    void preservesAnaphoraEmotionMemoryAndSignInGuardAcrossQueries() {
        final DialogSession guest = new DialogSession(
            UUID.fromString("66666666-6666-6666-6666-666666666666"), ""
        );
        final TurnDecision open = DialogPolicyTest.turn(
            guest, "Super, znowu awaria — pokaż C-13", 0.80d, false
        );
        final TurnDecision lift = DialogPolicyTest.turn(
            open.session(), "A czy jest tam winda?", 0.95d, false
        );
        Assertions.assertEquals(
            List.of(
                ResponseTone.CALM,
                "C-13",
                PromptTopic.FIND_ENTRANCE,
                PromptTopic.CHECK_BARRIERS,
                "329",
                PromptTopic.NEED_BUILDING,
                PromptTopic.NEED_BUILDING,
                new ClientAction.RequireSignIn(),
                new ClientAction.OpenHelp(),
                PromptTopic.OUT_OF_SCOPE,
                DialogState.REPAIR
            ),
            List.of(
                lift.tone(),
                lift.target(),
                DialogPolicyTest.turn(
                    lift.session(), "Gdzie jest bezprogowe wejście?", 0.95d, false
                ).topic(),
                DialogPolicyTest.turn(
                    lift.session(), "Czy są tam jakieś bariery?", 0.95d, false
                ).topic(),
                DialogPolicyTest.turn(
                    lift.session(), "Gdzie jest sala 329?", 0.95d, false
                ).target(),
                DialogPolicyTest.turn(guest, "Gdzie jest sala 329?", 0.95d, false).topic(),
                DialogPolicyTest.turn(
                    guest, "Gdzie jest bezprogowe wejście?", 0.95d, false
                ).topic(),
                DialogPolicyTest.turn(
                    open.session(), "Zgłoś barierę: nie działa winda", 0.95d, false
                ).action(),
                DialogPolicyTest.turn(guest, "Pomoc", 0.95d, false).action(),
                DialogPolicyTest.turn(guest, "Jak dojechać tramwajem?", 0.95d, false).topic(),
                DialogPolicyTest.turn(guest, "Pokaż C-13", 0.30d, false).state()
            ),
            "Polityka powinna zachować anaforę budynku, pamięć tonu i strażnika logowania"
        );
    }

    @Test
    void guidesSignedInUserThroughReportDraftPhotoAndConfirmation() {
        final DialogSession user = new DialogSession(
            UUID.fromString("77777777-7777-7777-7777-777777777777"), "user-1"
        );
        final TurnDecision draft = DialogPolicyTest.turn(user, "Zgłoś w C-13", 0.95d, true);
        final TurnDecision photo = DialogPolicyTest.turn(
            draft.session(), "Nie działa winda", 0.95d, true
        );
        Assertions.assertEquals(
            List.of(
                PromptTopic.REPORT_BARRIER,
                new ClientAction.RequestPhoto("C-13", "VERTICAL"),
                new ClientAction.SaveQuickReport("C-13", "VERTICAL", "tak wyslij"),
                new ClientAction.StayInSheet(),
                PromptTopic.REJECTED
            ),
            List.of(
                draft.topic(),
                photo.action(),
                DialogPolicyTest.turn(photo.session(), "Tak, wyślij", 0.95d, true).action(),
                DialogPolicyTest.turn(user, "Tak", 0.95d, true).action(),
                DialogPolicyTest.turn(user, "Nie, dziękuję", 0.95d, true).topic()
            ),
            "Zalogowany użytkownik powinien przejść ścieżkę szkicu, zdjęcia i zapisu zgłoszenia"
        );
    }

    private static TurnDecision turn(
        final DialogSession session, final String text,
        final double confidence, final boolean signedin
    ) {
        return DialogPolicyTest.POLICY.decide(
            session,
            new TurnInput(
                DialogPolicyTest.PARSER.parse(text),
                DialogPolicyTest.EMOTION.detect(text),
                confidence,
                signedin
            )
        );
    }
}
