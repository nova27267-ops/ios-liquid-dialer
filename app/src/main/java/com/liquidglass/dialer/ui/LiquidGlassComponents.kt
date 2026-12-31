package com.liquidglass.dialer.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Hardware-accelerated GPU RenderEffect blur wallpaper for Android 12 (Helio G95 60fps safe).
 */
@Composable
fun LiquidAuroraBackground(
    modifier: Modifier = Modifier,
    isCallScreen: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "aurora")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF040712))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .blur(64.dp)
        ) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isCallScreen) Color(0xAA0EA5E9) else Color(0x992563EB),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.2f + 0.25f * drift), h * 0.22f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * (0.2f + 0.25f * drift), h * 0.22f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isCallScreen) Color(0xAA10B981) else Color(0x887C3AED),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.85f - 0.25f * drift), h * 0.55f),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(w * (0.85f - 0.25f * drift), h * 0.55f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x7706B6D4),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.45f, h * (0.88f - 0.12f * drift)),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.45f, h * (0.88f - 0.12f * drift))
            )
        }
    }
}

/**
 * Multi-layer Apple iOS Liquid Glass surface with specular highlight rim.
 */
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(28.dp),
    tint: Color = Color.White,
    fillAlpha: Float = 0.14f,
    borderAlpha: Float = 0.45f
): Modifier = this
    .clip(shape)
    .background(
        brush = Brush.verticalGradient(
            colors = listOf(
                tint.copy(alpha = fillAlpha + 0.08f),
                tint.copy(alpha = fillAlpha * 0.65f),
                tint.copy(alpha = fillAlpha + 0.02f)
            )
        ),
        shape = shape
    )
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = borderAlpha),
                Color.White.copy(alpha = 0.12f),
                Color.White.copy(alpha = borderAlpha * 0.55f)
            )
        ),
        shape = shape
    )

@Composable
fun LiquidGlassDialButton(
    digit: String,
    letters: String,
    size: Dp = 78.dp,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 520f
        ),
        label = "keyScale"
    )
    val fillAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.34f else 0.14f,
        animationSpec = tween(90),
        label = "keyGlow"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .scale(scale)
            .liquidGlass(shape = CircleShape, fillAlpha = fillAlpha, borderAlpha = if (pressed) 0.8f else 0.42f)
            .pointerInput(digit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { onClick() },
                    onLongPress = { onLongClick?.invoke() }
                )
            }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = digit,
                color = Color.White,
                fontSize = 31.sp,
                fontWeight = FontWeight.Light,
                lineHeight = 32.sp
            )
            if (letters.isNotEmpty()) {
                Text(
                    text = letters,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp
                )
            }
        }
    }
}

enum class DialerTab(val label: String, val icon: ImageVector) {
    RECENTS("Recents", Icons.Rounded.History),
    CONTACTS("Contacts", Icons.Rounded.Person),
    KEYPAD("Keypad", Icons.Rounded.Dialpad)
}

@Composable
fun LiquidGlassBottomBar(
    selectedTab: DialerTab,
    onSelect: (DialerTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .height(66.dp)
            .liquidGlass(shape = RoundedCornerShape(34.dp), fillAlpha = 0.16f, borderAlpha = 0.50f)
            .padding(6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        DialerTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.03f else 0.96f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
                label = "tabScale"
            )
            val tint by animateColorAsState(
                targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.62f),
                label = "tabColor"
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .scale(scale)
                    .then(
                        if (selected) {
                            Modifier.liquidGlass(
                                shape = RoundedCornerShape(28.dp),
                                fillAlpha = 0.24f,
                                borderAlpha = 0.65f
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(tab)
                    }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = tab.label,
                        color = tint,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
fun SlideToAnswerGlassPill(
    onAnswered: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val thumbSizeDp = 64.dp
    val thumbSizePx = with(density) { thumbSizeDp.toPx() }
    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    var rawOffset by remember { mutableFloatStateOf(0f) }
    var answered by remember { mutableStateOf(false) }

    val maxDrag = (trackWidthPx - thumbSizePx - with(density) { 12.dp.toPx() }).coerceAtLeast(1f)
    val animatedOffset by animateFloatAsState(
        targetValue = rawOffset,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "sliderOffset"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat() }
            .liquidGlass(shape = RoundedCornerShape(38.dp), fillAlpha = 0.18f, borderAlpha = 0.55f)
            .padding(6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = "slide to answer",
            color = Color.White.copy(alpha = (1f - (animatedOffset / maxDrag)).coerceIn(0.15f, 0.9f)),
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.6.sp,
            modifier = Modifier.align(Alignment.Center)
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .size(thumbSizeDp)
                .liquidGlass(
                    shape = CircleShape,
                    tint = Color(0xFF34D399),
                    fillAlpha = 0.72f,
                    borderAlpha = 0.85f
                )
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        if (!answered) {
                            rawOffset = (rawOffset + delta).coerceIn(0f, maxDrag)
                        }
                    },
                    onDragStopped = {
                        if (rawOffset >= maxDrag * 0.78f && !answered) {
                            answered = true
                            rawOffset = maxDrag
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAnswered()
                        } else {
                            rawOffset = 0f
                        }
                    }
                )
        ) {
            Icon(
                imageVector = Icons.Rounded.Call,
                contentDescription = "Answer",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
