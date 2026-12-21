package com.samiy.financemanager.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

expect val isMobileTouchPlatform: Boolean

expect fun Modifier.platformHandPointer(): Modifier

@Composable
expect fun PlatformTooltip(
    tooltip: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
)
