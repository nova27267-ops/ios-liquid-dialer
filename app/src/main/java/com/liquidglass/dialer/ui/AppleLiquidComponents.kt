package com.liquidglass.dialer.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.draw.shadow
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

fun Modifier.iosLiquidGlass(
    palette: ApplePalette,
    shape: Shape = RoundedCornerShape(32.dp),
    elevation: Dp = 14.dp
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.14f),
        spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.65f else 0.18f)
    )
    .clip(shape)
    .background(
        brush = Brush.verticalGradient(listOf(palette.glassTop, palette.glassMid, palette.glassBot)),
        shape = shape
    )
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(listOf(palette.glassRimStart, palette.glassRimMid, palette.glassRimEnd)),
        shape = shape
    )

fun Modifier.iosTintedGlassButton(
    tint: Color,
    shape: Shape = CircleShape
): Modifier = this
    .shadow(12.dp, shape, ambientColor = tint.copy(alpha = 0.45f), spotColor = tint.copy(alpha = 0.55f))
    .clip(shape)
    .background(
        brush = Brush.verticalGradient(listOf(tint.copy(alpha = 0.96f), tint)),
        shape = shape
    )
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.30f))
        ),
        shape = shape
    )

@Composable
fun AppleKeypadButton(
    digit: String,
    letters: String,
    palette: ApplePalette,
    hapticEnabled: Boolean,
    size: Dp = 74.dp,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 580f),
        label = "keyBounce"
    )
    val bgColor by animateColorAsState(
        targetValue = if (pressed) palette.keyPressedFill else palette.keyFill,
        animationSpec = tween(durationMillis = if (pressed) 45 else 180),
        label = "keyFlash"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .background(bgColor, CircleShape)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(palette.keyRim, Color.Transparent, palette.keyRim.copy(alpha = 0.4f))
                ),
                shape = CircleShape
            )
            .pointerInput(digit, hapticEnabled) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { onClick() },
                    onLongPress = {
                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick?.invoke()
                    }
                )
            }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = digit,
                color = palette.primaryText,
                fontSize = 33.sp,
                fontWeight = FontWeight.Light,
                lineHeight = 34.sp
            )
            if (letters.isNotEmpty()) {
                Text(
                    text = letters,
                    color = palette.primaryText.copy(alpha = 0.78f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
            }
        }
    }
}

enum class MainNavTab(val label: String, val icon: ImageVector) {
    CALLS("Calls", Icons.Rounded.Call),
    CONTACTS("Contacts", Icons.Rounded.Person),
    KEYPAD("Keypad", Icons.Rounded.Dialpad)
}

@Composable
fun AppleFloatingGlassDock(
    selectedTab: MainNavTab,
    isSettingsOpen: Boolean,
    palette: ApplePalette,
    hapticEnabled: Boolean,
    onSelectTab: (MainNavTab) -> Unit,
    onToggleSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tabs = MainNavTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(60.dp)
                .iosLiquidGlass(palette = palette, shape = RoundedCornerShape(30.dp))
                .padding(5.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            val lensOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 400f),
                label = "iosLensSlide"
            )

            if (!isSettingsOpen) {
                Box(
                    modifier = Modifier
                        .offset(x = lensOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(25.dp))
                        .background(palette.glassLensFill)
                        .border(
                            width = 0.8.dp,
                            color = palette.glassRimStart.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(25.dp)
                        )
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val active = !isSettingsOpen && tab == selectedTab
                    val scale by animateFloatAsState(
                        targetValue = if (active) 1.04f else 0.96f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 450f),
                        label = "tabBounce"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (active) palette.iosBlue else palette.secondaryText,
                        animationSpec = tween(200),
                        label = "tabTint"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .scale(scale)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(tab.icon, tab.label, tint = tint, modifier = Modifier.size(21.dp))
                            Text(
                                text = tab.label,
                                color = tint,
                                fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        val settingsScale by animateFloatAsState(
            targetValue = if (isSettingsOpen) 1.06f else 1f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
            label = "settingsScale"
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(60.dp)
                .scale(settingsScale)
                .then(
                    if (isSettingsOpen) Modifier.iosTintedGlassButton(palette.iosBlue, CircleShape)
                    else Modifier.iosLiquidGlass(palette = palette, shape = CircleShape)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleSettings()
                }
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "Settings",
                tint = if (isSettingsOpen) Color.White else palette.primaryText,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}

@Composable
fun CallPosterBackdrop(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "callMesh")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "meshPhase"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F1F))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .blur(68.dp)
        ) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xCC1D4ED8), Color.Transparent), Offset(w * (0.2f + 0.3f * phase), h * 0.2f), w * 0.85f),
                radius = w * 0.85f,
                center = Offset(w * (0.2f + 0.3f * phase), h * 0.2f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xBB0F766E), Color.Transparent), Offset(w * (0.85f - 0.3f * phase), h * 0.55f), w * 0.85f),
                radius = w * 0.85f,
                center = Offset(w * (0.85f - 0.3f * phase), h * 0.55f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xAA4338CA), Color.Transparent), Offset(w * 0.5f, h * 0.88f), w * 0.75f),
                radius = w * 0.75f,
                center = Offset(w * 0.5f, h * 0.88f)
            )
        }
    }
}

@Composable
fun SlideToAnswerLiquidPill(
    palette: ApplePalette,
    onAnswered: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val thumbDp = 64.dp
    val thumbPx = with(density) { thumbDp.toPx() }
    var trackPx by remember { mutableFloatStateOf(0f) }
    var rawOffset by remember { mutableFloatStateOf(0f) }
    var answered by remember { mutableStateOf(false) }

    val shimmer by rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
        label = "shimmerAlpha"
    )

    val maxDrag = (trackPx - thumbPx - with(density) { 12.dp.toPx() }).coerceAtLeast(1f)
    val animatedOffset by animateFloatAsState(
        targetValue = rawOffset,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 420f),
        label = "slideSpring"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .onSizeChanged { trackPx = it.width.toFloat() }
            .iosLiquidGlass(palette = palette, shape = RoundedCornerShape(38.dp))
            .padding(6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = "slide to answer",
            color = Color.White.copy(alpha = (shimmer * (1f - animatedOffset / maxDrag)).coerceIn(0.12f, 0.95f)),
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.5.sp,
            modifier = Modifier.align(Alignment.Center)
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .size(thumbDp)
                .iosTintedGlassButton(palette.iosGreen, CircleShape)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        if (!answered) rawOffset = (rawOffset + delta).coerceIn(0f, maxDrag)
                    },
                    onDragStopped = {
                        if (rawOffset >= maxDrag * 0.74f && !answered) {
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
            Icon(Icons.Rounded.Call, "Answer", tint = Color.White, modifier = Modifier.size(28.dp))
        }
    }
}
