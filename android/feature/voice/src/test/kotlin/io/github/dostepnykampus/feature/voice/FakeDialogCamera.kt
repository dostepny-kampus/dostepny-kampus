/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

/** Atrapa [DialogCamera]: kolejne uruchomienia oddają kolejne [photoIds]; `null` to aparat zamknięty bez zdjęcia. */
internal class FakeDialogCamera(vararg photoIds: String?) : DialogCamera {
    private val remaining = ArrayDeque(photoIds.toList())

    var launches = 0
        private set

    override suspend fun takePhoto(): String? {
        launches++
        check(remaining.isNotEmpty()) { "atrapa nie ma więcej zdjęć" }
        return remaining.removeFirst()
    }
}
