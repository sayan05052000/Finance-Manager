package com.samiy.financemanager.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

actual val isMobileTouchPlatform: Boolean = true

actual fun Modifier.platformHandPointer(): Modifier = this

@Composable
actual fun PlatformTooltip(
    tooltip: String,
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        content()
    }
}
