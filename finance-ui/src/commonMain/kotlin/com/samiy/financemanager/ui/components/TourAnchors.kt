package com.samiy.financemanager.ui.components

import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

enum class TourTarget {
    CHAT_BUTTON,
    MENU_BUTTON,
    AUTH_BUTTON,
    CYCLE_STRIP,
    ADD_BUTTON,
    OVERVIEW_TAB,
    CYCLE_TAB,
    HOLDINGS_TAB,
    LEDGER_TAB,
    ACCOUNTS_TAB
}

@Stable
class TourAnchorRegistry {
    val bounds = mutableStateMapOf<TourTarget, Rect>()

    fun update(target: TourTarget, rect: Rect) {
        if (bounds[target] != rect) {
            bounds[target] = rect
        }
    }
}

val LocalTourAnchors = compositionLocalOf<TourAnchorRegistry?> { null }

fun Modifier.tourAnchor(target: TourTarget): Modifier = composed {
    val reg = LocalTourAnchors.current
    if (reg == null) {
        this
    } else {
        this.onGloballyPositioned { coords ->
            if (coords.isAttached) {
                reg.update(target, coords.boundsInRoot())
            }
        }
    }
}
