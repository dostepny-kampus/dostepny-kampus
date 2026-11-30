/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.submission.sync

import io.github.dostepnykampus.core.data.server.ServerEdit
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.data.submission.own.isOwnHistory
import io.github.dostepnykampus.core.data.submission.own.keepingServerState
import io.github.dostepnykampus.core.data.submission.own.toOwnSubmissionEntity
import io.github.dostepnykampus.core.database.cache.ServerCopyDao
import io.github.dostepnykampus.core.database.submission.OwnSubmissionDao
import io.github.dostepnykampus.core.database.submission.OwnSubmissionState
import io.github.dostepnykampus.core.database.submission.PendingPhotoEntity
import io.github.dostepnykampus.core.database.submission.PendingSubmissionDao
import io.github.dostepnykampus.core.database.submission.PendingSubmissionEntity
import io.github.dostepnykampus.core.database.submission.PendingSubmissionWithPhotos
import io.github.dostepnykampus.core.model.submission.Submission
import io.github.dostepnykampus.core.model.submission.SubmissionContent
import io.github.dostepnykampus.core.network.ServerFailure
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.CoroutineContext

/**
 * Zdjęcie do wysłania po treści zgłoszenia.
 *
 * Wymagania: BR-7
 *
 * @property photoId identyfikator UUID zdjęcia nadany w telefonie
 * @property path ścieżka pliku JPEG w pamięci aplikacji
 */
public data class PendingPhotoDraft(val photoId: String, val path: String)

/**
 * Zgłoszenie Zbierającego poprawiane z listy „Moje zgłoszenia”.
 *
 * Wymagania: US8.3
 *
 * @property id identyfikator poprawianego zgłoszenia; zapis go nie zmienia, więc nie powstaje duplikat
 * @property baseVersion wersja z serwera, od której zaczęto poprawkę; `null`, gdy zgłoszenie jest tylko w telefonie
 */
public data class EditedSubmission(val id: String, val baseVersion: Int?)

/** Wiersz zdjęcia z projektu do zapisania w bazie. */
internal fun PendingPhotoDraft.toPendingPhotoEntity(submissionId: String): PendingPhotoEntity =
    PendingPhotoEntity(
        submissionId = submissionId,
        photoId = photoId,
        path = path,
        isUploaded = false,
    )

/**
 * SENT: wysłane; LATER: brak sieci, awaria serwera (5xx) albo limit żądań (429), spróbować później;
 * LOGIN_EXPIRED: 401, czekać na ponowne zalogowanie; REFUSED: inna odmowa serwera;
 * REPLACED: w trakcie wysyłki zapisano poprawkę, więc wynik dotyczy starej treści i wiersz idzie od nowa.
 *
 * Wymagania: BR-9, BR-26
 */
internal enum class Outcome { SENT, LATER, LOGIN_EXPIRED, REFUSED, REPLACED }

/**
 * Wywołania serwera zgłoszeń, z których korzysta kolejka (`SubmissionsApi`).
 *
 * Wymagania: BR-10
 *
 * @property subject identyfikator bieżącego konta
 * @property create nowe zgłoszenie (`POST /submissions`)
 * @property putPhoto zdjęcie zgłoszenia (`PUT /submissions/{id}/photos/{photoId}`)
 * @property update edycja z wersją bazową (`PUT /submissions/{id}`)
 */
public data class SubmissionServer(
    val subject: () -> String?,
    val create: suspend (owner: String, id: String, content: SubmissionContent) -> ServerReply<Submission>,
    val putPhoto: suspend (owner: String, id: String, photo: String, jpeg: ByteArray) -> ServerReply<Unit>,
    val update: suspend (sub: String, id: String, version: Int, content: SubmissionContent) -> ServerReply<ServerEdit>,
)

/**
 * Identyfikator i chwila zapisu nowego zgłoszenia w kolejce; testy podają własne.
 *
 * Wymagania: BR-9
 *
 * @property newId identyfikator zgłoszenia w telefonie, raz na zgłoszenie
 * @property nowMillis zegar chwili zapisu
 */
public data class SubmissionStamps(
    val newId: () -> String = { UUID.randomUUID().toString() },
    val nowMillis: () -> Long = System::currentTimeMillis,
)

