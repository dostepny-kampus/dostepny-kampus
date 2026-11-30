/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.barrier.photo.application;

import io.github.dostepnykampus.barrier.photo.PhotoStorageException;
import io.github.dostepnykampus.barrier.photo.PhotoStore;
import io.github.dostepnykampus.barrier.submission.EditResult;
import io.github.dostepnykampus.barrier.submission.Submission;
import io.github.dostepnykampus.barrier.submission.SubmissionFinder;
import io.github.dostepnykampus.barrier.submission.application.SubmissionService;
import io.github.dostepnykampus.barrier.submission.content.SubmissionContent;
import io.github.dostepnykampus.barrier.submission.retention.SubmissionsPurged;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Usuwa z magazynu pliki zdjęć, których bieżący stan bazy już nie zna: spoza listy photoIds
 * zapisanej wersji zgłoszenia albo wszystkie, gdy zgłoszenia nie ma. Decyduje bieżący wiersz
 * czytany pod blokadą zgłoszenia, tą samą co zapis zdjęcia, a nie treść zdarzenia, więc
 * spóźnione porządki starej edycji nie usuną zdjęcia z nowszej. Działa po zatwierdzeniu
 * transakcji, we własnej; błąd magazynu przy jednym zgłoszeniu trafia do logu i nie zatrzymuje
 * pozostałych. Codzienne uzgadnianie całego magazynu ponawia porządki, których nie dokończył
 * błąd magazynu.
 *
 * <p>Wymagania: BR-7, BR-8, NFR-29</p>
 *
 * @since 0.1.0
 */
@Service
public class OrphanPhotos {

    /** Dziennik błędów usuwania zdjęć. */
    private static final Logger LOG = LoggerFactory.getLogger(OrphanPhotos.class);

    /** Bieżące zgłoszenia z listą zdjęć. */
    private final SubmissionFinder submissions;

    /** Magazyn zdjęć. */
    private final PhotoStore photos;

    /** Blokada zgłoszenia na czas porządków. */
    private final SubmissionService service;

    /**
     * Tworzy porządki zdjęć.
     *
     * @param submissions Odczyt bieżących zgłoszeń
     * @param photos Magazyn zdjęć
     * @param service Blokada zgłoszenia
     */
    OrphanPhotos(
        final SubmissionFinder submissions, final PhotoStore photos,
        final SubmissionService service
    ) {
        this.submissions = submissions;
        this.photos = photos;
        this.service = service;
    }

    /**
     * Porządkuje zdjęcia zgłoszenia po zapisanej edycji. Lista zdjęć z edycji nie decyduje,
     * bo przed porządkami mogła się zatwierdzić nowsza wersja.
     *
     * @param saved Zapisana edycja zgłoszenia
     */
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void edited(final EditResult.Saved saved) {
        this.tidy(saved.submission().id());
    }

    /**
     * Usuwa zdjęcia zgłoszeń usuniętych po okresie przechowywania.
     *
     * @param purged Usunięte zgłoszenia
     */
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void purged(final SubmissionsPurged purged) {
        purged.ids().forEach(this::tidy);
    }

    /**
     * Uzgadnia cały magazyn z bazą: dla każdego zgłoszenia, które ma pliki, wykonuje te same
     * porządki co po edycji, każde we własnej transakcji. Działa po usunięciu odrzuconych
     * zgłoszeń, więc łapie też pliki, których nie usunął błąd magazynu.
     */
    @Scheduled(cron = "0 45 3 * * *")
    public void sweep() {
        try {
            this.photos.submissions().forEach(this::tidy);
        } catch (final PhotoStorageException ex) {
            OrphanPhotos.LOG.warn("Nie odczytano magazynu zdjęć do uzgodnienia z bazą", ex);
        }
    }

    private void tidy(final UUID submission) {
        this.service.locked(submission, () -> this.drop(submission));
    }

    private void drop(final UUID submission) {
        final List<UUID> kept = this.submissions.find(submission)
            .map(Submission::content)
            .map(SubmissionContent::photoIds)
            .orElseGet(List::of);
        try {
            this.photos.stored(submission).stream()
                .filter(photo -> !kept.contains(photo))
                .forEach(photo -> this.photos.delete(submission, photo));
        } catch (final PhotoStorageException ex) {
            OrphanPhotos.LOG.warn(
                String.format("Nie usunięto zdjęć zgłoszenia %s spoza bazy", submission), ex
            );
        }
    }
}
