/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.barrier.photo.application;

import io.github.dostepnykampus.IntegrationTest;
import io.github.dostepnykampus.barrier.photo.PhotoStore;
import io.github.dostepnykampus.barrier.photo.storage.PhotoSettings;
import io.github.dostepnykampus.barrier.photo.storage.S3PhotoStore;
import io.github.dostepnykampus.barrier.submission.EditResult;
import io.github.dostepnykampus.barrier.submission.NewSubmission;
import io.github.dostepnykampus.barrier.submission.Submission;
import io.github.dostepnykampus.barrier.submission.SubmissionEdit;
import io.github.dostepnykampus.barrier.submission.SubmissionFinder;
import io.github.dostepnykampus.barrier.submission.SubmissionStatus;
import io.github.dostepnykampus.barrier.submission.application.SubmissionService;
import io.github.dostepnykampus.barrier.submission.content.BarrierDetails;
import io.github.dostepnykampus.barrier.submission.content.BarrierGroup;
import io.github.dostepnykampus.barrier.submission.content.BarrierType;
import io.github.dostepnykampus.barrier.submission.content.SubmissionContent;
import io.github.dostepnykampus.barrier.submission.content.SubmissionFloor;
import io.github.dostepnykampus.barrier.submission.content.SubmissionKind;
import io.github.dostepnykampus.barrier.submission.content.SubmissionPlace;
import io.github.dostepnykampus.barrier.submission.content.SubmissionPoint;
import io.github.dostepnykampus.barrier.submission.retention.SubmissionsPurged;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;

/**
 * Porządki magazynu RustFS według bieżącego stanu bazy: pliki spoza photoIds bieżącej
 * wersji i pliki usuniętego zgłoszenia znikają, spóźnione porządki starej edycji nie
 * usuwają zdjęcia nowszej, a błąd magazynu nie wychodzi poza porządki.
 *
 * <p>Wymagania: BR-7, BR-8, NFR-29</p>
 *
 * @since 0.1.0
 */
@IntegrationTest
final class OrphanPhotosIT {

    @Test
    void removesPhotoDroppedByEdit(final ApplicationContext context) {
        final PhotoStore store = context.getBean(PhotoStore.class);
        final UUID submission = UUID.randomUUID();
        final UUID kept = UUID.randomUUID();
        OrphanPhotosIT.create(context, submission, kept);
        store.put(submission, kept, new byte[] {1});
        store.put(submission, UUID.randomUUID(), new byte[] {2});
        context.getBean(OrphanPhotos.class).edited(OrphanPhotosIT.saved(submission, kept));
        MatcherAssert.assertThat(
            "Zdjęcie spoza listy photoIds zgłoszenia zostało w magazynie",
            OrphanPhotosIT.left(context, submission),
            Matchers.contains(kept)
        );
    }

    @Test
    void removesPhotoAfterCommittedEdit(final ApplicationContext context) {
        final SubmissionService service = context.getBean(SubmissionService.class);
        final PhotoStore store = context.getBean(PhotoStore.class);
        final UUID submission = UUID.randomUUID();
        final UUID kept = UUID.randomUUID();
        final UUID dropped = UUID.randomUUID();
        OrphanPhotosIT.create(context, submission, kept, dropped);
        store.put(submission, kept, new byte[] {1});
        store.put(submission, dropped, new byte[] {2});
        service.update(new SubmissionEdit(submission, 1, OrphanPhotosIT.content(kept)));
        MatcherAssert.assertThat(
            "Zatwierdzona edycja nie usunęła zdjęcia spoza nowej listy photoIds",
            OrphanPhotosIT.left(context, submission),
            Matchers.contains(kept)
        );
    }

    @Test
    void keepsPhotoOfNewerEditWhenOldCleanupComesLate(final ApplicationContext context) {
        final UUID submission = UUID.randomUUID();
        final UUID first = UUID.randomUUID();
        final UUID added = UUID.randomUUID();
        final SubmissionService service = context.getBean(SubmissionService.class);
        final PhotoStore store = context.getBean(PhotoStore.class);
        OrphanPhotosIT.create(context, submission, first);
        store.put(submission, first, new byte[] {1});
        service.update(new SubmissionEdit(submission, 1, OrphanPhotosIT.content(first, added)));
        store.put(submission, added, new byte[] {2});
        context.getBean(OrphanPhotos.class).edited(OrphanPhotosIT.saved(submission, first));
        MatcherAssert.assertThat(
            "Spóźnione porządki starej edycji usunęły zdjęcie nowszej wersji",
            OrphanPhotosIT.left(context, submission),
            Matchers.containsInAnyOrder(first, added)
        );
    }

