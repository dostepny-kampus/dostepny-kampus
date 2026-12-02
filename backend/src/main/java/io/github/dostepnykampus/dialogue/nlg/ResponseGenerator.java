/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlg;

import io.github.dostepnykampus.dialogue.emotion.ResponseTone;
import io.github.dostepnykampus.dialogue.policy.PromptTopic;
import io.github.dostepnykampus.dialogue.policy.TurnDecision;
import java.util.Locale;
import java.util.Map;

/**
 * Generator polskich odpowiedzi asystenta zgodnych ze słownikiem użytkownika:
 * zwięzłych (maksymalnie dwa krótkie zdania), bez żargonu technicznego i dobranych
 * do bieżącego tonu emocjonalnego.
 *
 * <p>Wymagania: US4.2, US4.3, NFR-42</p>
 *
 * @since 0.1.0
 */
public record ResponseGenerator() {

    /** Komunikaty niezależne od symbolu budynku. */
    private static final Map<PromptTopic, String> STATIC = Map.of(
        PromptTopic.ASK_CLARIFY,
        "Nie dosłyszeliśmy dokładnie — powtórz proszę albo wskaż budynek na mapie.",
        PromptTopic.SIGN_IN_REPORT,
        "Aby dodać barierę, zaloguj się na swoje konto.",
        PromptTopic.REPORT_BARRIER,
        "Powiedz proszę, czego dotyczy bariera: wejścia, schodów, przejścia czy toalety.",
        PromptTopic.NEED_BUILDING,
        "Powiedz proszę, o który budynek kampusu pytasz.",
        PromptTopic.REJECTED,
        "W porządku, powiedz proszę jeszcze raz, w czym możemy Ci pomóc.",
        PromptTopic.OPEN_HELP,
        "Otwieramy pomoc — pytaj o wejścia, sale, windy, toalety albo bariery.",
        PromptTopic.OUT_OF_SCOPE,
        "Pomagamy w poruszaniu się po kampusie PWr: pytaj o wejścia, sale, windy lub bariery."
    );

    /** Komunikaty sparametryzowane symbolem budynku. */
    private static final Map<PromptTopic, String> BY_BUILDING = Map.of(
        PromptTopic.FALLBACK_FORM, "Otwieramy prosty formularz bariery dla budynku %s.",
        PromptTopic.REPORT_PHOTO, "Zrób teraz zdjęcie bariery przy budynku %s.",
        PromptTopic.FIND_ENTRANCE, "Pokazujemy polecane wejście do budynku %s.",
        PromptTopic.CHECK_BARRIERS, "Sprawdzamy aktywne bariery przy budynku %s.",
        PromptTopic.CHECK_FACILITY, "Pokazujemy informacje o windzie i toaletach w budynku %s.",
        PromptTopic.OPEN_BUILDING, "Otwieramy opis budynku %s.",
        PromptTopic.CONFIRMED, "Zapisaliśmy barierę przy budynku %s do sprawdzenia."
    );

    /**
     * Komunikaty awaryjne dla tematów budynkowych bez podanego symbolu budynku.
     */
    private static final Map<PromptTopic, String> NO_BUILDING = Map.of(
        PromptTopic.FALLBACK_FORM, "Otwieramy prosty formularz bariery, żebyś mógł dokończyć.",
        PromptTopic.REPORT_PHOTO, "Zrób teraz zdjęcie bariery aparatem.",
        PromptTopic.CONFIRMED, "Gotowe, zapisaliśmy Twoją decyzję."
    );

    /**
     * Buduje odpowiedź bez dodatkowych faktów domenowych.
     *
     * @param decision Decyzja polityki dialogu dla bieżącej tury
     * @return Para komunikat ekranowy oraz znormalizowany tekst TTS
     */
    public GeneratedReply reply(final TurnDecision decision) {
        return this.reply(decision, ReplyFacts.EMPTY);
    }

    /**
     * Buduje odpowiedź asystenta w języku użytkownika z uwzględnieniem tonu i faktów domenowych.
     *
     * @param decision Decyzja polityki dialogu dla bieżącej tury
     * @param facts Opcjonalne dane z odczytu budynków i barier
     * @return Para komunikat ekranowy oraz znormalizowany tekst TTS
     */
    public GeneratedReply reply(final TurnDecision decision, final ReplyFacts facts) {
        return new GeneratedReply(
            ResponseGenerator.tonePrefix(decision.tone())
                .concat(ResponseGenerator.body(decision, facts))
        );
    }

    private static String tonePrefix(final ResponseTone tone) {
        return switch (tone) {
            case NEUTRAL -> "";
            case CALM -> "Rozumiem, że to utrudnia poruszanie się. ";
            case REASSURING -> "Spokojnie, przejdziemy przez to krok po kroku. ";
        };
    }

    private static String body(final TurnDecision decision, final ReplyFacts facts) {
        final String result;
        if (facts.detail().isEmpty()) {
            result = ResponseGenerator.templatedBody(decision, facts);
        } else {
            result = facts.detail();
        }
        return result;
    }

    private static String templatedBody(final TurnDecision decision, final ReplyFacts facts) {
        final PromptTopic topic = decision.topic();
        final String result;
        if (ResponseGenerator.STATIC.containsKey(topic)) {
            result = ResponseGenerator.STATIC.getOrDefault(topic, "");
        } else if (ResponseGenerator.BY_BUILDING.containsKey(topic)) {
            result = ResponseGenerator.withBuilding(
                topic, ResponseGenerator.buildingOf(decision, facts)
            );
        } else {
            result = ResponseGenerator.specialBody(
                decision, ResponseGenerator.buildingOf(decision, facts)
            );
        }
        return result;
    }

    private static String withBuilding(final PromptTopic topic, final String building) {
        final String result;
        if (building.isEmpty()) {
            result = ResponseGenerator.NO_BUILDING.getOrDefault(
                topic, "Wskaż proszę budynek na mapie."
            );
        } else {
            result = String.format(
                Locale.ROOT, ResponseGenerator.BY_BUILDING.getOrDefault(topic, "%s"), building
            );
        }
        return result;
    }

    private static String specialBody(final TurnDecision decision, final String building) {
        return switch (decision.topic()) {
            case CONFIRM_SLOT -> ResponseGenerator.confirmText(decision.target());
            case DISAMBIGUATE -> ResponseGenerator.disambiguateText(decision);
            default -> ResponseGenerator.roomText(decision.target(), building);
        };
    }

    private static String confirmText(final String target) {
        final String result;
        if (target.isEmpty()) {
            result = "Czy dobrze Cię zrozumieliśmy?";
        } else {
            result = String.format(Locale.ROOT, "Czy masz na myśli „%s”?", target);
        }
        return result;
    }

    private static String disambiguateText(final TurnDecision decision) {
        final String result;
        if (decision.chips().isEmpty()) {
            result = "Które miejsce na kampusie masz na myśli?";
        } else {
            result = String.format(
                Locale.ROOT, "Wybierz proszę: %s.", String.join(", ", decision.chips())
            );
        }
        return result;
    }

    private static String roomText(final String room, final String building) {
        final String result;
        if (room.isEmpty()) {
            result = "Podaj proszę numer sali, której szukasz.";
        } else {
            result = String.format(
                Locale.ROOT, "Pokazujemy salę %s w budynku %s.", room, building
            );
        }
        return result;
    }

    private static String buildingOf(final TurnDecision decision, final ReplyFacts facts) {
        final String result;
        if (facts.building().isEmpty()) {
            result = decision.session().building();
        } else {
            result = facts.building();
        }
        return result;
    }
}
