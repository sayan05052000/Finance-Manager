package com.samiy.financemanager.ui.components
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.theme.DecorativeCardOrbs
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.FinMngrUiPrefsStore
import kotlin.math.abs
import kotlin.math.roundToLong

enum class CardTone {
    NEUTRAL,
    EMERALD,
    VIOLET,
    SKY,
    ROSE,
    AMBER
}

fun formatEditableNumber(v: Double, maxDecimals: Int = 4): String {
    val safeDecimals = maxDecimals.coerceIn(0, 6)
    var factor = 1.0
    repeat(safeDecimals) { factor *= 10.0 }
    val rounded = kotlin.math.round(v * factor) / factor
    if (abs(rounded) < (0.5 / factor)) return ""
    val normalized = if (rounded == -0.0) 0.0 else rounded
    return java.math.BigDecimal.valueOf(normalized).stripTrailingZeros().toPlainString()
}

fun formatLedgerNumber(v: Double): String = formatEditableNumber(v, maxDecimals = 2)

/**
 * Generates index-independent stable keys for LazyColumn items while ensuring uniqueness
 * even when duplicate domain records exist.
 */
fun <T> stableUniqueKeys(items: List<T>, baseKey: (T) -> String): List<String> {
    if (items.isEmpty()) return emptyList()
    val counts = HashMap<String, Int>(items.size)
    return items.map { item ->
        val base = baseKey(item)
        val count = (counts[base] ?: 0) + 1
        counts[base] = count
        if (count == 1) base else "${base}#$count"
    }
}

@Composable
fun AnimatedLinearProgressBar(
    progress: Float,
    color: Color,
    trackColor: Color,
    paceMarkerFrac: Float? = null,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "progress_bar"
    )
    val fillBrush = remember(color) {
        Brush.horizontalGradient(listOf(color.copy(alpha = 0.72f), color))
    }
    val p = FinMngrThemeTokens.palette
    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(100.dp))
            .background(trackColor)
    ) {
        if (animated > 0.002f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animated)
                    .clip(RoundedCornerShape(100.dp))
                    .background(fillBrush)
            )
        }
        if (paceMarkerFrac != null) {
            val clamped = paceMarkerFrac.coerceIn(0.02f, 0.98f)
            val tickColor = if (p.isDark) Color.White.copy(alpha = 0.92f) else Color(0xFF0F172A).copy(alpha = 0.80f)
            val xOffset = maxWidth * clamped - 1.5.dp
            Box(
                modifier = Modifier
                    .padding(start = xOffset.coerceAtLeast(0.dp))
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(100.dp))
                    .background(tickColor)
            )
        }
    }
}