/**
 * Kolejka zgłoszeń: zapis w telefonie i wysyłanie od najstarszego. Bez sieci albo po błędzie serwera zgłoszenie
 * zostaje, a kolejna próba wysyła treść raz i tylko brakujące zdjęcia, z tym samym identyfikatorem. [onSaved] planuje
 * wysyłkę po powrocie sieci. Poprawka ([saveEdit]) zastępuje wiersz zgłoszenia i idzie jako [SubmissionServer.update] z
 * wersją bazową. Po 401 wysyłka czeka na [onLoggedIn] ([loginExpired]). Zgłoszenia Zbierającego trafiają też do
 * historii wysłanych. Chwile zapisu z [SubmissionStamps.nowMillis] rosną ściśle, a serwer jest wołany poza blokadą.
 *
 * Wymagania: NFR-5, US9.1, US9.2, BR-9, NFR-8, NFR-6, US8.3, BR-10, BR-26, US14.4, US8
 */
public class SubmissionQueue internal constructor(
    private val store: PendingSubmissionDao,
    private val ioContext: CoroutineContext = Dispatchers.IO,
    private val server: SubmissionServer,
    private val stamps: SubmissionStamps = SubmissionStamps(),
    private val onSaved: () -> Unit = {},
    records: SentRecords = SentRecords(),
) {
    private val sending = Mutex()
    private val history = records.history
    private val conflicts = records.conflicts
    private val results = SentResults(store = store, records = records, ioContext = ioContext)
    private val lastSavedAt = AtomicLong(Long.MIN_VALUE)
    private val logins = AtomicLong()
    private val expired = MutableStateFlow(false)

    /** `true` po odpowiedzi 401 aż do [onLoggedIn]: aplikacja prosi o ponowne zalogowanie. Wymagania: BR-26 */
    public val loginExpired: StateFlow<Boolean> = expired.asStateFlow()

    /**
     * Kolejka na zgłoszeniach z [store], z historią Zbierającego.
     *
     * @param store zgłoszenia zapisane w telefonie
     * @param ioContext kontekst zapisu i odczytu bazy
     * @param server wywołania serwera zgłoszeń
     * @param stamps identyfikator i chwila zapisu nowego zgłoszenia
     * @param onSaved planowanie wysyłki po zapisie
     */
    public constructor(
        store: SubmissionStore,
        ioContext: CoroutineContext = Dispatchers.IO,
        server: SubmissionServer,
        stamps: SubmissionStamps = SubmissionStamps(),
        onSaved: () -> Unit = {},
    ) : this(
        store = store.pending,
        ioContext = ioContext,
        server = server,
        stamps = stamps,
        onSaved = onSaved,
        records = SentRecords(history = store.history, conflicts = store.conflicts),
    )

    /**
     * Kolejka bez historii i bez edycji na serwerze: poprawka z wersją bazową zostaje w telefonie jak odmowa (404).
     *
     * @param store zgłoszenia zapisane w telefonie; historia Zbierającego zostaje nieużyta
     * @param ioContext kontekst zapisu i odczytu bazy
     * @param subject identyfikator bieżącego konta
     * @param create utworzenie zgłoszenia na serwerze
     * @param putPhoto wysłanie zdjęcia zgłoszenia
     * @param onSaved planowanie wysyłki po zapisie
     */
    public constructor(
        store: SubmissionStore,
        ioContext: CoroutineContext = Dispatchers.IO,
        subject: () -> String?,
        create: suspend (id: String, content: SubmissionContent) -> ServerReply<Submission>,
        putPhoto: suspend (submissionId: String, photoId: String, jpeg: ByteArray) -> ServerReply<Unit>,
        onSaved: () -> Unit = {},
    ) : this(
        store = store.pending,
        ioContext = ioContext,
        server =
            SubmissionServer(
                subject = subject,
                create = { _, id, content -> create(id, content) },
                putPhoto = { _, id, photo, jpeg -> putPhoto(id, photo, jpeg) },
                update = { _, _, _, _ -> ServerReply.Missing },
            ),
        onSaved = onSaved,
    )

    /**
     * Zapisuje zgłoszenie w kolejce z nowym identyfikatorem w telefonie.
     * Awaria planowania wysyłki nie może zgubić zapisanego zgłoszenia.
     *
     * Wymagania: BR-9, NFR-5, BR-7, BR-8
     *
     * @param content treść zgłoszenia
     * @param photos zdjęcia do wysłania; identyfikatory wracają w [content]
     * @throws SaveRefusedException zdjęcia nie odpowiadają treści
     */
    public suspend fun save(content: SubmissionContent, photos: List<PendingPhotoDraft>): SavedSubmission {
        requireMatchingPhotos(content, photos)
        val owner = server.subject() ?: throw queueOwnerChanged()
        val id = stamps.newId()
        val savedAt = lastSavedAt.nextAfter(stamps.nowMillis())
        val entity = content.toPendingSubmissionEntity(id = id, savedAtMillis = savedAt).copy(ownerSub = owner)
        store.together {
            store.save(entity, photos.map { it.toPendingPhotoEntity(submissionId = id) })
            remember(entity, OwnCopy(content = content, photoPaths = photos.map { it.path }))
        }
        runCatching(onSaved)
        return SavedSubmission(id = id)
    }

    /**
     * Sprzątanie przy starcie: usuwa z [dir] pliki zdjęć, których nie ma w kolejce, w [kept] ani w historii
     * zgłoszeń przed decyzją.
     *
     * Wymagania: NFR-5, US8.3
     *
     * @param dir katalog zdjęć zgłoszeń; odczytany poza wątkiem głównym
     * @param kept pliki zdjęć odtworzonych szkiców
     */
    public suspend fun deleteOrphanPhotos(dir: () -> File, kept: Set<String>) {
        val undecided = history?.undecidedContents().orEmpty()
        val all = kept + ownPhotoPaths(undecided)
        deleteOrphanPhotos(store = store, dir = dir, kept = all, nowMillis = stamps.nowMillis(), ioContext = ioContext)
    }

    /**
     * Zapisuje poprawkę zgłoszenia z C3 pod jego identyfikatorem, więc kolejka nie ma dwóch wersji.
     *
     * Wymagania: US8.3, BR-9, BR-7, BR-8, BR-10
     *
     * @param edited poprawiane zgłoszenie
     * @param content nowa treść zgłoszenia
     * @param photos zdjęcia do wysłania; identyfikatory wracają w [content]
     * @throws SaveRefusedException zdjęcia nie odpowiadają treści, serwer ma już zgłoszenie, a telefon nie zna
     *   jego wersji, albo zgłoszenie czeka na wybór wersji
     */
    public suspend fun saveEdit(edited: EditedSubmission, content: SubmissionContent, photos: List<PendingPhotoDraft>) {
        requireMatchingPhotos(content, photos)
        val owner = server.subject() ?: throw queueOwnerChanged()
        val replaced =
            results.locked {
                val savedAt = lastSavedAt.nextAfter(stamps.nowMillis())
                val fresh = content.toPendingSubmissionEntity(id = edited.id, savedAtMillis = savedAt)
                var paths = emptyList<String>()
                store.together {
                    if (store.belongsToAnotherAccount(edited.id, owner)) throw queueOwnerChanged()
                    conflicts?.let { copies -> requireNoVersionChoice(id = edited.id, conflicts = copies) }
                    val version = baseVersionOf(edited = edited, store = store, history = history)
                    val entity = fresh.copy(baseVersion = version, ownerSub = owner)
                    paths = store.save(entity, photos.map { it.toPendingPhotoEntity(submissionId = edited.id) })
                    remember(entity, OwnCopy(content = content, photoPaths = photos.map { it.path }))
                }
                paths
            }
        deletePhotoFiles(replaced, ioContext)
        runCatching(onSaved)
    }

    /**
     * Wysyła zgłoszenia od najstarszych: treść raz, potem tylko nie wysłane zdjęcia. Bez sieci, przy 5xx, 429 albo 401
     * kończy do kolejnej próby albo zalogowania. Inna odmowa (4xx) i wiersz, którego telefon nie odczyta, zostawiają
     * zgłoszenie jako odrzucone do ponownego zapisu ([saveEdit]), a wysyłka idzie dalej. Kolejka jest czytana po każdym
     * zgłoszeniu, więc zapisane w trakcie idzie w tym samym przebiegu; każde jest próbowane raz na przebieg, a poprawka
     * zapisana w trakcie wysyłki tego zgłoszenia idzie zaraz po niej.
     *
     * Wymagania: BR-9, BR-26, NFR-5, US9.2
     *
     * @return `false`, gdy trzeba spróbować później; `true`, gdy wysyłka doszła do końca kolejki albo czeka
     *   na zalogowanie, a nie na czas
     */
    public suspend fun sendAll(): Boolean =
        sending.withLock {
            val login = logins.get()
            val owner = server.subject()
            val stop =
                when {
                    owner == null -> Outcome.LOGIN_EXPIRED.takeIf { store.all().isNotEmpty() }
                    expired.value -> Outcome.LOGIN_EXPIRED
                    else -> sendUntilStop(owner)
                }
            synchronized(logins) {
                val current = server.subject()
                val isSameAccount = current == owner || current == null
                if (login == logins.get() && stop == Outcome.LOGIN_EXPIRED && isSameAccount) {
                    expired.value = true
                }
            }
            stop != Outcome.LATER
        }

    /** Po ponownym zalogowaniu wysyłka rusza sama, bez działania Zbierającego. Wymagania: BR-26, US14.4 */
    internal fun onLoggedIn() {
        synchronized(logins) {
            logins.incrementAndGet()
            expired.value = false
        }
        runCatching(onSaved)
    }

    private suspend fun remember(entity: PendingSubmissionEntity, copy: OwnCopy) {
        val own = history ?: return
        if (!entity.isOwnHistory()) return
        val row = entity.toOwnSubmissionEntity().copy(contentJson = ownCopyJson(entity.id, copy))
        own.save(row.keepingServerState(own.find(entity.id)))
    }

    private suspend fun sendUntilStop(owner: String): Outcome? {
        val tried = mutableSetOf<String>()
        val outcomes = mutableListOf<Outcome>()
        var stop: Outcome? = null
        var next = nextFor(owner, tried)
        while (next != null && stop == null && server.subject() == owner) {
            val outcome = sendOne(next, owner)
            outcomes += outcome
            if (outcome != Outcome.REPLACED) tried += next.submission.id
            stop = outcome.takeIf { it == Outcome.LATER || it == Outcome.LOGIN_EXPIRED }
            next = nextFor(owner, tried)
        }
        if (outcomes.isNotEmpty()) {
            Timber.i("Przebieg wysyłki zgłoszeń: %s, zatrzymanie: %s", outcomes.groupingBy { it }.eachCount(), stop)
        }
        return stop
    }

    private suspend fun nextFor(owner: String, tried: Set<String>): PendingSubmissionWithPhotos? =
        store.all().firstOrNull { it.submission.ownerSub == owner && it.submission.id !in tried }

    private suspend fun sendOne(item: PendingSubmissionWithPhotos, owner: String): Outcome =
        if (item.submission.isCreatedOnServer) {
            sendRemaining(item, owner)
        } else {
            val status = sendContent(item, owner)
            if (status == Outcome.SENT) sendRemaining(item, owner) else status
        }

    private suspend fun sendContent(item: PendingSubmissionWithPhotos, owner: String): Outcome {
        val version = item.submission.baseVersion
        val content = item.toSubmissionContentOrNull() ?: return results.unreadable(item)
        val result: ServerReply<*>
        val outcome =
            if (version == null) {
                result = server.create(owner, item.submission.id, content)
                outcomeOf(result)
            } else {
                val edit = server.update(owner, item.submission.id, version, content)
                result = edit
                editOutcome(edit)
            }
        return results.content(item, result, outcome)
    }

    private suspend fun sendRemaining(item: PendingSubmissionWithPhotos, owner: String): Outcome {
        for (photo in item.photos.filterNot { it.isUploaded }) {
            val jpeg = jpeg(photo.path, ioContext)
            val result = jpeg?.let { server.putPhoto(owner, item.submission.id, photo.photoId, it) }
            val outcome = results.photo(item, photo.photoId, result)
            if (outcome != Outcome.SENT) return outcome
        }
        return results.finish(item)
    }
}

