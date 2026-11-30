/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.inspection.json;

import io.github.dostepnykampus.inspection.domain.MarkerPlace;
import io.github.dostepnykampus.inspection.domain.NewMarker;
import io.github.dostepnykampus.shared.error.InvalidInput;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.JsonNode;

/**
 * Jedna zmiana z telefonu w żądaniu, schemat SyncOperation w OpenAPI.
 *
 * @param clientOperationId Identyfikator operacji z telefonu albo null, gdy nie podano
 * @param type Rodzaj zmiany albo null, gdy nie podano
 * @param marker Znacznik przy rodzaju SET_INSPECTION_MARKER albo null
 * @param markerId Cofany znacznik przy rodzaju REVOKE_INSPECTION_MARKER albo null
 * @param newSubmission Treść nowego zgłoszenia albo null
 * @param submissionId Identyfikator edytowanego zgłoszenia albo null
 * @param submissionUpdate Treść edycji zgłoszenia albo null
 * @since 0.1.0
 */
public record SyncOperationJson(
    @Nullable UUID clientOperationId, @Nullable String type, @Nullable Marker marker,
    @Nullable UUID markerId, @Nullable JsonNode newSubmission,
    @Nullable String submissionId, @Nullable JsonNode submissionUpdate
) {

    /**
     * Rozpoznaje zapis zgłoszenia.
     *
     * @return Prawda przy utworzeniu lub edycji zgłoszenia
     */
    public boolean writesSubmission() {
        return "CREATE_SUBMISSION".equals(this.type) || "UPDATE_SUBMISSION".equals(this.type);
    }

    /**
     * Zwraca treść operacji zgłoszenia w JSON lub pusty obiekt przy braku treści.
     *
     * @return Treść operacji w JSON
     */
    public String submissionBody() {
        return switch (this.type) {
            case "CREATE_SUBMISSION" -> Objects.toString(this.newSubmission, "{}");
            case "UPDATE_SUBMISSION" -> Objects.toString(this.submissionUpdate, "{}");
            case null, default -> "{}";
        };
    }

    /**
     * Identyfikator operacji z telefonu.
     *
     * @return Identyfikator z pola clientOperationId
     */
    public UUID operation() {
        if (this.clientOperationId == null) {
            throw new InvalidInput("Brak identyfikatora operacji w polu clientOperationId");
        }
        return this.clientOperationId;
    }

    /**
     * Mówi, czy operacja stawia znacznik piętra obejrzanego.
     *
     * @return Prawda dla rodzaju SET_INSPECTION_MARKER
     */
    public boolean placesMarker() {
        return "SET_INSPECTION_MARKER".equals(this.type);
    }

    /**
     * Mówi, czy operacja cofa znacznik piętra obejrzanego.
     *
     * @return Prawda dla rodzaju REVOKE_INSPECTION_MARKER
     */
    public boolean revokesMarker() {
        return "REVOKE_INSPECTION_MARKER".equals(this.type);
    }

    /**
     * Znacznik do cofnięcia.
     *
     * @return Identyfikator z pola markerId
     */
    public UUID revoked() {
        if (this.markerId == null) {
            throw new InvalidInput("Brak identyfikatora znacznika w polu markerId");
        }
        return this.markerId;
    }

    /**
     * Znacznik do zapisu.
     *
     * @param author Identyfikator konta z tokenu
     * @return Znacznik z pola marker
     */
    public NewMarker toMarker(final String author) {
        if (this.marker == null) {
            throw new InvalidInput("Brak znacznika w polu marker");
        }
        return this.marker.toCommand(author);
    }

    /**
     * Sprawdza kształt operacji: identyfikator, znacznik przy jego postawieniu i identyfikator
     * znacznika przy cofnięciu.
     *
     * @param author Identyfikator konta z tokenu
     */
    public void check(final String author) {
        this.operation();
        if (this.placesMarker()) {
            this.toMarker(author);
        }
        if (this.revokesMarker()) {
            this.revoked();
        }
    }

    /**
     * Znacznik piętra obejrzanego w żądaniu, schemat NewInspectionMarker w OpenAPI.
     *
     * @param id Identyfikator znacznika nadany w telefonie albo null, gdy nie podano
     * @param buildingSymbol Symbol budynku albo null, gdy nie podano
     * @param floorId Piętro obejrzane albo null w budynku podstawowym
     * @since 0.1.0
     */
    public record Marker(
        @Nullable UUID id, @Nullable String buildingSymbol, @Nullable String floorId
    ) {

        /**
         * Przenosi znacznik z żądania do komendy domeny.
         *
         * @param author Identyfikator konta z tokenu
         * @return Znacznik do zapisu
         */
        public NewMarker toCommand(final String author) {
            if (this.id == null || this.buildingSymbol == null || this.buildingSymbol.isBlank()) {
                throw new InvalidInput("Znacznik wymaga pól marker.id i marker.buildingSymbol");
            }
            MarkerPlace place = new MarkerPlace.Building(this.buildingSymbol);
            if (this.floorId != null) {
                place = new MarkerPlace.Floor(this.buildingSymbol, this.floorId);
            }
            return new NewMarker(this.id, place, author);
        }
    }
}
