/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import android.graphics.Bitmap

/** Zaznaczenie i stany konturów wysłane do jednego wczytanego stylu. */
internal class SelectionStyleState {
    private val sent = mutableMapOf<Pair<Int, String>, Boolean>()

    var look: SelectionLook? = null

    /** Ustawia stan [key] konturu [outline] na [value] w [target], tylko gdy różni się od wysłanego wcześniej. */
    fun send(target: MapStyleTarget, outline: Int, key: String, value: Boolean) {
        if (sent[outline to key] == value) return
        sent[outline to key] = value
        target.state(source = BUILDINGS_SOURCE, feature = outline, key = key, value = value)
    }
}

/**
 * Pokazuje zaznaczenie [look] w stylu z [campusMapStyle] i dodaje obrazy zaznaczenia [images]. Po wywołaniu styl
 * rysuje to samo co styl z [campusMapStyle] dla tego zaznaczenia. Kontury i plan aktualizuje tylko przy zmianie
 * względem wartości zapisanych w [sent] dla tego stylu.
 */
internal fun MapStyleTarget.showSelection(
    look: SelectionLook,
    images: Map<String, Bitmap> = emptyMap(),
    sent: SelectionStyleState = SelectionStyleState(),
) {
    images.forEach { (name, image) -> image(name, image) }
    look.dimmed.forEachIndexed { outline, isDimmed ->
        sent.send(target = this, outline = outline, key = DIMMED_STATE, value = isDimmed)
    }
    look.underPlan.forEachIndexed { outline, isUnder ->
        sent.send(target = this, outline = outline, key = UNDER_PLAN_STATE, value = isUnder)
    }
    filter(layer = SELECTED_LAYER, filter = look.selectedFilter)
    filter(layer = ENTRANCES_LAYER, filter = look.entrancesFilter)
    minZoom(layer = ENTRANCES_LAYER, zoom = look.entrancesMinZoom)
    data(source = CHOSEN_SOURCE, geoJson = geoJsonText(CHOSEN_SOURCE) { look.chosenPoint.data })
    layout(layer = ENTRANCE_PIN_LAYER, property = "icon-offset", value = pinOffset(look))
    layout(layer = ENTRANCE_CAPTION_LAYER, property = "icon-offset", value = captionOffset(look))
    filter(layer = BARRIERS_LAYER, filter = look.barriersFilter)
    showBesideEntrance(look.besideEntrance)
    showSelectionPlan(look = look, previous = sent.look)
    sent.look = look
}

private fun MapStyleTarget.showSelectionPlan(look: SelectionLook, previous: SelectionLook?) {
    if (previous?.selectedPlanFilter != look.selectedPlanFilter) {
        filter(layer = SELECTED_PLAN_LAYER, filter = look.selectedPlanFilter)
    }
    if (previous?.labelsFilter != look.labelsFilter) filter(layer = LABELS_LAYER, filter = look.labelsFilter)
    val hasFloorChanged = previous == null || previous.planFloor != look.planFloor
    if (hasFloorChanged) showPlanFloor(floor = look.planFloor)
    if (previous?.planRoom != look.planRoom || hasFloorChanged) {
        showChosenRoom(floor = look.planFloor, room = look.planRoom)
    }
    if (previous?.roomSteps != look.roomSteps) {
        data(source = ROOM_STEPS_SOURCE, geoJson = geoJsonText(ROOM_STEPS_SOURCE) { look.roomSteps })
    }
    if (previous == null || previous.planBuilding != look.planBuilding) showPlanBarriers(look.planBuilding)
}