/** Plik zdjęcia do wysłania; `null`, gdy telefon go nie odczyta. */
internal suspend fun jpeg(path: String, ioContext: CoroutineContext): ByteArray? =
    withContext(ioContext) {
        try {
            File(path).readBytes()
        } catch (_: IOException) {
            null
        }
    }

/**
 * Usuwa pliki zdjęć, których kolejka już nie potrzebuje: po wysłaniu całego zgłoszenia albo po zastąpieniu zdjęcia
 * poprawką. Pliki zgłoszenia czekającego zostają, bo poprawka z C3 może je jeszcze pokazać i wysłać.
 */
internal suspend fun deletePhotoFiles(paths: List<String>, ioContext: CoroutineContext) {
    if (paths.isNotEmpty()) withContext(ioContext) { paths.forEach { File(it).delete() } }
}

/**
 * Wersja bazowa poprawki [edited]: z C3, z poprzedniej poprawki w kolejce albo z historii po utworzeniu. Gdy serwer
 * ma już zgłoszenie, a wersja nie jest znana, zapis jest odrzucony, bo utworzenie z tym samym identyfikatorem
 * byłoby duplikatem; zgłoszenie tylko w telefonie zostaje bez wersji i idzie jako utworzenie.
 *
 * Wymagania: BR-9, BR-10
 */
