/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.plan

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PlanRenderStateTest {
    @Test
    fun waitsForSelectedBuilding() {
        val state = PlanRenderState()

        assertTrue(state.isPending(SIGN_PLAN), "przed klatką plan czeka")
        state.rendered("A-2")
        assertTrue(state.isPending(SIGN_PLAN), "klatka innego budynku nie kończy czekania")

        state.rendered(SIGN_PLAN.building)
        assertFalse(state.isPending(SIGN_PLAN), "klatka tego budynku kończy czekanie")
        assertFalse(state.isPending(SIGN_PLAN.copy(floor = "f1")), "zmiana piętra nie wymaga nowej klatki")
    }

    @Test
    fun waitsAgainAfterReset() {
        val state = PlanRenderState()
        state.rendered(SIGN_PLAN.building)

        state.reset()

        assertTrue(state.isPending(SIGN_PLAN), "po zmianie stylu plan znowu czeka")
    }

    @Test
    fun showsPickerForEmptyFloor() {
        val state = PlanRenderState()
        val rooms = SIGN_PLAN.rooms.getValue(SIGN_PLAN.floor).copy(rooms = emptyList())
        val plan = SIGN_PLAN.copy(rooms = SIGN_PLAN.rooms + (SIGN_PLAN.floor to rooms))

        assertFalse(state.isPending(plan), "puste piętro nie czeka na klatkę")
    }
}