/** Smoothly rolls rupee amounts when values change (skipped when privacy masked). */
@Composable
fun AnimatedInrText(
    amount: Double,
    privacyMasked: Boolean,
    color: Color = FinMngrThemeTokens.palette.textPrimary,
    fontSize: TextUnit = 24.sp,
    fontWeight: FontWeight = FontWeight.SemiBold,
    decimals: Int = 2,
    prefix: String = "",
    style: TextStyle = MaterialTheme.typography.displaySmall,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    val reducedMotion = FinMngrUiPrefsStore.reducedMotion
    val animAmount by animateFloatAsState(
        targetValue = amount.toFloat(),
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 380, easing = FastOutSlowInEasing),
        label = "inr_roll"
    )
    val displayDouble = if (reducedMotion || abs(animAmount - amount.toFloat()) < 0.5f) amount else animAmount.toDouble()
    Text(
        text = prefix + FinMngrFormat.formatInr(displayDouble, privacyMasked, decimals),
        color = color,
        style = style.merge(FinMngrThemeTokens.tabularNumStyle).copy(
            fontSize = fontSize,
            fontWeight = fontWeight
        ),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/** Centered rounded dialog on desktop/tablet, swipe-dismissible bottom sheet on phones. */
@Composable
fun AdaptiveDialogSheet(
    onDismissRequest: () -> Unit,
    maxWidth: Dp = 500.dp,
    maxHeight: Dp = 700.dp,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(isBottomSheet: Boolean) -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val reducedMotion = FinMngrUiPrefsStore.reducedMotion
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 104.dp.toPx() }
    val entrance = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val dragOffsetPx = remember { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            entrance.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
        }
    }
    val t = entrance.value
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = dismissOnClickOutside
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = dismissOnClickOutside,
                    onClick = onDismissRequest
                )
        ) {
            val isBottomSheet = this@BoxWithConstraints.maxWidth < 600.dp
            val sheetShape = if (isBottomSheet) {
                RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
            } else {
                RoundedCornerShape(24.dp)
            }
            val dragState = rememberDraggableState { delta ->
                if (!isBottomSheet || !dismissOnClickOutside) return@rememberDraggableState
                val next = (dragOffsetPx.value + delta).coerceAtLeast(0f)
                scope.launch { dragOffsetPx.snapTo(next) }
            }
            val dragMod = if (isBottomSheet && dismissOnClickOutside) {
                Modifier.draggable(
                    orientation = Orientation.Vertical,
                    state = dragState,
                    onDragStarted = { dragging = true },
                    onDragStopped = { velocity ->
                        dragging = false
                        if (dragOffsetPx.value >= dismissThresholdPx || velocity > 900f) {
                            onDismissRequest()
                        } else {
                            scope.launch { dragOffsetPx.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 480f)) }
                        }
                    }
                )
            } else Modifier
            Surface(
                shape = sheetShape,
                color = p.bgCard,
                border = BorderStroke(0.9.dp, p.borderLuminous),
                shadowElevation = 16.dp,
                modifier = modifier
                    .align(if (isBottomSheet) Alignment.BottomCenter else Alignment.Center)
                    .graphicsLayer {
                        alpha = if (dragging) (1f - (dragOffsetPx.value / (dismissThresholdPx * 4f))).coerceIn(0.65f, 1f) else t
                        if (isBottomSheet) {
                            translationY = (1f - t) * 84f + dragOffsetPx.value
                        } else {
                            val s = 0.94f + 0.06f * t
                            scaleX = s
                            scaleY = s
                        }
                    }
                    .then(
                        if (isBottomSheet) Modifier.fillMaxWidth()
                        else Modifier.widthIn(max = maxWidth).fillMaxWidth(0.92f)
                    )
                    .heightIn(max = if (isBottomSheet) this@BoxWithConstraints.maxHeight * 0.90f else maxHeight)
                    .navigationBarsPadding()
                    .imePadding()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        content(isBottomSheet)
                    }
                    if (isBottomSheet) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .then(dragMod)
                                .padding(top = 6.dp, bottom = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(Color(0x99FFFFFF))
                                .border(0.4.dp, Color(0x330F172A), RoundedCornerShape(100.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Shared vibrant Aurora gradient header band used across modal forms and sheets. */
@Composable
fun AuroraDialogHeader(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    gradientColors: List<Color>,
    trailing: (@Composable () -> Unit)? = null,
    onClose: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = gradientColors,
                    start = Offset.Zero,
                    end = Offset(920f, 220f)
                )
            )
    ) {
        DecorativeCardOrbs(Modifier.matchParentSize(), alpha = 0.88f)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                        .border(0.85.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 15.8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = Color.White.copy(alpha = 0.84f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
            if (onClose != null) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(34.dp).platformHandPointer()
                ) {
                    Icon(FinMngrIcons.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun ShimmerPlaceholderCard(
    modifier: Modifier = Modifier,
    lines: Int = 2,
    height: Dp = 74.dp
) {
    val p = FinMngrThemeTokens.palette
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            p.bgCardSecondary.copy(alpha = 0.45f),
            p.borderLuminous,
            p.bgCardSecondary.copy(alpha = 0.45f)
        ),
        start = androidx.compose.ui.geometry.Offset(shift - 250f, 0f),
        end = androidx.compose.ui.geometry.Offset(shift, 120f)
    )
    GlassCard(modifier = modifier.heightIn(min = height), contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.45f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmerBrush)
            )
            repeat((lines - 1).coerceAtLeast(1)) { idx ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (idx % 2 == 0) 0.78f else 0.58f)
                        .height(11.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmerBrush)
                )
            }
        }
    }
}