internal suspend fun baseVersionOf(
    edited: EditedSubmission,
    store: PendingSubmissionDao,
    history: OwnSubmissionDao?,
): Int? {
    val pending = store.all().firstOrNull { it.submission.id == edited.id }?.submission
    val own = history?.find(edited.id)
    val version = edited.baseVersion ?: pending?.baseVersion ?: own?.serverVersion
    val isOnServer = pending?.isCreatedOnServer == true || own?.state == OwnSubmissionState.SENT
    if (version == null && isOnServer) {
        throw SaveRefusedException(
            reason = SaveRefusal.UNKNOWN_VERSION,
            message = "Serwer ma już zgłoszenie ${edited.id}, a wersja jest nieznana (BR-10)",
        )
    }
    return version
}

/**
 * Odrzuca poprawkę zgłoszenia [id], które czeka na wybór wersji: kopia wersji z serwera w [conflicts] powstaje razem
 * z odmową 409 i znika dopiero po wyborze w C4, a inne odmowy jej nie mają.
 *
 * Wymagania: US9.3, BR-10
 */
internal suspend fun requireNoVersionChoice(id: String, conflicts: ServerCopyDao) {
    if (conflicts.get(serverVersionKey(id)) != null) throw versionChoicePending(id)
}

internal fun requireMatchingPhotos(content: SubmissionContent, photos: List<PendingPhotoDraft>) {
    if (photos.map { it.photoId } != content.photoIds) {
        throw SaveRefusedException(
            reason = SaveRefusal.PHOTOS_MISMATCH,
            message = "Zdjęcia w kolejce muszą odpowiadać identyfikatorom treści (BR-7, BR-8)",
        )
    }
}

