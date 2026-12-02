package com.samiy.financemanager.ui.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
expect fun BoxScope.PlatformLazyListScrollbar(
    state: LazyListState,
    modifier: Modifier = Modifier
)
