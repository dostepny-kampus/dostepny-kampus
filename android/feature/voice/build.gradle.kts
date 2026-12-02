/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

plugins {
    id("dostepnykampus.android.feature")
    id("dostepnykampus.android.hilt")
}

dependencies {
    api(project(":core:model"))
    api(libs.androidx.lifecycle.viewmodel)
    api(libs.javax.inject)
    api(libs.kotlinx.coroutines.core)
    implementation(project(":core:data"))
    testImplementation(libs.kotlinx.coroutines.test)
}