internal fun outcomeOf(result: ServerReply<*>): Outcome =
    when (result) {
        ServerReply.Offline -> Outcome.LATER
        is ServerReply.Fault -> serverOutcome(result.code)
        ServerReply.Missing -> Outcome.REFUSED
        is ServerReply.Ok -> Outcome.SENT
    }

/**
 * Wynik edycji [result]: konflikt wersji (409) zostaje w telefonie jako „Nie wysłano”, bez ponawiania w kółko.
 * Numer wersji z serwera trafia do wiersza kolejki i historii, więc ponowny zapis poprawki idzie od niej, a cała
 * wersja z serwera do kopii w telefonie.
 *
 * Wymagania: US9.3, BR-10
 */
internal fun editOutcome(result: ServerReply<ServerEdit>): Outcome =
    if (result is ServerReply.Ok && result.value is ServerEdit.Conflict) {
        Outcome.REFUSED
    } else {
        outcomeOf(result)
    }

internal fun serverOutcome(code: Int): Outcome =
    when (ServerFailure.fromCode(code)) {
        ServerFailure.TRY_LATER -> Outcome.LATER
        ServerFailure.SIGN_IN -> Outcome.LOGIN_EXPIRED
        ServerFailure.REFUSED -> Outcome.REFUSED
    }

internal fun AtomicLong.nextAfter(now: Long): Long = updateAndGet { last -> maxOf(a = now, b = last + 1) }
