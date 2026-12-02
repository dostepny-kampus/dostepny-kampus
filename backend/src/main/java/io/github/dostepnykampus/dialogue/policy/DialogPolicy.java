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
import io.github.dostepnykampus.dialogue.emotion.ResponseTone;
import io.github.dostepnykampus.dialogue.nlu.BarrierGroupTag;
import io.github.dostepnykampus.dialogue.nlu.ExtractedSlots;
import io.github.dostepnykampus.dialogue.nlu.Intent;
import java.util.List;
import java.util.Map;

/**
 * Deterministyczna polityka dialogu ramkowego łącząca bramkę ugruntowania z obsługą
 * anafory budynku, szkicu zgłoszenia oraz strażnika uprawnień dla gości.
 *
 * <p>Wymagania: US4.2, US4.3, US19.1, BR-8, BR-25</p>
 *
 * @param gate Bramka 3-strefowego ugruntowania i 3-turowej pamięci emocji
 * @since 0.1.0
 */
public record DialogPolicy(GroundingGate gate) {

    /** Mapowanie prostych zapytań o budynek na temat komunikatu. */
    private static final Map<Intent, PromptTopic> QUERIES = Map.of(
        Intent.FIND_ENTRANCE, PromptTopic.FIND_ENTRANCE,
        Intent.CHECK_BARRIERS, PromptTopic.CHECK_BARRIERS,
        Intent.CHECK_LIFT_TOILET, PromptTopic.CHECK_FACILITY,
        Intent.OPEN_BUILDING, PromptTopic.OPEN_BUILDING
    );

    /**
     * Tworzy politykę z domyślną bramką ugruntowania.
     */
    public DialogPolicy() {
        this(new GroundingGate());
    }

    /**
     * Wyznacza kolejny stan sesji, czynność klienta i temat komunikatu dla pojedynczej tury.
     *
     * @param session Bieżący stan sesji dialogu
     * @param input Sparsowana wypowiedź, emocje, pewność ASR i status logowania
     * @return Kompletna decyzja polityki dialogu
     */
    public TurnDecision decide(final DialogSession session, final TurnInput input) {
        final ResponseTone tone = this.gate.tone(session, input.emotion());
        final DialogSession base = session.withTone(tone.name());
        return this.gate.intercept(base, input, tone)
            .orElseGet(() -> DialogPolicy.routeConfident(base, input, tone));
    }

    private static TurnDecision routeConfident(
        final DialogSession base, final TurnInput input, final ResponseTone tone
    ) {
        final String building = DialogPolicy.resolvedBuilding(input.parsed().slots(), base);
        final DialogSession next = DialogPolicy.rememberBuilding(base, building);
        final Intent intent = input.parsed().intent();
        final TurnDecision decision;
        if (DialogPolicy.QUERIES.containsKey(intent)) {
            decision = DialogPolicy.buildingQuery(
                next, tone, building, DialogPolicy.QUERIES.get(intent), building
            );
        } else {
            decision = DialogPolicy.routeAction(next, input, tone, building);
        }
        return decision;
    }

    private static TurnDecision routeAction(
        final DialogSession next, final TurnInput input,
        final ResponseTone tone, final String building
    ) {
        return switch (input.parsed().intent()) {
            case REPORT_BARRIER -> DialogPolicy.handleReport(next, input, tone, building);
            case FIND_ROOM -> DialogPolicy.buildingQuery(
                next, tone, building, PromptTopic.FIND_ROOM,
                DialogPolicy.slotText(input.parsed().slots().room())
            );
            case CONFIRM_YES -> DialogPolicy.handleConfirmYes(next, input, tone);
            case CONFIRM_NO -> new TurnDecision(
                next, DialogState.LISTENING, new ClientAction.StayInSheet(),
                tone, PromptTopic.REJECTED, "", List.of()
            );
            case OPEN_HELP -> new TurnDecision(
                next, DialogState.COMPLETED, new ClientAction.OpenHelp(),
                tone, PromptTopic.OPEN_HELP, "", List.of()
            );
            default -> new TurnDecision(
                next, DialogState.COMPLETED, new ClientAction.StayInSheet(),
                tone, PromptTopic.OUT_OF_SCOPE, "", List.of()
            );
        };
    }

    private static DialogSession rememberBuilding(
        final DialogSession base, final String building
    ) {
        final DialogSession next;
        if (building.isEmpty()) {
            next = base;
        } else {
            next = base.withBuilding(building);
        }
        return next;
    }

    private static TurnDecision handleReport(
        final DialogSession session, final TurnInput input,
        final ResponseTone tone, final String building
    ) {
        final TurnDecision result;
        if (input.signedin()) {
            final String barrier = DialogPolicy.resolvedBarrier(input.parsed().slots(), session);
            final DialogSession drafted = session.withDraft(
                new DialogSession.Draft(building, barrier)
            );
            if (barrier.isEmpty()) {
                result = new TurnDecision(
                    drafted, DialogState.LISTENING, new ClientAction.StayInSheet(),
                    tone, PromptTopic.REPORT_BARRIER, building, List.of()
                );
            } else {
                result = new TurnDecision(
                    drafted, DialogState.COMPLETED,
                    new ClientAction.RequestPhoto(building, barrier),
                    tone, PromptTopic.REPORT_PHOTO, building, List.of()
                );
            }
        } else {
            result = new TurnDecision(
                session, DialogState.SIGN_IN_REQUIRED, new ClientAction.RequireSignIn(),
                tone, PromptTopic.SIGN_IN_REPORT, building, List.of()
            );
        }
        return result;
    }

    private static TurnDecision buildingQuery(
        final DialogSession session, final ResponseTone tone,
        final String building, final PromptTopic topic, final String target
    ) {
        final TurnDecision result;
        if (building.isEmpty()) {
            result = new TurnDecision(
                session, DialogState.LISTENING, new ClientAction.StayInSheet(),
                tone, PromptTopic.NEED_BUILDING, "", List.of()
            );
        } else {
            result = new TurnDecision(
                session, DialogState.COMPLETED, new ClientAction.OpenBuildingCard(building),
                tone, topic, target, List.of()
            );
        }
        return result;
    }

    private static TurnDecision handleConfirmYes(
        final DialogSession session, final TurnInput input, final ResponseTone tone
    ) {
        final ClientAction action;
        if (session.draft().barrier().isEmpty()) {
            action = new ClientAction.StayInSheet();
        } else {
            action = new ClientAction.SaveQuickReport(
                session.draft().building(),
                session.draft().barrier(),
                input.parsed().normalized()
            );
        }
        return new TurnDecision(
            session, DialogState.COMPLETED, action,
            tone, PromptTopic.CONFIRMED, session.draft().building(), List.of()
        );
    }

    private static String resolvedBuilding(final ExtractedSlots slots, final DialogSession base) {
        final String found = DialogPolicy.slotText(slots.building());
        final String result;
        if (found.isEmpty()) {
            result = base.building();
        } else {
            result = found;
        }
        return result;
    }

    private static String resolvedBarrier(final ExtractedSlots slots, final DialogSession base) {
        final String result;
        if (slots.barrier() instanceof SlotResolution.Confident<BarrierGroupTag> hit) {
            result = hit.candidate().value().name();
        } else {
            result = base.draft().barrier();
        }
        return result;
    }

    private static String slotText(final SlotResolution<String> slot) {
        final String result;
        if (slot instanceof SlotResolution.Confident<String> hit) {
            result = hit.candidate().value();
        } else {
            result = "";
        }
        return result;
    }
}
