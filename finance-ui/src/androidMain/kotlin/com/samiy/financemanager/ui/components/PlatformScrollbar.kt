package com.samiy.financemanager.ui.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun BoxScope.PlatformLazyListScrollbar(
    state: LazyListState,
    modifier: Modifier
) {
    // Mobile touch scrolling uses edge glow / overscroll natively.
}