private val DefaultGlassCardShape = RoundedCornerShape(20.dp)

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    tone: CardTone = CardTone.NEUTRAL,
    cornerRadius: Dp = 20.dp,
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val styles = FinMngrThemeTokens.cardStyles
    val palette = FinMngrThemeTokens.palette
    val style = when (tone) {
        CardTone.NEUTRAL -> styles.neutral
        CardTone.EMERALD -> styles.emerald
        CardTone.VIOLET -> styles.violet
        CardTone.SKY -> styles.sky
        CardTone.ROSE -> styles.rose
        CardTone.AMBER -> styles.amber
    }
    val shape = if (cornerRadius == 20.dp) DefaultGlassCardShape else remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val elevationMod = if (!palette.isDark) {
        Modifier.shadow(
            elevation = 3.dp,
            shape = shape,
            ambientColor = Color(0xFF0F172A).copy(alpha = 0.08f),
            spotColor = Color(0xFF0F172A).copy(alpha = 0.08f)
        )
    } else Modifier
    val interactionModifier = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val hovered by interactionSource.collectIsHoveredAsState()
        val pressed by interactionSource.collectIsPressedAsState()
        val pressScale by animateFloatAsState(
            targetValue = if (pressed) 0.985f else 1f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
            label = "card_press_scale"
        )
        val borderTint = if (hovered || pressed) {
            BorderStroke(1.15.dp, palette.accentCyan.copy(alpha = if (pressed) 0.72f else 0.48f))
        } else {
            style.border
        }
        Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(elevationMod)
            .clip(shape)
            .background(style.brush)
            .border(borderTint, shape)
            .platformHandPointer()
            .clickable(interactionSource = interactionSource, indication = LocalIndication.current, onClick = onClick)
    } else {
        Modifier
            .then(elevationMod)
            .clip(shape)
            .background(style.brush)
            .border(style.border, shape)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(interactionModifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun EntityBadgeIcon(
    icon: ImageVector,
    tint: Color,
    containerColor: Color,
    size: Dp = 36.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.54f))
    }
}

@Composable
fun TnumText(
    text: String,
    color: Color = FinMngrThemeTokens.palette.textPrimary,
    fontSize: TextUnit = 15.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    textAlign: androidx.compose.ui.text.style.TextAlign? = null
) {
    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        style = FinMngrThemeTokens.tabularNumStyle,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun PillChip(
    label: String,
    textColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    borderColor: Color? = null,
    minTouchHeight: Dp? = null,
    onClick: (() -> Unit)? = null
) {
    val palette = FinMngrThemeTokens.palette
    val shape = RoundedCornerShape(100.dp)
    val resolvedMinHeight = minTouchHeight ?: if (onClick != null) 32.dp else Dp.Unspecified
    val animContainer by animateColorAsState(
        targetValue = containerColor,
        animationSpec = tween(durationMillis = 150),
        label = "pill_bg"
    )
    val interactiveMod = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val hovered by interactionSource.collectIsHoveredAsState()
        val pressed by interactionSource.collectIsPressedAsState()
        val pressScale by animateFloatAsState(
            targetValue = if (pressed) 0.955f else 1f,
            animationSpec = spring(dampingRatio = 0.58f, stiffness = 580f),
            label = "pill_press_scale"
        )
        val effectiveBorder = borderColor ?: if (hovered || pressed) {
            palette.borderLuminous
        } else {
            Color.Transparent
        }
        val animBorder by animateColorAsState(
            targetValue = effectiveBorder,
            animationSpec = tween(durationMillis = 150),
            label = "pill_border"
        )
        Surface(
            modifier = modifier
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .then(if (resolvedMinHeight != Dp.Unspecified) Modifier.defaultMinSize(minHeight = resolvedMinHeight) else Modifier)
                .clip(shape)
                .platformHandPointer()
                .clickable(interactionSource = interactionSource, indication = LocalIndication.current, onClick = onClick),
            shape = shape,
            color = animContainer,
            border = if (animBorder != Color.Transparent) BorderStroke(0.75.dp, animBorder) else null
        ) {
            PillChipContent(label, textColor, dotColor, horizontalPadding = 12.dp, verticalPadding = 6.dp)
        }
    } else {
        Surface(
            modifier = modifier
                .then(if (resolvedMinHeight != Dp.Unspecified) Modifier.defaultMinSize(minHeight = resolvedMinHeight) else Modifier),
            shape = shape,
            color = animContainer,
            border = borderColor?.let { BorderStroke(0.8.dp, it) }
        ) {
            PillChipContent(label, textColor, dotColor, horizontalPadding = 11.dp, verticalPadding = 5.dp)
        }
    }
}

