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
    GUIDE_BUTTON,
    MENU_BUTTON,
    AUTH_BUTTON,
    CYCLE_STRIP,
    ADD_BUTTON,
    OVERVIEW_TAB,
    CYCLE_TAB,
    CYCLE_ACTIONS,
    HOLDINGS_TAB,
    LEDGER_TAB,
    ACCOUNTS_TAB,
    ACCOUNTS_CATEGORIES,
    ACCOUNTS_BANKS,
    ACCOUNTS_BANK_TX,
    ACCOUNTS_LOANS,
    ACCOUNTS_LOAN_TX,
    ACCOUNTS_CARDS,
    ACCOUNTS_CARD_TX,
    ACCOUNTS_SIPS,
    ACCOUNTS_GOALS,
    ACCOUNTS_INSURANCE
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
