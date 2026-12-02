package com.samiy.financemanager.ui.components

import androidx.compose.foundation.LocalScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens

@Composable
actual fun BoxScope.PlatformLazyListScrollbar(
    state: LazyListState,
    modifier: Modifier
) {
    val p = FinMngrThemeTokens.palette
    val style = LocalScrollbarStyle.current.copy(
        thickness = 7.dp,
        shape = RoundedCornerShape(100.dp),
        unhoverColor = p.borderLuminous.copy(alpha = 0.7f),
        hoverColor = p.accentCyan.copy(alpha = 0.85f)
    )
    CompositionLocalProvider(LocalScrollbarStyle provides style) {
        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(state),
            modifier = modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(end = 3.dp, top = 6.dp, bottom = 6.dp)
        )
    }
}
