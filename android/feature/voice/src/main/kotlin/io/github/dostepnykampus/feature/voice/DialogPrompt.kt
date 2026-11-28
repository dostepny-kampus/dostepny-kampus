/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

import java.util.Locale
import java.util.ResourceBundle

/**
 * Odpowiedź dialogu; tekst jest w zasobach modułu `odpowiedzi.properties`.
 *
 * @property key klucz tekstu w zasobach
 */
enum class DialogPrompt(internal val key: String) {
    /** Pytanie o grupę barier. */
    ASK_BARRIER_GROUP("pytanie.grupa"),

    /** Potwierdzenie grupy barier i prośba o zdjęcie. */
    ASK_PHOTO("pytanie.zdjecie"),

    /** Aparat zamknięty bez zdjęcia: propozycja ponownej próby. */
    PHOTO_MISSING("brak.zdjecia"),

    /** Podsumowanie zgłoszenia jednym zdaniem i pytanie „tak/nie” przed wysłaniem. */
    CONFIRM("potwierdzenie"),

    /** Zgłoszenie potwierdzone. */
    CONFIRMED("potwierdzone"),

    /** Zgłoszenie anulowane. */
    CANCELLED("anulowane"),
}

/** Tekst, który dialog wypowiada w tym stanie; nazwa grupy barier pochodzi z ramki. */
fun QuickReportDialog.spokenText(): String {
    val groupName = frame.barrierGroup?.let { RESPONSES.getString("grupa.${it.name}") }.orEmpty()
    return RESPONSES.getString(prompt.key).replace(oldValue = "{0}", newValue = groupName)
}

private val RESPONSES: ResourceBundle =
    ResourceBundle.getBundle("io.github.dostepnykampus.feature.voice.odpowiedzi", Locale.ROOT)
