/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

plugins {
    id("dostepnykampus.android.library")
    id("dostepnykampus.android.compose")
    id("dostepnykampus.android.hilt")
    id("dostepnykampus.android.robolectric")
}

kotlin {
    explicitApi()
}

dependencies {
    api(project(":core:designsystem"))
    api(project(":core:model"))
    api(libs.androidx.compose.runtime)
    api(libs.dagger)
    api(libs.javax.inject)
    api(libs.kotlinx.serialization.json)
    api(libs.okhttp)
    implementation(libs.hilt.core)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.maplibre.android)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.junit4)
    testImplementation(libs.androidx.activity)
    testImplementation(libs.androidx.compose.ui.test)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric.annotations)
    testImplementation(libs.androidx.compose.ui.test.manifest)
}