@Composable
private fun PillChipContent(
    label: String,
    textColor: Color,
    dotColor: Color?,
    horizontalPadding: Dp,
    verticalPadding: Dp
) {
    Row(
        modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MetricKpiCard(
    title: String,
    value: String,
    subtitle: String? = null,
    valueColor: Color = FinMngrThemeTokens.palette.textPrimary,
    tone: CardTone = CardTone.NEUTRAL,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    GlassCard(modifier = modifier, tone = tone, contentPadding = 14.dp, onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(valueColor)
            )
            Text(
                text = title.uppercase(),
                color = p.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.65.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(8.dp))
        TnumText(
            text = value,
            color = p.textPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = subtitle?.takeIf { it.isNotBlank() } ?: " ",
            color = p.textMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Requests focus on the first attached input on the very next frame after composition
 * so dialogs and modals let the user start typing immediately without polling delays.
 */
@Composable
fun rememberAutoFocusRequester(
    key: Any? = Unit,
    enabled: Boolean = true,
    showKeyboard: Boolean = true
): FocusRequester {
    val requester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(key, enabled) {
        if (!enabled) return@LaunchedEffect
        withFrameNanos { }
        try {
            requester.requestFocus()
            if (showKeyboard) keyboard?.show()
        } catch (_: Exception) {}
    }
    return requester
}

internal fun Modifier.optionalFocusRequester(focusRequester: FocusRequester?): Modifier =
    if (focusRequester != null) this.focusRequester(focusRequester) else this

@Composable
fun FinMngrSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    imeAction: ImeAction = ImeAction.Search,
    onImeAction: (() -> Unit)? = null,
    onFocusChanged: ((Boolean) -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    val fontFamily = FinMngrThemeTokens.fontFamily
    val shape = RoundedCornerShape(100.dp)
    val textState = rememberTextFieldState(initialText = query)
    val latestQuery by rememberUpdatedState(query)
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)
    val latestOnImeAction by rememberUpdatedState(onImeAction)
    LaunchedEffect(query) {
        if (textState.text.toString() != query) {
            textState.setTextAndPlaceCursorAtEnd(query)
        }
    }
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }.collect { current ->
            if (current != latestQuery) latestOnQueryChange(current)
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(shape)
            .background(p.bgCardSecondary)
            .padding(start = 14.dp, end = if (query.isNotEmpty()) 6.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            FinMngrIcons.Search,
            contentDescription = "Search",
            tint = p.textMuted,
            modifier = Modifier.size(16.dp)
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (textState.text.isEmpty()) {
                Text(
                    placeholder,
                    color = p.textMuted,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                state = textState,
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = TextStyle(
                    color = p.textPrimary,
                    fontSize = 12.5.sp,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Normal
                ),
                cursorBrush = SolidColor(p.accentCyan),
                keyboardOptions = KeyboardOptions(imeAction = imeAction),
                onKeyboardAction = { latestOnImeAction?.invoke() },
                modifier = Modifier
                    .fillMaxWidth()
                    .optionalFocusRequester(focusRequester)
                    .let { m -> if (onFocusChanged != null) m.onFocusChanged { onFocusChanged(it.isFocused) } else m }
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    FinMngrIcons.Close,
                    contentDescription = "Clear",
                    tint = p.textMuted,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    primaryLabel: String? = null,
    onPrimaryClick: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    GlassCard(modifier = modifier, contentPadding = 24.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(92.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val outerR = minOf(size.width, size.height) * 0.44f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(p.accentCyan.copy(alpha = if (p.isDark) 0.22f else 0.16f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = outerR * 1.15f
                        ),
                        radius = outerR * 1.15f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = p.borderLuminous.copy(alpha = if (p.isDark) 0.55f else 0.42f),
                        radius = outerR * 0.86f,
                        center = Offset(cx, cy),
                        style = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
                        )
                    )
                    drawCircle(p.violet.copy(alpha = 0.78f), radius = 3.8.dp.toPx(), center = Offset(cx + outerR * 0.76f, cy - outerR * 0.56f))
                    drawCircle(p.amber.copy(alpha = 0.82f), radius = 3.0.dp.toPx(), center = Offset(cx - outerR * 0.80f, cy - outerR * 0.30f))
                    drawCircle(p.mint.copy(alpha = 0.72f), radius = 2.6.dp.toPx(), center = Offset(cx + outerR * 0.64f, cy + outerR * 0.66f))
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(p.accentBg, p.purpleBg)))
                        .border(1.dp, p.accentCyan.copy(alpha = 0.36f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = p.accentCyan, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                title,
                color = p.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                color = p.textSecondary,
                fontSize = 12.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            if (primaryLabel != null && onPrimaryClick != null) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (secondaryLabel != null && onSecondaryClick != null) {
                        OutlinedButton(onClick = onSecondaryClick, shape = RoundedCornerShape(100.dp)) {
                            Text(secondaryLabel, color = p.textPrimary, fontSize = 12.sp)
                        }
                    }
                    Button(
                        onClick = onPrimaryClick,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                    ) {
                        Text(primaryLabel, color = p.onColor(p.accentCyan), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

data class PickerOption(
    val key: String,
    val label: String,
    val enabled: Boolean = true
)

/** Shared 52.dp inline-label field shell so text inputs, date fields, and pickers align identically. */
@Composable
fun ObsidianFieldContainer(
    label: String,
    focused: Boolean = false,
    enabled: Boolean = true,
    trailing: (@Composable (() -> Unit))? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val shape = RoundedCornerShape(12.dp)
    val borderColor = when {
        focused && enabled -> p.accentCyan.copy(alpha = 0.78f)
        else -> p.border
    }
    val borderWidth = if (focused && enabled) 1.25.dp else 0.75.dp
    val clickMod = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)
    } else {
        Modifier.clip(shape)
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .then(clickMod),
        shape = shape,
        color = if (enabled) p.bgCardSecondary else p.bgCardSecondary.copy(alpha = 0.65f),
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = if (trailing != null) 4.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = label,
                    color = when {
                        focused && enabled -> p.accentCyan
                        else -> p.textMuted
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                content()
            }
            if (trailing != null) {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    trailing()
                }
            }
        }
    }
}

@Composable
fun SearchablePickerField(
    label: String,
    selectedKey: String,
    options: List<PickerOption>,
    allowCustom: Boolean = false,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selectedLeadingIcon: (@Composable (() -> Unit))? = null,
    optionLeadingIcon: (@Composable ((PickerOption) -> Unit))? = null
) {
    val p = FinMngrThemeTokens.palette
    var showPicker by remember { mutableStateOf(false) }
    val displayLabel = options.firstOrNull { it.key.equals(selectedKey, ignoreCase = true) }?.label
        ?: selectedKey.ifBlank { "Select $label" }

    ObsidianFieldContainer(
        label = label,
        focused = showPicker,
        enabled = enabled,
        onClick = { showPicker = true },
        modifier = modifier,
        trailing = if (enabled) {
            {
                Icon(
                    FinMngrIcons.ArrowDropDown,
                    contentDescription = null,
                    tint = p.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else null
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectedLeadingIcon != null && selectedKey.isNotBlank()) {
                selectedLeadingIcon()
            }
            Text(
                displayLabel,
                color = if (selectedKey.isBlank()) p.textMuted else p.textPrimary,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (enabled && showPicker) {
        var search by remember { mutableStateOf("") }
        val searchFocus = rememberAutoFocusRequester(key = label)
        val filtered = remember(search, options) {
            val q = search.trim().lowercase()
            if (q.isEmpty()) options else options.filter {
                it.label.lowercase().contains(q) || it.key.lowercase().contains(q)
            }
        }
        val filteredKeys = remember(filtered) {
            stableUniqueKeys(filtered) { "opt_${it.key}" }
        }
        val selectTopMatch = {
            val firstEnabled = filtered.firstOrNull { it.enabled }?.key
            val customTrim = search.trim()
            val picked = firstEnabled ?: if (allowCustom && customTrim.isNotEmpty()) customTrim else null
            if (picked != null) {
                onSelected(picked)
                showPicker = false
            }
        }
        Dialog(
            onDismissRequest = { showPicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = p.bgCard,
                border = BorderStroke(1.dp, p.borderLuminous),
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(0.92f)
                    .navigationBarsPadding()
                    .imePadding()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyDown && ev.key == Key.Enter) {
                            selectTopMatch()
                            true
                        } else {
                            false
                        }
                    }
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Select $label", color = p.textPrimary, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    FinMngrSearchField(
                        query = search,
                        onQueryChange = { search = it },
                        placeholder = if (allowCustom) "Search or type custom..." else "Search...",
                        focusRequester = searchFocus,
                        imeAction = ImeAction.Done,
                        onImeAction = { selectTopMatch() }
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                        if (allowCustom && search.isNotBlank() && options.none { it.key.equals(search.trim(), true) }) {
                            val customVal = search.trim()
                            item("custom_$customVal") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onSelected(customVal)
                                            showPicker = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Text("Use \"$customVal\"", color = p.accentCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        itemsIndexed(filtered, key = { idx, _ -> filteredKeys[idx] }) { _, opt ->
                            val isSelected = opt.key.equals(selectedKey, ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) p.greenBg else Color.Transparent)
                                        .clickable(enabled = opt.enabled) {
                                            onSelected(opt.key)
                                            showPicker = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (optionLeadingIcon != null) {
                                        optionLeadingIcon(opt)
                                    }
                                    Text(
                                        opt.label.ifBlank { "(None)" },
                                        color = when {
                                            !opt.enabled -> p.textMuted
                                            isSelected -> p.mint
                                            else -> p.textPrimary
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showPicker = false }) {
                            Text("Close", color = p.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirm",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.bgCard,
        title = { Text(title, color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = { Text(message, color = p.textSecondary, fontSize = 13.sp) },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) p.rose else p.accentCyan
                )
            ) {
                Text(
                    confirmLabel,
                    color = if (isDestructive) p.onColor(p.rose) else p.onColor(p.accentCyan),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = p.textSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObsidianDateField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "dd/MM/yyyy"
) {
    val p = FinMngrThemeTokens.palette
    val fontFamily = FinMngrThemeTokens.fontFamily
    var showCalendar by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val textState = rememberTextFieldState(initialText = value)
    var lastEmitted by remember { mutableStateOf(value) }
    val latestValue by rememberUpdatedState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    LaunchedEffect(value) {
        if (value != lastEmitted && textState.text.toString() != value) {
            lastEmitted = value
            textState.setTextAndPlaceCursorAtEnd(value)
        } else if (value == textState.text.toString()) {
            lastEmitted = value
        }
    }
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }.collect { current ->
            if (current != lastEmitted && current != latestValue) {
                lastEmitted = current
                latestOnValueChange(current)
            }
        }
    }

    ObsidianFieldContainer(
        label = label,
        focused = isFocused || showCalendar,
        enabled = enabled,
        modifier = modifier,
        trailing = {
            IconButton(
                onClick = { if (enabled) showCalendar = true },
                enabled = enabled,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = FinMngrIcons.CalendarMonth,
                    contentDescription = "Choose $label from calendar",
                    tint = if (enabled) p.accentCyan else p.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
            if (textState.text.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    placeholder,
                    color = p.textMuted,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                state = textState,
                lineLimits = TextFieldLineLimits.SingleLine,
                enabled = enabled,
                textStyle = TextStyle(
                    color = if (enabled) p.textPrimary else p.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Normal
                ),
                cursorBrush = SolidColor(p.accentCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused }
            )
        }
    }

    if (showCalendar) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = FinMngrFormat.dateToPickerMillis(value)
        )
        val pickerColors = DatePickerDefaults.colors(
            containerColor = p.bgCard,
            titleContentColor = p.textSecondary,
            headlineContentColor = p.textPrimary,
            weekdayContentColor = p.textMuted,
            subheadContentColor = p.textSecondary,
            navigationContentColor = p.textPrimary,
            yearContentColor = p.textSecondary,
            currentYearContentColor = p.accentCyan,
            selectedYearContentColor = p.onAccent,
            selectedYearContainerColor = p.accentCyan,
            dayContentColor = p.textPrimary,
            selectedDayContentColor = p.onAccent,
            selectedDayContainerColor = p.accentCyan,
            todayContentColor = p.accentCyan,
            todayDateBorderColor = p.accentCyan
        )
        DatePickerDialog(
            onDismissRequest = { showCalendar = false },
            colors = pickerColors,
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onValueChange(FinMngrFormat.pickerMillisToFormattedDate(millis))
                        }
                        showCalendar = false
                    }
                ) {
                    Text("Select", color = p.accentCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCalendar = false }) {
                    Text("Cancel", color = p.textSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState, colors = pickerColors)
        }
    }
}

/** Friendly Title Case section heading used to separate dashboard sections cleanly. */
@Composable
fun SectionEyebrow(
    label: String,
    trailingText: String? = null,
    trailingColor: Color = FinMngrThemeTokens.palette.textMuted,
    dotColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp, end = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                color = p.textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!trailingText.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = trailingText,
                color = trailingColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/** Single continuous rounded surface for Apple Wallet / Monarch style grouped inset rows. */
@Composable
fun GroupedCardContainer(
    modifier: Modifier = Modifier,
    tone: CardTone = CardTone.NEUTRAL,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassCard(
        modifier = modifier,
        tone = tone,
        cornerRadius = 20.dp,
        contentPadding = 0.dp,
        content = content
    )
}

/** Whisper-thin inset hairline divider separating rows inside a [GroupedCardContainer]. */
@Composable
fun GroupedRowDivider(startInset: Dp = 56.dp, endInset: Dp = 14.dp) {
    val p = FinMngrThemeTokens.palette
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startInset, end = endInset)
            .height(0.6.dp)
            .background(p.border)
    )
}
