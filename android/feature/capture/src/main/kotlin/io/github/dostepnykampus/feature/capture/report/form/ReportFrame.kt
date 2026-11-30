/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.report.form

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.dostepnykampus.core.designsystem.bar.ActionScreenFrame
import io.github.dostepnykampus.core.designsystem.bar.PinnedActionBar
import io.github.dostepnykampus.core.designsystem.bar.PinnedButton

/** Układ formularza z nagłówkiem [title], powrotem [onBack] i czynnością [actionText] wywołującą [onSubmit]. */
@Composable
internal fun ReportFrame(
    title: String,
    onBack: () -> Unit,
    actionText: String,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    ActionScreenFrame(
        title = title,
        onBack = onBack,
        modifier = modifier,
        actions = { PinnedActionBar { PinnedButton(text = actionText, onClick = onSubmit) } },
        content = content,
    )
}
