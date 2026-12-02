/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.storage;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import io.github.dostepnykampus.dialogue.domain.DialogSession;
import io.github.dostepnykampus.dialogue.domain.SessionStore;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.UnaryOperator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Pamięciowy magazyn sesji dialogu oparty na Caffeine (limit 10 000 sesji, wygasanie po
 * 30 minutach bezczynności, atomowe aktualizacje, historia rozmowy oraz izolacja kont IDOR).
 *
 * <p>Wymagania: US4.2, NFR-23, NFR-27, NFR-29, NFR-57</p>
 *
 * @since 0.1.0
 */
@Component
public final class CaffeineSessionStore implements SessionStore {

    /** Pamięć podręczna sesji dialogowych. */
    private final Cache<UUID, DialogSession> cache;

    /** Indeks bieżącej aktywnej sesji według identyfikatora zalogowanego konta. */
    private final ConcurrentMap<String, UUID> active;

    /**
     * Tworzy magazyn sesji korzystający z zegara systemowego.
     */
    @Autowired
    public CaffeineSessionStore() {
        this(Ticker.systemTicker());
    }

    /**
     * Tworzy magazyn sesji z podanym zegarem (np. deterministycznym w testach).
     *
     * @param ticker Zegar monotoniczny dla wygasania sesji
     */
    public CaffeineSessionStore(final Ticker ticker) {
        this(CaffeineSessionStore.buildCache(ticker), new ConcurrentHashMap<>(0));
    }

    private CaffeineSessionStore(
        final Cache<UUID, DialogSession> cache, final ConcurrentMap<String, UUID> active
    ) {
        this.cache = cache;
        this.active = active;
    }

    @Override
    public Optional<DialogSession> find(final UUID id, final String owner) {
        return Optional.ofNullable(this.cache.getIfPresent(id))
            .filter(session -> session.ownedBy(owner));
    }

    @Override
    public Optional<DialogSession> current(final String owner) {
        final Optional<DialogSession> result;
        if (owner.isEmpty()) {
            result = Optional.empty();
        } else {
            final UUID id = this.active.get(owner);
            if (id == null) {
                result = Optional.empty();
            } else {
                result = this.find(id, owner);
            }
        }
        return result;
    }

    @Override
    public DialogSession update(
        final UUID id, final String owner, final UnaryOperator<DialogSession> step
    ) {
        final DialogSession probe = this.cache.getIfPresent(id);
        final UUID target;
        if (probe == null || probe.ownedBy(owner)) {
            target = id;
        } else {
            target = UUID.randomUUID();
        }
        final DialogSession saved = Objects.requireNonNull(
            this.cache.asMap().compute(
                target,
                (key, existing) -> {
                    final DialogSession base;
                    if (existing == null || !existing.ownedBy(owner)) {
                        base = new DialogSession(key, owner);
                    } else {
                        base = existing;
                    }
                    return step.apply(base);
                }
            )
        );
        if (!owner.isEmpty()) {
            this.active.put(owner, saved.id());
        }
        return saved;
    }

    @Override
    public void reset(final String owner) {
        if (!owner.isEmpty()) {
            final UUID removed = this.active.remove(owner);
            if (removed != null) {
                this.cache.invalidate(removed);
            }
        }
    }

    private static Cache<UUID, DialogSession> buildCache(final Ticker ticker) {
        return Caffeine.newBuilder()
            .maximumSize(10_000L)
            .expireAfterAccess(Duration.ofMinutes(30L))
            .ticker(ticker)
            .build();
    }
}