    @Test
    void removesPhotosOfPurgedSubmission(final ApplicationContext context) {
        final PhotoStore store = context.getBean(PhotoStore.class);
        final UUID submission = UUID.randomUUID();
        store.put(submission, UUID.randomUUID(), new byte[] {1});
        context.getBean(OrphanPhotos.class)
            .purged(new SubmissionsPurged(List.of(submission)));
        MatcherAssert.assertThat(
            "Zdjęcia usuniętego zgłoszenia zostały w magazynie",
            store.stored(submission),
            Matchers.empty()
        );
    }

    @Test
    void sweepsPhotosLeftByFailedCleanup(final ApplicationContext context) {
        final PhotoStore store = context.getBean(PhotoStore.class);
        final UUID gone = UUID.randomUUID();
        final UUID live = UUID.randomUUID();
        final UUID kept = UUID.randomUUID();
        store.put(gone, UUID.randomUUID(), new byte[] {1});
        OrphanPhotosIT.create(context, live, kept);
        store.put(live, kept, new byte[] {2});
        store.put(live, UUID.randomUUID(), new byte[] {3});
        context.getBean(OrphanPhotos.class).sweep();
        Assertions.assertAll(
            () -> MatcherAssert.assertThat(
                "Zdjęcia zgłoszenia spoza bazy zostały po uzgodnieniu magazynu",
                store.stored(gone),
                Matchers.empty()
            ),
            () -> MatcherAssert.assertThat(
                "Uzgodnienie magazynu zmieniło zdjęcia istniejącego zgłoszenia",
                OrphanPhotosIT.left(context, live),
                Matchers.contains(kept)
            )
        );
    }

    @Test
    void keepsGoingWhenStoreFails(final ApplicationContext context) {
        final OrphanPhotos photos = new OrphanPhotos(
            context.getBean(SubmissionFinder.class),
            new S3PhotoStore(
                new OrphanPhotosIT.NoBucket(),
                new PhotoSettings(URI.create("http://magazyn"), "brak-kubelka", "", "")
            ),
            context.getBean(SubmissionService.class)
        );
        final UUID submission = UUID.randomUUID();
        Assertions.assertDoesNotThrow(
            () -> photos.purged(new SubmissionsPurged(List.of(submission, submission))),
            "Błąd magazynu wyszedł poza porządki zdjęć"
        );
    }

    private static void create(
        final ApplicationContext context, final UUID submission, final UUID... photos
    ) {
        context.getBean(SubmissionService.class).create(
            new NewSubmission(submission, OrphanPhotosIT.content(photos), "konto", Set.of())
        );
    }

    private static List<UUID> left(final ApplicationContext context, final UUID submission) {
        final List<UUID> left = context.getBean(PhotoStore.class).stored(submission);
        context.getBean(JdbcClient.class)
            .sql("DELETE FROM submissions WHERE id = :id")
            .param("id", submission)
            .update();
        return left;
    }

    private static EditResult.Saved saved(final UUID submission, final UUID photo) {
        return new EditResult.Saved(
            new Submission(
                submission, 2, SubmissionStatus.SENT, Instant.EPOCH,
                OrphanPhotosIT.content(photo)
            )
        );
    }

    private static SubmissionContent content(final UUID... photos) {
        return new SubmissionContent(
            SubmissionKind.PRECISE,
            new SubmissionPlace(
                new SubmissionPoint(17.062_09, 51.107_85), 4.5, true, "A-1",
                new SubmissionFloor("p2", 2, false)
            ),
            new BarrierDetails(BarrierGroup.OTHER, new BarrierType(5), 2, "opis", false),
            null, null, null, List.of(photos)
        );
    }

    /**
     * Klient S3 bez kubełka: lista zdjęć kończy się błędem magazynu.
     *
     * @since 0.1.0
     */
    private static final class NoBucket implements S3Client {

        @Override
        public String serviceName() {
            return S3Client.SERVICE_NAME;
        }

        @Override
        public void close() {
            // Klient bez połączenia nie ma czego zamykać.
        }

        @Override
        public ListObjectsV2Response listObjectsV2(final ListObjectsV2Request request) {
            throw NoSuchBucketException.builder().message(request.bucket()).build();
        }
    }
}
