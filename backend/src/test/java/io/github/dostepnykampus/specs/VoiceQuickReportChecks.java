/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.specs;

import io.cucumber.java.en.Then;
import io.github.dostepnykampus.dialogue.domain.ClientAction;
import io.github.dostepnykampus.dialogue.domain.DialogState;
import io.github.dostepnykampus.dialogue.policy.TurnDecision;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;

/**
 * Asercje wyników scenariuszy serwera z pliku {@code specs/glos-zgloszenie-szybkie.feature}.
 *
 * <p>Wymagania: US19.2, US19.3, US19.4, US19.5, BR-8</p>
 *
 * @since 0.1.0
 */
public final class VoiceQuickReportChecks {

    /** Kroki stanu rozmowy z tego samego scenariusza. */
    private final VoiceQuickReportSteps steps;

    /**
     * Tworzy asercje powiązane z krokami dialogu tego samego scenariusza.
     *
     * @param steps Kroki stanu dialogu
     */
    public VoiceQuickReportChecks(final VoiceQuickReportSteps steps) {
        this.steps = steps;
    }

    /** Sprawdza, czy polityka pyta o brakującą grupę barier. */
    @Then("aplikacja pyta o grupę barier")
    public void asksForBarrierGroup() {
        MatcherAssert.assertThat(
            "Brak grupy barier powinien zatrzymać dialog na pytaniu o grupę",
            this.steps.lastDecision().state(),
            Matchers.equalTo(DialogState.LISTENING)
        );
    }

    /** Sprawdza wykrycie komunikacji pionowej i prośbę o zdjęcie. */
    @Then("grupą jest „komunikacja pionowa”, a aplikacja prosi o zdjęcie")
    public void detectsVerticalAndRequestsPhoto() {
        MatcherAssert.assertThat(
            "Odpowiedź Schody powinna ustawić grupę VERTICAL i poprosić o zdjęcie",
            this.steps.lastDecision().action(),
            Matchers.equalTo(new ClientAction.RequestPhoto("C-13", "VERTICAL"))
        );
    }

    /** Sprawdza natychmiastową prośbę o zdjęcie, gdy grupa barier padła w pierwszym zdaniu. */
    @Then("gdy pierwsze zdanie brzmi „Zgłoś za wąskie drzwi”, aplikacja od razu prosi o zdjęcie")
    public void requestsPhotoImmediatelyWhenGroupGiven() {
        this.steps.startedVoiceReport();
        this.steps.says("Zgłoś za wąskie drzwi");
        MatcherAssert.assertThat(
            "Grupa w pierwszym zdaniu powinna od razu przejść do zdjęcia",
            this.steps.lastDecision().action(),
            Matchers.equalTo(new ClientAction.RequestPhoto("C-13", "ENTRANCE"))
        );
    }

    /** Sprawdza powrót do słuchania bez wysłania i zachowanie zdjęcia. */
    @Then("aplikacja wraca do pytania o grupę, a zdjęcie zostaje")
    public void returnsToGroupKeepingPhoto() {
        MatcherAssert.assertThat(
            "Odmowa nie może wysłać zgłoszenia i zachowuje zdjęcie",
            this.steps.lastDecision().action() instanceof ClientAction.StayInSheet
                && "zdjecie-1".equals(this.steps.currentPhoto()),
            Matchers.is(true)
        );
    }

    /** Sprawdza zapisanie szybkiego zgłoszenia z nową grupą i tym samym zdjęciem. */
    @Then("zgłoszenie jest potwierdzone z nową grupą i tym samym zdjęciem")
    public void confirmsWithNewGroupAndSamePhoto() {
        MatcherAssert.assertThat(
            "Potwierdzenie powinno zapisać zgłoszenie z nową grupą ENTRANCE i tym samym zdjęciem",
            this.steps.lastDecision().action() instanceof ClientAction.SaveQuickReport save
                && "ENTRANCE".equals(save.group())
                && "zdjecie-1".equals(this.steps.currentPhoto()),
            Matchers.is(true)
        );
    }

    /** Sprawdza zakończenie dialogu po anulowaniu bez wysłania zgłoszenia. */
    @Then("dialog się kończy, a zgłoszenie nie zostaje wysłane")
    public void cancelsWithoutSending() {
        MatcherAssert.assertThat(
            "Anulowanie musi zakończyć dialog bez akcji SaveQuickReport",
            this.steps.lastDecision().action(),
            Matchers.instanceOf(ClientAction.StayInSheet.class)
        );
    }

    /** Sprawdza przejście do formularza V4 z zachowanym kontekstem po 2 niepowodzeniach. */
    @Then("aplikacja przechodzi do kroków V4 z grupą barier i zdjęciem z dialogu")
    public void fallsBackToFormKeepingContext() {
        final TurnDecision last = this.steps.lastDecision();
        MatcherAssert.assertThat(
            "Dwie nieudane próby muszą otworzyć formularz z zachowaną grupą i zdjęciem",
            last.state() == DialogState.FALLBACK
                && last.action() instanceof ClientAction.FallbackToReportForm form
                && "VERTICAL".equals(form.group())
                && "zdjecie-1".equals(this.steps.currentPhoto()),
            Matchers.is(true)
        );
    }
}
