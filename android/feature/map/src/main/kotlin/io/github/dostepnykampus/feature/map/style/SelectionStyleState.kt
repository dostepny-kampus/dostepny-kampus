/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import android.graphics.Bitmap

/** Zaznaczenie, obrazy podpisów i stany konturów wysłane do jednego wczytanego stylu. */
internal class SelectionStyleState {
    private val sent = mutableMapOf<Pair<Int, String>, Boolean>()
    private val images = mutableSetOf<String>()

    var look: SelectionLook? = null

    /** Ustawia stan [key] konturu [outline] na [value] w [target], tylko gdy różni się od wysłanego wcześniej. */
    fun send(target: MapStyleTarget, outline: Int, key: String, value: Boolean) {
        if (sent[outline to key] == value) return
        sent[outline to key] = value
        target.state(source = BUILDINGS_SOURCE, feature = outline, key = key, value = value)
    }

    /** Czy obraz [name] został już dodany do tego stylu. */
    fun hasImage(name: String): Boolean = name in images

    /** Dodaje obraz [image] pod nazwą [name] do [target], tylko jeśli jeszcze go tam nie było. */
    fun sendImage(target: MapStyleTarget, name: String, image: Bitmap) {
        if (images.add(name)) target.image(name, image)
    }
}

/**
 * Pokazuje zaznaczenie [look] w stylu z [campusMapStyle] i dodaje obrazy zaznaczenia [images]. Po wywołaniu styl
 * rysuje to samo co styl z [campusMapStyle] dla tego zaznaczenia. Kontury, obrazy, warstwy i dane aktualizuje
 * tylko przy zmianie względem wartości zapisanych w [sent] dla tego stylu.
 */
internal fun MapStyleTarget.showSelection(
    look: SelectionLook,
    images: Map<String, Bitmap> = emptyMap(),
    sent: SelectionStyleState = SelectionStyleState(),
) {
    val previous = sent.look
    images.forEach { (name, image) -> sent.sendImage(target = this, name = name, image = image) }
    showContourStates(look = look, previous = previous, sent = sent)
    showBuildingSelection(look = look, previous = previous)
    showChosenPoint(look = look, previous = previous)
    showBarriersSelection(look = look, previous = previous)
    showSelectionPlan(look = look, previous = previous)
    sent.look = look
}

private fun MapStyleTarget.showContourStates(
    look: SelectionLook,
    previous: SelectionLook?,
    sent: SelectionStyleState,
) {
    if (previous?.dimmed != look.dimmed) {
        look.dimmed.forEachIndexed { outline, isDimmed ->
            sent.send(target = this, outline = outline, key = DIMMED_STATE, value = isDimmed)
        }
    }
    if (previous?.underPlan != look.underPlan) {
        look.underPlan.forEachIndexed { outline, isUnder ->
            sent.send(target = this, outline = outline, key = UNDER_PLAN_STATE, value = isUnder)
        }
    }
}

private fun MapStyleTarget.showBuildingSelection(look: SelectionLook, previous: SelectionLook?) {
    if (previous?.selectedFilter != look.selectedFilter) {
        filter(layer = SELECTED_LAYER, filter = look.selectedFilter)
    }
    if (previous?.entrancesFilter != look.entrancesFilter) {
        filter(layer = ENTRANCES_LAYER, filter = look.entrancesFilter)
    }
    if (previous?.entrancesMinZoom != look.entrancesMinZoom) {
        minZoom(layer = ENTRANCES_LAYER, zoom = look.entrancesMinZoom)
    }
}

private fun MapStyleTarget.showChosenPoint(look: SelectionLook, previous: SelectionLook?) {
    if (previous?.chosenPoint?.data != look.chosenPoint.data) {
        data(source = CHOSEN_SOURCE, geoJson = geoJsonText(CHOSEN_SOURCE) { look.chosenPoint.data })
    }
    val hasBarrierPin = look.chosenPoint.barrierCaptionOffset != null
    val hadBarrierPin = previous?.chosenPoint?.barrierCaptionOffset != null
    val besideChanged = previous?.besideEntrance != look.besideEntrance
    if (previous == null || hadBarrierPin != hasBarrierPin || (hasBarrierPin && besideChanged)) {
        layout(layer = ENTRANCE_PIN_LAYER, property = "icon-offset", value = pinOffset(look))
    }
    val gapChanged =
        previous?.chosenPoint?.barrierCaptionOffset != look.chosenPoint.barrierCaptionOffset ||
            previous?.chosenPoint?.captionGap != look.chosenPoint.captionGap
    if (previous == null || gapChanged || (hasBarrierPin && besideChanged)) {
        layout(layer = ENTRANCE_CAPTION_LAYER, property = "icon-offset", value = captionOffset(look))
    }
}

private fun MapStyleTarget.showBarriersSelection(look: SelectionLook, previous: SelectionLook?) {
    if (previous?.barriersFilter != look.barriersFilter) {
        filter(layer = BARRIERS_LAYER, filter = look.barriersFilter)
    }
    if (previous?.besideEntrance != look.besideEntrance) {
        showBesideEntrance(look.besideEntrance)
    }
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
