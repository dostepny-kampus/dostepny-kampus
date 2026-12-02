/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlg;

import io.github.dostepnykampus.dialogue.domain.ClientAction;
import io.github.dostepnykampus.dialogue.domain.DialogSession;
import io.github.dostepnykampus.dialogue.domain.DialogState;
import io.github.dostepnykampus.dialogue.emotion.ResponseTone;
import io.github.dostepnykampus.dialogue.policy.PromptTopic;
import io.github.dostepnykampus.dialogue.policy.TurnDecision;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy generatora polskich odpowiedzi asystenta, tonów emocjonalnych oraz słownika użytkownika.
 *
 * @since 0.1.0
 */
final class ResponseGeneratorTest {

    /** Zakazany żargon techniczny ze słownika użytkownika. */
    private static final List<String> FORBIDDEN = List.of(
        "synchronizacj", "offline", "gnss", "gps", "serwer",
        "zgłoszeni", "weryfikacj", "karta budynku", "obchód", "tyflograf"
    );

    @Test
    void generatesTtsPairAndTonesForQueriesAndFacts() {
        final ResponseGenerator gen = new ResponseGenerator();
        final GeneratedReply ent = gen.reply(
            ResponseGeneratorTest.decision(
                PromptTopic.FIND_ENTRANCE, ResponseTone.NEUTRAL, "C-13", "C-13", List.of()
            )
        );
        final GeneratedReply calm = gen.reply(
            ResponseGeneratorTest.decision(
                PromptTopic.CHECK_BARRIERS, ResponseTone.CALM, "A-1", "A-1", List.of()
            ),
            new ReplyFacts("A-1", "W bud. A-1 jest 1 aktywna bariera przy ul. Wyspiańskiego.")
        );
        final GeneratedReply warm = gen.reply(
            ResponseGeneratorTest.decision(
                PromptTopic.OUT_OF_SCOPE, ResponseTone.REASSURING, "", "", List.of()
            )
        );
        Assertions.assertEquals(
            List.of(
                "Pokazujemy polecane wejście do budynku C-13.",
                "Pokazujemy polecane wejście do budynku ce trzynaście.",
                "Rozumiem, że to utrudnia poruszanie się. ".concat(
                    "W bud. A-1 jest 1 aktywna bariera przy ul. Wyspiańskiego."
                ),
                "Rozumiem, że to utrudnia poruszanie się. ".concat(
                    "W budynek a jeden jest 1 aktywna bariera przy ulica Wyspiańskiego."
                ),
                "Spokojnie, przejdziemy przez to krok po kroku. ".concat(
                    "Pomagamy w poruszaniu się po kampusie PWr: "
                ).concat("pytaj o wejścia, sale, windy lub bariery."),
                "Spokojnie, przejdziemy przez to krok po kroku. ".concat(
                    "Pomagamy w poruszaniu się po kampusie Politechnika Wrocławska: "
                ).concat("pytaj o wejścia, sale, windy lub bariery.")
            ),
            List.of(ent.reply(), ent.tts(), calm.reply(), calm.tts(), warm.reply(), warm.tts()),
            "Generator powinien tworzyć parę tekst-TTS z właściwym tonem i rozwinięciem skrótów"
        );
    }

    @Test
    void coversSpecialTopicsEmptyFallbacksAndBuildingOverride() {
        final ResponseGenerator gen = new ResponseGenerator();
        Assertions.assertEquals(
            List.of(
                "Czy masz na myśli „C-13”?",
                "Czy dobrze Cię zrozumieliśmy?",
                "Wybierz proszę: C-13, C-3.",
                "Które miejsce na kampusie masz na myśli?",
                "Pokazujemy salę 1.14 w budynku D-20.",
                "Podaj proszę numer sali, której szukasz.",
                "Wskaż proszę budynek na mapie.",
                "Otwieramy prosty formularz bariery, żebyś mógł dokończyć."
            ),
            List.of(
                ResponseGeneratorTest.text(gen, PromptTopic.CONFIRM_SLOT, "", "C-13", List.of()),
                ResponseGeneratorTest.text(gen, PromptTopic.CONFIRM_SLOT, "", "", List.of()),
                ResponseGeneratorTest.text(
                    gen, PromptTopic.DISAMBIGUATE, "", "", List.of("C-13", "C-3")
                ),
                ResponseGeneratorTest.text(gen, PromptTopic.DISAMBIGUATE, "", "", List.of()),
                gen.reply(
                    ResponseGeneratorTest.decision(
                        PromptTopic.FIND_ROOM, ResponseTone.NEUTRAL, "C-13", "1.14", List.of()
                    ),
                    new ReplyFacts("D-20", "")
                ).reply(),
                ResponseGeneratorTest.text(gen, PromptTopic.FIND_ROOM, "C-13", "", List.of()),
                ResponseGeneratorTest.text(gen, PromptTopic.OPEN_BUILDING, "", "", List.of()),
                ResponseGeneratorTest.text(gen, PromptTopic.FALLBACK_FORM, "", "", List.of())
            ),
            "Tematy specjalne i ścieżki bez budynku powinny zwrócić poprawne komunikaty"
        );
    }

    @Test
    void enforcesUserVocabularyAndTwoSentenceLimitAcrossAllTopicsAndTones() {
        final ResponseGenerator gen = new ResponseGenerator();
        final List<String> problems = new ArrayList<>(0);
        for (final PromptTopic topic : PromptTopic.values()) {
            ResponseGeneratorTest.auditTopic(gen, topic, problems);
        }
        Assertions.assertEquals(
            List.of(), problems, "Wszystkie komunikaty muszą spełniać słownik użytkownika"
        );
    }

    private static void auditTopic(
        final ResponseGenerator gen, final PromptTopic topic, final List<String> problems
    ) {
        for (final ResponseTone tone : ResponseTone.values()) {
            final String reply = gen.reply(
                ResponseGeneratorTest.decision(topic, tone, "C-13", "329A", List.of("C-13"))
            ).reply();
            final String lower = reply.toLowerCase(Locale.ROOT);
            final long dots = reply.chars().filter(ch -> ch == '.' || ch == '?').count();
            final boolean bad = ResponseGeneratorTest.FORBIDDEN.stream().anyMatch(lower::contains);
            if (reply.isBlank() || bad || dots < 1 || dots > 2) {
                problems.add(String.format("%s/%s: %s", topic, tone, reply));
            }
        }
    }

    private static String text(
        final ResponseGenerator gen, final PromptTopic topic,
        final String building, final String target, final List<String> chips
    ) {
        return gen.reply(
            ResponseGeneratorTest.decision(topic, ResponseTone.NEUTRAL, building, target, chips)
        ).reply();
    }

    private static TurnDecision decision(
        final PromptTopic topic, final ResponseTone tone,
        final String building, final String target, final List<String> chips
    ) {
        final DialogSession base = new DialogSession(UUID.randomUUID(), "");
        final DialogSession session;
        if (building.isEmpty()) {
            session = base;
        } else {
            session = base.withBuilding(building);
        }
        return new TurnDecision(
            session, DialogState.LISTENING, new ClientAction.StayInSheet(),
            tone, topic, target, chips
        );
    }
}
