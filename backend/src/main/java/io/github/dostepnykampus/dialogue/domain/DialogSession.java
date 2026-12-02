/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Niemutowalny stan sesji dialogu przechowujący symbol ostatniego budynku, szkic ramki
 * zgłoszenia, licznik nieudanych prób, 3-turową pamięć tonów oraz historię bieżącej rozmowy
 * bez współrzędnych GPS i nagrań audio.
 *
 * <p>Wymagania: US4.2, US4.3, NFR-27, NFR-29, NFR-57</p>
 *
 * @param id Identyfikator sesji dialogu
 * @param owner Identyfikator konta właściciela albo pusty napis dla gościa
 * @param building Ostatnio omawiany symbol budynku albo pusty napis
 * @param draft Częściowa ramka zgłoszenia bariery
 * @param misses Liczba kolejnych nieudanych prób rozpoznania
 * @param tones Ostatnie maksymalnie trzy tony odpowiedzi w tej sesji
 * @param history Ostatnie maksymalnie dwadzieścia par wypowiedzi bieżącej rozmowy
 * @since 0.1.0
 */
public record DialogSession(
    UUID id,
    String owner,
    String building,
    Draft draft,
    int misses,
    List<String> tones,
    List<Exchange> history
) {

    /**
     * Utrwala niezmienniki sesji: nieujemny licznik prób, 3 tony i okno 20 par wypowiedzi.
     *
     * @param id Identyfikator sesji dialogu
     * @param owner Identyfikator konta właściciela albo pusty napis dla gościa
     * @param building Ostatnio omawiany symbol budynku albo pusty napis
     * @param draft Częściowa ramka zgłoszenia bariery
     * @param misses Liczba kolejnych nieudanych prób rozpoznania
     * @param tones Ostatnie tony odpowiedzi
     * @param history Historia par wypowiedzi bieżącej rozmowy
     * @throws IllegalArgumentException Gdy licznik prób jest ujemny
     */
    public DialogSession {
        if (misses < 0) {
            throw new IllegalArgumentException("Liczba prób nie może być ujemna");
        }
        tones = List.copyOf(tones.subList(Math.max(0, tones.size() - 3), tones.size()));
        history = List.copyOf(history.subList(Math.max(0, history.size() - 20), history.size()));
    }

    /**
     * Tworzy świeżą sesję dialogu dla gościa albo zalogowanego konta.
     *
     * @param id Identyfikator sesji
     * @param owner Identyfikator konta albo pusty napis dla gościa
     */
    public DialogSession(final UUID id, final String owner) {
        this(id, owner, "", new Draft("", ""), 0, List.of(), List.of());
    }

    /**
     * Sprawdza, czy podane konto może korzystać z tej sesji (ochrona przed przejęciem IDOR).
     *
     * @param subject Identyfikator bieżącego konta albo pusty napis dla gościa
     * @return Prawda, gdy sesja jest anonimowa albo należy do tego samego konta
     */
    public boolean ownedBy(final String subject) {
        return this.owner.isEmpty() || this.owner.equals(subject);
    }

    /**
     * Zapisuje omawiany budynek i zeruje licznik nieudanych prób.
     *
     * @param symbol Symbol budynku, np. {@code C-13}
     * @return Zaktualizowana sesja
     */
    public DialogSession withBuilding(final String symbol) {
        return new DialogSession(
            this.id, this.owner, symbol, this.draft, 0, this.tones, this.history
        );
    }

    /**
     * Zapisuje częściową ramkę zgłoszenia bariery.
     *
     * @param next Nowy szkic zgłoszenia
     * @return Zaktualizowana sesja
     */
    public DialogSession withDraft(final Draft next) {
        return new DialogSession(
            this.id, this.owner, this.building, next, this.misses, this.tones, this.history
        );
    }

    /**
     * Zwiększa licznik kolejnych nieudanych prób rozpoznania o jeden.
     *
     * @return Zaktualizowana sesja
     */
    public DialogSession withMiss() {
        return new DialogSession(
            this.id, this.owner, this.building, this.draft,
            this.misses + 1, this.tones, this.history
        );
    }

    /**
     * Dopisuje ton odpowiedzi do 3-turowej historii emocji w sesji.
     *
     * @param tone Nazwa tonu odpowiedzi
     * @return Zaktualizowana sesja
     */
    public DialogSession withTone(final String tone) {
        final List<String> next = new ArrayList<>(this.tones);
        next.add(tone);
        return new DialogSession(
            this.id, this.owner, this.building, this.draft, this.misses, next, this.history
        );
    }

    /**
     * Dopisuje parę wypowiedzi użytkownika i odpowiedzi asystenta do bieżącej historii sesji.
     *
     * @param user Rozpoznana albo wpisana wypowiedź użytkownika
     * @param reply Odpowiedź tekstowa asystenta
     * @return Zaktualizowana sesja
     */
    public DialogSession withExchange(final String user, final String reply) {
        final List<Exchange> next = new ArrayList<>(this.history);
        next.add(new Exchange(user, reply));
        return new DialogSession(
            this.id, this.owner, this.building, this.draft, this.misses, this.tones, next
        );
    }

    /**
     * Częściowo wypełnione pola szybkiego zgłoszenia bariery bez wartości pustych.
     *
     * @param building Symbol budynku albo pusty napis
     * @param barrier Kod grupy barier albo pusty napis
     * @since 0.1.0
     */
    public record Draft(String building, String barrier) {
    }

    /**
     * Pojedyncza wymiana w bieżącej rozmowie (wypowiedź użytkownika i odpowiedź asystenta).
     *
     * @param user Tekst wypowiedzi użytkownika
     * @param reply Tekst odpowiedzi asystenta
     * @since 0.1.0
     */
    public record Exchange(String user, String reply) {
    }
}
