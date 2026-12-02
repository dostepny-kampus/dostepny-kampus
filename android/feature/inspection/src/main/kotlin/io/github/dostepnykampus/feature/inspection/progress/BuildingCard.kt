/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.inspection.progress

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import io.github.dostepnykampus.core.designsystem.card.BuildingNameLines
import io.github.dostepnykampus.core.designsystem.card.CardAction
import io.github.dostepnykampus.core.designsystem.card.ListItemCard
import io.github.dostepnykampus.core.designsystem.card.SymbolLayout
import io.github.dostepnykampus.core.model.inspection.BuildingProgress
import io.github.dostepnykampus.core.model.inspection.InspectionCoverage
import io.github.dostepnykampus.feature.inspection.R

private const val PERCENT = 100

/**
 * Karta budynku K1: znak budynku i nazwa z katalogu w układzie karty V1 ([SymbolLayout]), pod nazwą postęp
 * słowem, liczby zgłoszeń i wejścia sprawdzone na miejscu. K1 to Lista, więc wybór budynku to czynność „Otwórz”
 * w karcie, czytana przez TalkBack z symbolem, np. „Otwórz: A-1”, a nie cała karta-przycisk jak na V1. Budynek
 * szczegółowy pokazuje piętra z procentem, podstawowy „Obejrzany” albo „Nieobejrzany”.
 *
 * Wymagania: US11.1, US11.3, US11.4, BR-21, NFR-21, NFR-18, NFR-19
 *
 * @param building postęp budynku
 * @param name nazwa budynku z katalogu; `null` zostawia „Budynek A-1”
 * @param onOpen „Otwórz”: C5 budynku
 */
@Composable
internal fun BuildingCard(building: BuildingProgress, name: String?, onOpen: () -> Unit) {
    ListItemCard {
        val merged = Modifier.semantics(mergeDescendants = true) {}
        SymbolLayout(symbol = building.buildingSymbol, modifier = merged) {
            BuildingNameLines(symbol = building.buildingSymbol, name = name, isHeading = true)
            val coverage = building.coverage
            if (coverage is InspectionCoverage.Whole && coverage.isInspected) {
                InspectedLabel(stringResource(R.string.postep_obejrzany))
            } else {
                Text(coverageText(coverage))
            }
            Text(stringResource(R.string.postep_czeka, building.pendingSubmissions))
            Text(stringResource(R.string.postep_przyjete, building.acceptedSubmissions))
            if (building.coverage is InspectionCoverage.Floors) {
                val checked = building.entrancesCheckedOnSite
                Text(stringResource(R.string.postep_wejscia, checked, building.entrancesTotal))
            }
        }
        CardAction(
            text = stringResource(R.string.postep_otworz),
            onClick = onOpen,
            opensScreen = true,
            itemName = building.buildingSymbol,
        )
    }
}

@Composable
@ReadOnlyComposable
private fun coverageText(coverage: InspectionCoverage): String =
    when (coverage) {
        is InspectionCoverage.Floors -> {
            val (inspected, total) = coverage.floorsInspected to coverage.floorsTotal
            val percent = if (total == 0) 0 else inspected * PERCENT / total
            stringResource(R.string.postep_pietra, inspected, total, percent)
        }

        is InspectionCoverage.Whole -> {
            stringResource(if (coverage.isInspected) R.string.postep_obejrzany else R.string.postep_nieobejrzany)
        }
    }
