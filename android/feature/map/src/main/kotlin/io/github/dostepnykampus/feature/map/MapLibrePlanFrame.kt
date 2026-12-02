/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import io.github.dostepnykampus.feature.map.campus.PlanRenderState
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.style.PLAN_BUILDING
import io.github.dostepnykampus.feature.map.style.PLAN_ROOMS_LAYER
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView

/** Zgłasza do [render] pierwszą klatkę zawierającą pomieszczenia [plan] w widocznym obszarze [view]. */
@Composable
internal fun MapLibreMap.FollowPlanFrame(view: MapView, plan: ShownPlan?, render: PlanRenderState) {
    val selected by rememberUpdatedState(plan)
    DisposableEffect(view, this, plan?.building, render) {
        val listener =
            MapView.OnDidFinishRenderingFrameListener { _, _, _ ->
                val current = selected
                if (current != null && render.isPending(current) && hasRenderedRooms(view, current.building)) {
                    render.rendered(current.building)
                }
            }
        view.addOnDidFinishRenderingFrameListener(listener)
        onDispose {
            view.removeOnDidFinishRenderingFrameListener(listener)
            render.reset()
        }
    }
}

private fun MapLibreMap.hasRenderedRooms(view: MapView, symbol: String): Boolean {
    if (style?.isFullyLoaded != true) return false
    val bounds = RectF(0f, 0f, view.width.toFloat(), view.height.toFloat())
    return queryRenderedFeatures(bounds, PLAN_ROOMS_LAYER).any { it.getStringProperty(PLAN_BUILDING) == symbol }
}
