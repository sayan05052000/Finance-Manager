package com.samiy.financemanager.ui.dialogs
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.ui.components.LocalTourAnchors
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.platformHandPointer
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import kotlin.math.roundToInt

private enum class ArrowDirection { UP, DOWN, LEFT, NONE }

@Composable
fun GuidedTourOverlay(
    steps: List<GuidedTourStep>,
    stepIndex: Int,
    isMandatory: Boolean = false,
    onStepChange: (Int) -> Unit,
    onOpenGuide: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (steps.isEmpty()) return
    val p = FinMngrThemeTokens.palette
    val idx = stepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[idx]
    val isLastStep = idx == steps.lastIndex
    val accentColor = if (isLastStep) p.mint else p.accentCyan
    val registry = LocalTourAnchors.current
    val rawRect = registry?.bounds?.get(step.target)

    val density = LocalDensity.current
    val pulse by rememberInfiniteTransition(label = "tour_pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(1100), repeatMode = RepeatMode.Reverse),
        label = "tour_ring"
    )

    var overlayOrigin by remember { mutableStateOf(Offset.Zero) }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .navigationBarsPadding()
            .onGloballyPositioned { coords ->
                if (coords.isAttached) overlayOrigin = coords.positionInRoot()
            }
            // Swallow background taps cleanly so the user moves deliberately with Next / Skip
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val padPx = with(density) { 4.dp.toPx() }
        val gapPx = with(density) { 12.dp.toPx() }
        val edgeMarginPx = with(density) { 14.dp.toPx() }
        val cornerPx = with(density) { 11.dp.toPx() }
        val arrowSizePx = with(density) { 12.dp.toPx() }

        val targetRect: Rect? = rawRect?.let { r ->
            Rect(
                left = (r.left - overlayOrigin.x - padPx).coerceAtLeast(0f),
                top = (r.top - overlayOrigin.y - padPx).coerceAtLeast(0f),
                right = (r.right - overlayOrigin.x + padPx).coerceAtMost(widthPx),
                bottom = (r.bottom - overlayOrigin.y + padPx).coerceAtMost(heightPx)
            )
        }

        // Dimmed backdrop with transparent cutout + glowing halo ring over target
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = Color.Black.copy(alpha = if (p.isDark) 0.78f else 0.60f))
            if (targetRect != null && targetRect.width > 4f && targetRect.height > 4f) {
                val tl = Offset(targetRect.left, targetRect.top)
                val sz = Size(targetRect.width, targetRect.height)
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = tl,
                    size = sz,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear
                )
                val ringExpand = 4f * pulse
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.88f),
                    topLeft = tl,
                    size = sz,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = with(density) { 2.5.dp.toPx() })
                )
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.28f + 0.25f * pulse),
                    topLeft = Offset(tl.x - ringExpand, tl.y - ringExpand),
                    size = Size(sz.width + ringExpand * 2f, sz.height + ringExpand * 2f),
                    cornerRadius = CornerRadius(cornerPx + ringExpand, cornerPx + ringExpand),
                    style = Stroke(width = with(density) { 2.dp.toPx() })
                )
            }
        }

        val maxCardW = (widthPx - edgeMarginPx * 2f).coerceAtMost(with(density) { 368.dp.toPx() })
        val measuredW = if (cardSize.width > 0) cardSize.width.toFloat() else maxCardW
        val measuredH = if (cardSize.height > 0) cardSize.height.toFloat() else with(density) { 220.dp.toPx() }

        val arrowDir: ArrowDirection
        val cardLeftPx: Float
        val cardTopPx: Float

        if (targetRect == null) {
            arrowDir = ArrowDirection.NONE
            cardLeftPx = ((widthPx - measuredW) / 2f).coerceAtLeast(edgeMarginPx)
            cardTopPx = ((heightPx - measuredH) / 2f).coerceAtLeast(edgeMarginPx)
        } else if (targetRect.right < widthPx * 0.24f && targetRect.center.y > heightPx * 0.14f && targetRect.center.y < heightPx * 0.86f) {
            // Left desktop rail item -> point left from card placed to the right
            arrowDir = ArrowDirection.LEFT
            cardLeftPx = (targetRect.right + gapPx).coerceIn(edgeMarginPx, (widthPx - measuredW - edgeMarginPx).coerceAtLeast(edgeMarginPx))
            cardTopPx = (targetRect.center.y - measuredH / 2f).coerceIn(edgeMarginPx, (heightPx - measuredH - edgeMarginPx).coerceAtLeast(edgeMarginPx))
        } else if (targetRect.center.y < heightPx * 0.45f) {
            // Top bar element -> card below, arrow pointing UP
            arrowDir = ArrowDirection.UP
            cardLeftPx = (targetRect.center.x - measuredW / 2f).coerceIn(edgeMarginPx, (widthPx - measuredW - edgeMarginPx).coerceAtLeast(edgeMarginPx))
            cardTopPx = (targetRect.bottom + gapPx).coerceAtMost((heightPx - measuredH - edgeMarginPx).coerceAtLeast(edgeMarginPx))
        } else {
            // Bottom nav / FAB -> card above, arrow pointing DOWN
            arrowDir = ArrowDirection.DOWN
            cardLeftPx = (targetRect.center.x - measuredW / 2f).coerceIn(edgeMarginPx, (widthPx - measuredW - edgeMarginPx).coerceAtLeast(edgeMarginPx))
            cardTopPx = (targetRect.top - gapPx - measuredH).coerceAtLeast(edgeMarginPx)
        }

        // Draw directional triangular arrow connecting the coachmark card to the highlighted target
        if (targetRect != null && arrowDir != ArrowDirection.NONE) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val path = Path()
                val arrowMarginPx = with(density) { 24.dp.toPx() }
                when (arrowDir) {
                    ArrowDirection.UP -> {
                        val tipX = targetRect.center.x.coerceIn(cardLeftPx + arrowMarginPx, (cardLeftPx + measuredW - arrowMarginPx).coerceAtLeast(cardLeftPx + arrowMarginPx))
                        val baseY = cardTopPx + 1f
                        path.moveTo(tipX, baseY - arrowSizePx)
                        path.lineTo(tipX - arrowSizePx, baseY)
                        path.lineTo(tipX + arrowSizePx, baseY)
                        path.close()
                    }
                    ArrowDirection.DOWN -> {
                        val tipX = targetRect.center.x.coerceIn(cardLeftPx + arrowMarginPx, (cardLeftPx + measuredW - arrowMarginPx).coerceAtLeast(cardLeftPx + arrowMarginPx))
                        val baseY = cardTopPx + measuredH - 1f
                        path.moveTo(tipX, baseY + arrowSizePx)
                        path.lineTo(tipX - arrowSizePx, baseY)
                        path.lineTo(tipX + arrowSizePx, baseY)
                        path.close()
                    }
                    ArrowDirection.LEFT -> {
                        val tipY = targetRect.center.y.coerceIn(cardTopPx + arrowMarginPx, (cardTopPx + measuredH - arrowMarginPx).coerceAtLeast(cardTopPx + arrowMarginPx))
                        val baseX = cardLeftPx + 1f
                        path.moveTo(baseX - arrowSizePx, tipY)
                        path.lineTo(baseX, tipY - arrowSizePx)
                        path.lineTo(baseX, tipY + arrowSizePx)
                        path.close()
                    }
                    ArrowDirection.NONE -> Unit
                }
                drawPath(path = path, color = accentColor)
            }
        }

        // Floating pointer bubble card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = p.bgCard,
            border = BorderStroke(1.3.dp, accentColor),
            shadowElevation = 14.dp,
            modifier = Modifier
                .offset { IntOffset(cardLeftPx.roundToInt(), cardTopPx.roundToInt()) }
                .widthIn(max = 368.dp)
                .heightIn(max = (maxHeight - 28.dp).coerceAtLeast(180.dp))
                .fillMaxWidth()
                .animateContentSize(animationSpec = tween(durationMillis = 180))
                .onSizeChanged { cardSize = it }
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isLastStep) p.greenBg else p.accentBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isLastStep) FinMngrIcons.CheckCircle else step.icon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        PillChip(
                            label = if (isLastStep) "FINAL STOP • ${step.badge}" else "${idx + 1} OF ${steps.size} • ${step.badge}",
                            textColor = accentColor,
                            containerColor = if (isLastStep) p.greenBg else p.accentBg
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = { onFinish(); onOpenGuide() },
                            modifier = Modifier.size(28.dp).platformHandPointer()
                        ) {
                            Icon(FinMngrIcons.MenuBook, "Open Full Guide", tint = p.violet, modifier = Modifier.size(16.dp))
                        }
                        if (!isMandatory) {
                            IconButton(onClick = onFinish, modifier = Modifier.size(28.dp).platformHandPointer()) {
                                Icon(FinMngrIcons.Close, "Close Tour", tint = p.textMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Tappable segmented progress bar so users can track progress and jump to any stop
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.forEachIndexed { dotIdx, _ ->
                        val isCurrent = dotIdx == idx
                        val isDone = dotIdx < idx
                        Box(
                            modifier = Modifier
                                .weight(if (isCurrent) 2.4f else 1f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isCurrent -> accentColor
                                        isDone -> p.mint.copy(alpha = 0.6f)
                                        else -> p.borderLuminous
                                    }
                                )
                                .platformHandPointer()
                                .clickable { onStepChange(dotIdx) }
                        )
                    }
                }

                AnimatedContent(
                    targetState = idx,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                    label = "tour_step_content"
                ) { animatedIdx ->
                    val currentStep = steps[animatedIdx.coerceIn(0, steps.lastIndex)]
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = currentStep.title,
                            color = p.textPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = currentStep.description,
                            color = p.textSecondary,
                            fontSize = 12.5.sp,
                            lineHeight = 17.5.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = p.bgCardSecondary,
                            border = BorderStroke(0.8.dp, p.borderLuminous)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(9.dp),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = if (animatedIdx == steps.lastIndex) FinMngrIcons.CheckCircle else FinMngrIcons.Lightbulb,
                                    contentDescription = null,
                                    tint = p.mint,
                                    modifier = Modifier.size(14.dp).padding(top = 1.dp)
                                )
                                Text(
                                    text = currentStep.exampleText,
                                    color = p.mint,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 15.5.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (idx > 0) {
                            OutlinedButton(
                                onClick = { onStepChange(idx - 1) },
                                shape = RoundedCornerShape(100.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("← Back", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onFinish(); onOpenGuide() },
                                shape = RoundedCornerShape(100.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("All Topics", color = p.violet, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!isLastStep) {
                            if (!isMandatory) {
                                OutlinedButton(
                                    onClick = onFinish,
                                    shape = RoundedCornerShape(100.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Skip", color = p.textMuted, fontSize = 11.5.sp)
                                }
                            }
                            Button(
                                onClick = { onStepChange(idx + 1) },
                                shape = RoundedCornerShape(100.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                            ) {
                                Text("Next →", color = p.onColor(p.accentCyan), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = onFinish,
                                shape = RoundedCornerShape(100.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.mint)
                            ) {
                                Icon(FinMngrIcons.CheckCircle, null, tint = p.onColor(p.mint), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Finish Tour", color = p.onColor(p.mint), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
