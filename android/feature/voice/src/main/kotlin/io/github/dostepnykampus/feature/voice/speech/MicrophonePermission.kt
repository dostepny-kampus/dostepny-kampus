/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice.speech

/** Dostęp do mikrofonu dla dialogu głosowego; adapter nad uprawnieniem systemu jest w `app`. */
interface MicrophonePermission {
    /** `true`, gdy aplikacja ma już dostęp do mikrofonu. */
    fun isGranted(): Boolean

    /** Pyta osobę o dostęp do mikrofonu; `true` po przyznaniu. */
    suspend fun request(): Boolean
}

/** Pierwszy krok po wybraniu głosu. */
enum class VoiceStart {
    /** Mikrofon dostępny: dialog słucha. */
    LISTEN,

    /** Odmowa dostępu: formularz V4 bez głosu. */
    FORM_WITHOUT_VOICE,
}

/** Przy użyciu głosu bez dostępu do mikrofonu pyta o niego; odmowa prowadzi do V4 bez głosu. */
suspend fun startVoice(permission: MicrophonePermission): VoiceStart =
    if (permission.isGranted() || permission.request()) VoiceStart.LISTEN else VoiceStart.FORM_WITHOUT_VOICE
