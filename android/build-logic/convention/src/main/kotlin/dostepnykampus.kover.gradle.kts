/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

import kotlinx.kover.gradle.plugin.dsl.CoverageUnit

plugins {
    id("org.jetbrains.kotlinx.kover")
}

/**
 * Moduły poza progiem pokrycia: kod `core:designsystem` uruchamiają tylko testy Robolectric (zrzuty Roborazzi),
 * a ich wykonania Kover nie rejestruje, więc moduł sprawdzają zrzuty.
 * Moduł `systemtest` to sam APK testów aplikacji uruchamiany z serwerem; nie ma kodu do pokrycia.
 */
val coverageExcludedProjects = setOf(":core:designsystem", ":systemtest")

/**
 * Klasy poza progiem pokrycia: widok MapLibre (`feature:map`) uruchamia natywną bibliotekę mapy na ARM,
 * której Robolectric nie wczytuje, więc testy JVM go nie wykonają. Widok sprawdza zrzut na emulatorze, a jego logika
 * (kamera, styl, dane, trafienie dotknięcia, nagłówek HTTP) jest w funkcjach JVM z testami i zostaje pod progiem.
 */
val coverageExcludedClasses =
    arrayOf(
        "io.github.dostepnykampus.feature.map.MapLibreMapView",
        "io.github.dostepnykampus.feature.map.MapLibreMapView$*",
    )

/**
 * Klasy generowane przez Hilt i Dagger: nikt ich nie pisze, a graf sprawdza Hilt przy budowie. Nazwy
 * z podkreśleniem tworzy tylko generator, bo ręczny kod ma nazwy klas bez podkreśleń (detekt `ClassNaming`).
 */
val generatedDiClasses =
    arrayOf(
        "*.Hilt_*", "*_Hilt*", "*.Dagger*", "*_*Factory", "*_*Factory$*", "*_MembersInjector", "*_GeneratedInjector",
        "*_ComponentTreeDeps", "hilt_aggregated_deps.*", "dagger.hilt.internal.*",
    )

/** Modele JSON generowane przy budowie z `api/openapi.yaml`; zgodność z kontraktem daje generator. */
val generatedContractClasses = arrayOf("io.github.dostepnykampus.core.network.json.*")

/**
 * Wariant raportu z klas, które wykonują testy jednostkowe: `debug` w modułach Androida i `jvm` w modułach JVM.
 * Raport łączny zbiera też wariant release, którego testy nie uruchamiają, i wymusza jego kompilację.
 */
val unitTestVariant = "jednostkowe"

kover {
    currentProject {
        createVariant(unitTestVariant) {
            add("debug", "jvm", optional = true)
        }
    }
    reports {
        total {
            verify {
                onCheck.set(false)
            }
        }
        filters {
            excludes {
                classes("*ComposableSingletons*", "*.BuildConfig", "*.R", "*.R$*")
                classes(*coverageExcludedClasses)
                classes(*generatedDiClasses)
                classes(*generatedContractClasses)
            }
        }
    }
}

pluginManager.withPlugin("com.android.application") {
    val modules = rootProject.subprojects.filter { it != project && it.buildFile.exists() }
    dependencies {
        modules.filter { it.path !in coverageExcludedProjects }.forEach { "kover"(project(it.path)) }
    }
    gradle.projectsEvaluated {
        val missing = modules.filterNot {
            it.pluginManager.hasPlugin("org.jetbrains.kotlinx.kover") &&
                it.pluginManager.hasPlugin("dostepnykampus.detekt")
        }
        check(missing.isEmpty()) {
            "Moduły bez convention plugins (Kover, detekt): ${missing.joinToString { it.path }}"
        }
    }
    kover.reports.variant(unitTestVariant) {
        verify {
            onCheck.set(true)
            rule {
                minBound(80, CoverageUnit.LINE)
                minBound(70, CoverageUnit.BRANCH)
            }
        }
    }
}
