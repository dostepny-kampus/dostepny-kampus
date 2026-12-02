/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.plan

import io.github.dostepnykampus.feature.map.campus.PlanRenderState
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PlanRenderStateTest {
    @Test
    fun waitsForSelectedBuilding() {
        val state = PlanRenderState()

        assertTrue(state.isPending(SIGN_PLAN))
        state.rendered("A-2")
        assertTrue(state.isPending(SIGN_PLAN))

        state.rendered(SIGN_PLAN.building)
        assertFalse(state.isPending(SIGN_PLAN))
        assertFalse(state.isPending(SIGN_PLAN.copy(floor = "f1")))
    }

    @Test
    fun waitsAgainAfterReset() {
        val state = PlanRenderState()
        state.rendered(SIGN_PLAN.building)

        state.reset()

        assertTrue(state.isPending(SIGN_PLAN))
    }

    @Test
    fun showsPickerForEmptyFloor() {
        val state = PlanRenderState()
        val rooms = SIGN_PLAN.rooms.getValue(SIGN_PLAN.floor).copy(rooms = emptyList())
        val plan = SIGN_PLAN.copy(rooms = SIGN_PLAN.rooms + (SIGN_PLAN.floor to rooms))

        assertFalse(state.isPending(plan))
    }
}
