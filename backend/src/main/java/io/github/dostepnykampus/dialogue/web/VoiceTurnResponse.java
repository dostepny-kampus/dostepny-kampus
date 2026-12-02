/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import io.github.dostepnykampus.dialogue.application.TurnOutcome;
import io.github.dostepnykampus.dialogue.domain.ClientAction;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Odpowiedź tury dialogu zwracana przez {@code POST /voice/turns}.
 *
 * <p>Wymagania: US4.2, US4.3, US19.1, BR-8, BR-25, NFR-42</p>
 *
 * @param sessionId Identyfikator sesji dialogu
 * @param transcript Rozpoznany albo wpisany tekst użytkownika
 * @param reply Treść tekstowa, wariant do odczytu oraz opcjonalne audio WAV Base64
 * @param tone Dobrany ton odpowiedzi
 * @param state Bieżący stan dialogu
 * @param chips Podpowiedzi szybkiego wyboru
 * @param action Czynność klienta
 * @since 0.1.0
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record VoiceTurnResponse(
    UUID sessionId, String transcript, @JsonUnwrapped VoiceTurnResponse.Reply reply,
    String tone, String state, List<String> chips, VoiceTurnResponse.Action action
) {

    static VoiceTurnResponse from(final TurnOutcome outcome) {
        return new VoiceTurnResponse(
            outcome.session(), outcome.transcript(),
            new VoiceTurnResponse.Reply(
                outcome.reply().reply(), outcome.reply().tts(),
                VoiceTurnResponse.nonEmpty(outcome.audio())
            ),
            outcome.tone().name(), outcome.state().name(), outcome.chips(),
            VoiceTurnResponse.Action.from(outcome.action())
        );
    }

    private static @Nullable String nonEmpty(final String raw) {
        final String result;
        if (raw.isEmpty()) {
            result = null;
        } else {
            result = raw;
        }
        return result;
    }

    /**
     * Pola odpowiedzi wypowiadanej i wyświetlanej, serializowane płasko w JSON.
     *
     * @param replyText Tekst odpowiedzi wyświetlany w arkuszu rozmowy
     * @param ttsText Tekst znormalizowany do odczytu głosowego
     * @param audioBase64 Opcjonalne nagranie WAV z Pipera zakodowane w Base64
     * @since 0.1.0
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Reply(String replyText, String ttsText, @Nullable String audioBase64) {
    }

    /**
     * Czynność klienta po turze dialogu.
     *
     * @param type Kod czynności
     * @param buildingSymbol Symbol budynku
     * @param entranceId Identyfikator wejścia
     * @param roomId Identyfikator sali
     * @param roomNumber Numer sali
     * @param barrierGroup Grupa barier
     * @param note Krótki opis bariery
     * @since 0.1.0
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Action(
        String type, @Nullable String buildingSymbol, @Nullable String entranceId,
        @Nullable String roomId, @Nullable String roomNumber,
        @Nullable String barrierGroup, @Nullable String note
    ) {

        static VoiceTurnResponse.Action from(final ClientAction source) {
            return switch (source) {
                case ClientAction.StayInSheet() -> VoiceTurnResponse.Action.of("STAY_IN_SHEET");
                case ClientAction.FocusBuilding(final String sym) ->
                    VoiceTurnResponse.Action.building("FOCUS_BUILDING", sym);
                case ClientAction.OpenBuildingCard(final String sym) ->
                    VoiceTurnResponse.Action.building("OPEN_BUILDING_CARD", sym);
                case ClientAction.OpenEntrance(final String sym, final String ent) ->
                    new VoiceTurnResponse.Action(
                        "OPEN_ENTRANCE", sym, ent, null, null, null, null
                    );
                case ClientAction.OpenRoomCard card ->
                    new VoiceTurnResponse.Action(
                        "OPEN_ROOM_CARD", card.symbol(), null, card.room(), card.number(),
                        null, null
                    );
                case null -> throw new IllegalArgumentException("Brak czynności klienta");
                default -> VoiceTurnResponse.Action.report(source);
            };
        }

        private static VoiceTurnResponse.Action report(final ClientAction source) {
            return switch (source) {
                case ClientAction.RequestPhoto(final String sym, final String grp) ->
                    VoiceTurnResponse.Action.barrier("REQUEST_PHOTO", sym, grp, "");
                case ClientAction.SaveQuickReport save ->
                    VoiceTurnResponse.Action.barrier(
                        "SAVE_QUICK_REPORT", save.symbol(), save.group(), save.note()
                    );
                case ClientAction.RequireSignIn() ->
                    VoiceTurnResponse.Action.of("REQUIRE_SIGN_IN");
                case ClientAction.FallbackToReportForm(final String sym, final String grp) ->
                    VoiceTurnResponse.Action.barrier("FALLBACK_TO_REPORT_FORM", sym, grp, "");
                case ClientAction.OpenHelp() -> VoiceTurnResponse.Action.of("OPEN_HELP");
                case null, default -> throw new IllegalArgumentException("Nieznana czynność");
            };
        }

        private static VoiceTurnResponse.Action of(final String type) {
            return new VoiceTurnResponse.Action(type, null, null, null, null, null, null);
        }

        private static VoiceTurnResponse.Action building(final String type, final String sym) {
            return new VoiceTurnResponse.Action(type, sym, null, null, null, null, null);
        }

        private static VoiceTurnResponse.Action barrier(
            final String type, final String sym, final String grp, final String text
        ) {
            return new VoiceTurnResponse.Action(
                type, VoiceTurnResponse.nonEmpty(sym), null, null, null,
                VoiceTurnResponse.nonEmpty(grp), VoiceTurnResponse.nonEmpty(text)
            );
        }
    }
}
