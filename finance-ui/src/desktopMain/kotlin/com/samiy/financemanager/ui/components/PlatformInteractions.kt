package com.samiy.financemanager.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.TooltipPlacement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens

actual val isMobileTouchPlatform: Boolean = false

actual fun Modifier.platformHandPointer(): Modifier =
    this.pointerHoverIcon(PointerIcon.Hand)

@OptIn(ExperimentalFoundationApi::class)
@Composable
actual fun PlatformTooltip(
    tooltip: String,
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    if (tooltip.isBlank()) {
        content()
        return
    }
    val p = FinMngrThemeTokens.palette
    TooltipArea(
        tooltip = {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = p.bgCardSecondary,
                border = BorderStroke(0.8.dp, p.borderLuminous),
                shadowElevation = 6.dp
            ) {
                Text(
                    text = tooltip,
                    color = p.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        },
        modifier = modifier,
        delayMillis = 450,
        tooltipPlacement = TooltipPlacement.ComponentRect(
            anchor = Alignment.BottomCenter,
            alignment = Alignment.BottomCenter,
            offset = DpOffset(0.dp, 6.dp)
        ),
        content = content
    )
}
