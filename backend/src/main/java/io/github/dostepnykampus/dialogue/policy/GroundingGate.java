/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.policy;

import io.github.dostepnykampus.dialogue.domain.ClientAction;
import io.github.dostepnykampus.dialogue.domain.DialogSession;
import io.github.dostepnykampus.dialogue.domain.DialogState;
import io.github.dostepnykampus.dialogue.domain.SlotResolution;
import io.github.dostepnykampus.dialogue.emotion.EmotionSignal;
import io.github.dostepnykampus.dialogue.emotion.ResponseTone;
import io.github.dostepnykampus.dialogue.nlu.BarrierGroupTag;
import io.github.dostepnykampus.dialogue.nlu.ExtractedSlots;
import io.github.dostepnykampus.dialogue.nlu.Intent;
import java.util.List;
import java.util.Optional;

/**
 * Bramka 3-strefowego ugruntowania i 3-turowej pamięci emocji: zatrzymuje niepewne,
 * wieloznaczne albo nieudane tury przed wykonaniem czynności domenowej.
 *
 * <p>Wymagania: US4.2, US4.3, NFR-42</p>
 *
 * @since 0.1.0
 */
public record GroundingGate() {

    /**
     * Dobiera ton odpowiedzi z uwzględnieniem 3-turowej pamięci tonu uspokajającego.
     *
     * @param session Bieżąca sesja dialogu
     * @param emotion Sygnał emocjonalny aktualnej wypowiedzi
     * @return Dobrany ton odpowiedzi
     */
    public ResponseTone tone(final DialogSession session, final EmotionSignal emotion) {
        final ResponseTone result;
        if (emotion.tone() == ResponseTone.NEUTRAL) {
            if (session.tones().contains(ResponseTone.CALM.name())) {
                result = ResponseTone.CALM;
            } else {
                result = ResponseTone.NEUTRAL;
            }
        } else {
            result = emotion.tone();
        }
        return result;
    }

    /**
     * Zwraca decyzję naprawy, wyboru albo potwierdzenia, gdy pewność lub jednoznaczność
     * nie pozwalają na bezpośrednie wykonanie intencji.
     *
     * @param session Sesja z już zapisanym tonem bieżącej tury
     * @param input Wejście bieżącej tury
     * @param tone Dobrany ton odpowiedzi
     * @return Decyzja ugruntowania albo pusty wynik dla pewnej tury
     */
    public Optional<TurnDecision> intercept(
        final DialogSession session, final TurnInput input, final ResponseTone tone
    ) {
        final ExtractedSlots slots = input.parsed().slots();
        final List<String> choices = GroundingGate.ambiguousChoices(slots);
        final Optional<TurnDecision> decision;
        if (input.confidence() < 0.45d || input.parsed().intent() == Intent.UNKNOWN) {
            decision = Optional.of(GroundingGate.repairOrFallback(session, tone));
        } else if (choices.isEmpty()) {
            decision = GroundingGate.confirmOrPass(session, input, tone, slots);
        } else {
            decision = Optional.of(
                new TurnDecision(
                    session, DialogState.DISAMBIGUATING, new ClientAction.StayInSheet(),
                    tone, PromptTopic.DISAMBIGUATE, "", choices
                )
            );
        }
        return decision;
    }

    private static Optional<TurnDecision> confirmOrPass(
        final DialogSession session, final TurnInput input,
        final ResponseTone tone, final ExtractedSlots slots
    ) {
        final Optional<TurnDecision> result;
        if (input.confidence() < 0.80d || GroundingGate.isUncertain(slots)) {
            result = Optional.of(
                new TurnDecision(
                    session, DialogState.CONFIRMING_SLOT, new ClientAction.StayInSheet(),
                    tone, PromptTopic.CONFIRM_SLOT, GroundingGate.uncertainTarget(slots, input),
                    List.of("Tak", "Nie")
                )
            );
        } else {
            result = Optional.empty();
        }
        return result;
    }

    private static TurnDecision repairOrFallback(
        final DialogSession session, final ResponseTone tone
    ) {
        final DialogSession missed = session.withMiss();
        final TurnDecision result;
        if (missed.misses() >= 2) {
            result = new TurnDecision(
                missed, DialogState.FALLBACK,
                new ClientAction.FallbackToReportForm(
                    missed.draft().building(), missed.draft().barrier()
                ),
                tone, PromptTopic.FALLBACK_FORM, missed.draft().building(), List.of()
            );
        } else {
            result = new TurnDecision(
                missed, DialogState.REPAIR, new ClientAction.StayInSheet(),
                tone, PromptTopic.ASK_CLARIFY, "", List.of()
            );
        }
        return result;
    }

    private static List<String> ambiguousChoices(final ExtractedSlots slots) {
        final List<String> result;
        if (slots.building() instanceof SlotResolution.Ambiguous<String> multi) {
            result = multi.candidates().stream().map(SlotResolution.Candidate::value).toList();
        } else if (slots.room() instanceof SlotResolution.Ambiguous<String> multi) {
            result = multi.candidates().stream().map(SlotResolution.Candidate::value).toList();
        } else if (slots.barrier() instanceof SlotResolution.Ambiguous<BarrierGroupTag> multi) {
            result = multi.candidates().stream().map(hit -> hit.value().name()).toList();
        } else {
            result = List.of();
        }
        return result;
    }

    private static boolean isUncertain(final ExtractedSlots slots) {
        return slots.building() instanceof SlotResolution.Uncertain<?>;
    }

    private static String uncertainTarget(final ExtractedSlots slots, final TurnInput input) {
        final String target;
        if (slots.building() instanceof SlotResolution.Uncertain<String> maybe) {
            target = maybe.candidate().value();
        } else {
            target = input.parsed().normalized();
        }
        return target;
    }
}
