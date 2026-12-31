package com.liquidglass.dialer.ui

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild
import kotlin.math.roundToInt

/**
 * REAL LIVE HARDWARE-ACCELERATED BACKDROP BLUR (Android 12 RenderEffect via Haze 1.1.1)
 */
fun Modifier.realLiquidGlass(
    hazeState: HazeState,
    palette: ApplePalette,
    shape: Shape = RoundedCornerShape(32.dp),
    blurRadius: Dp = palette.blurRadius
): Modifier = this
    .shadow(
        elevation = if (palette.isDark) 14.dp else 10.dp,
        shape = shape,
        ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.14f),
        spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.65f else 0.18f)
    )
    .clip(shape)
    .then(
        if (palette.reduceTransparency) {
            Modifier.background(palette.hazeTint, shape)
        } else {
            Modifier.hazeChild(
                state = hazeState,
                shape = shape,
                style = HazeStyle(
                    backgroundColor = palette.pageBackground,
                    tint = HazeTint(color = palette.hazeTint),
                    blurRadius = blurRadius,
                    noiseFactor = 0.05f
                )
            )
        }
    )
    .border(
        width = 0.85.dp,
        brush = Brush.linearGradient(
            listOf(palette.glassRimStart, palette.glassRimMid, palette.glassRimEnd)
        ),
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
        width = 0.95.dp,
        brush = Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.35f))
        ),
        shape = shape
    )

/**
 * Glasmio-style Progressive Blur Collapsing Top Bar with Floating Day/Night Glass Toggle
 */
@Composable
fun GlasmioProgressiveTopBar(
    title: String,
    isCollapsed: Boolean,
    progressiveBlurEnabled: Boolean,
    hazeState: HazeState,
    palette: ApplePalette,
    hapticEnabled: Boolean,
    onQuickToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val compactAlpha by animateFloatAsState(
        targetValue = if (isCollapsed) 1f else 0f,
        animationSpec = tween(220),
        label = "topBarAlpha"
    )
    val themeBtnScale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f),
        label = "themeBtnScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isCollapsed && progressiveBlurEnabled && !palette.reduceTransparency) {
                    Modifier.hazeChild(
                        state = hazeState,
                        style = HazeStyle(
                            backgroundColor = palette.pageBackground,
                            tint = HazeTint(palette.pageBackground.copy(alpha = if (palette.isDark) 0.55f else 0.68f)),
                            blurRadius = 20.dp,
                            noiseFactor = 0.03f
                        )
                    )
                } else if (isCollapsed) {
                    Modifier.background(
                        Brush.verticalGradient(
                            listOf(
                                palette.pageBackground.copy(alpha = 0.94f),
                                palette.pageBackground.copy(alpha = 0.72f),
                                Color.Transparent
                            )
                        )
                    )
                } else Modifier
            )
            .statusBarsPadding()
            .height(54.dp)
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = title,
            color = palette.primaryText,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    alpha = compactAlpha
                    translationY = (1f - compactAlpha) * 14f
                }
        )

        // Floating Circular Liquid Glass Day/Night Button (exact Glasmio top-right toggle!)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(40.dp)
                .scale(themeBtnScale)
                .realLiquidGlass(hazeState = hazeState, palette = palette, shape = CircleShape, blurRadius = 18.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onQuickToggleTheme()
                }
        ) {
            AnimatedContent(
                targetState = palette.isDark,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.7f)) togetherWith
                        (fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.7f))
                },
                label = "sunMoon"
            ) { dark ->
                Icon(
                    imageVector = if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Toggle Appearance",
                    tint = palette.primaryText,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

/**
 * Glasmio-style iOS 27 Elastic Switch (stretches like liquid glass when pressed!)
 */
@Composable
fun IosElasticSwitch(
    checked: Boolean,
    palette: ApplePalette,
    hapticEnabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }

    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.iosGreen
        else if (palette.isDark) Color(0xFF39393D) else Color(0xFFE9E9EA),
        animationSpec = tween(220),
        label = "switchTrack"
    )
    val knobWidth by animateDpAsState(
        targetValue = if (pressed) 38.dp else 31.dp,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 480f),
        label = "knobStretch"
    )
    val knobOffset by animateDpAsState(
        targetValue = if (checked) (56.dp - knobWidth - 3.dp) else 3.dp,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 420f),
        label = "knobSlide"
    )

    Box(
        modifier = modifier
            .width(56.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(trackColor)
            .pointerInput(checked, hapticEnabled) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = {
                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCheckedChange(!checked)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobOffset)
                .width(knobWidth)
                .height(24.dp)
                .shadow(4.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(0.6.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
        )
    }
}

/**
 * Glasmio-style iOS 27 Segmented Control with spring-sliding glass pill
 */
@Composable
fun IosLiquidSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    palette: ApplePalette,
    hapticEnabled: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (palette.isDark) Color(0xFF242426) else Color(0xFFE3E3E8))
            .padding(3.dp)
    ) {
        val segWidth = maxWidth / options.size.coerceAtLeast(1)
        val slideOffset by animateDpAsState(
            targetValue = segWidth * selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0)),
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
            label = "segSlide"
        )

        Box(
            modifier = Modifier
                .offset(x = slideOffset)
                .width(segWidth)
                .fillMaxHeight()
                .shadow(if (palette.isDark) 4.dp else 3.dp, RoundedCornerShape(15.dp))
                .clip(RoundedCornerShape(15.dp))
                .background(if (palette.isDark) Color(0xFF424246) else Color.White)
                .border(
                    0.7.dp,
                    if (palette.isDark) Color.White.copy(alpha = 0.24f) else Color.White,
                    RoundedCornerShape(15.dp)
                )
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, label ->
                val active = idx == selectedIndex
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (hapticEnabled && !active) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(idx)
                        }
                ) {
                    Text(
                        text = label,
                        color = if (active) palette.primaryText else palette.secondaryText,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Glasmio-style Elastic Liquid Glass Slider (exact match to video 0:51–1:04!)
 */
@Composable
fun IosGlassSlider(
    value: Float,
    palette: ApplePalette,
    hapticEnabled: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }

    val thumbWidth by animateDpAsState(
        targetValue = if (dragging) 44.dp else 34.dp,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 460f),
        label = "sliderThumbW"
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (dragging) 28.dp else 22.dp,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 460f),
        label = "sliderThumbH"
    )
    val thumbWidthPx = with(density) { thumbWidth.toPx() }
    val clamped = value.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val ratio = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange(ratio)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val ratio = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                        onValueChange(ratio)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // Track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (palette.isDark) Color(0xFF3A3A3C) else Color(0xFFD1D1D6))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .background(palette.iosBlue)
            )
        }

        // Elastic Glass Thumb
        val maxOffsetPx = (trackWidthPx - thumbWidthPx).coerceAtLeast(0f)
        Box(
            modifier = Modifier
                .offset { IntOffset((clamped * maxOffsetPx).roundToInt(), 0) }
                .width(thumbWidth)
                .height(thumbHeight)
                .shadow(8.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(if (dragging) Color.White.copy(alpha = 0.88f) else Color.White)
                .border(1.dp, Color.White, RoundedCornerShape(14.dp))
        )
    }
}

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
        targetValue = if (pressed) 0.87f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 580f),
        label = "keyBounce"
    )
    val bgColor by animateColorAsState(
        targetValue = if (pressed) palette.keyPressedFill else palette.keyFill,
        animationSpec = tween(durationMillis = if (pressed) 40 else 170),
        label = "keyFlash"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bgColor, CircleShape)
            .border(
                width = 0.85.dp,
                brush = Brush.linearGradient(
                    listOf(palette.keyRim, Color.Transparent, palette.keyRim.copy(alpha = 0.45f))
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
    KEYPAD("Keypad", Icons.Rounded.Dialpad),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

/**
 * Glasmio 1:1 Scroll-Reactive Collapsing/Expanding Liquid Glass Dock + Draggable Lens + Morphing Search Pill!
 */
@Composable
fun GlasmioMorphingBottomDock(
    hazeState: HazeState,
    selectedTab: MainNavTab,
    isCollapsed: Boolean,
    isSearchOpen: Boolean,
    searchQuery: String,
    separateSearchItem: Boolean,
    palette: ApplePalette,
    hapticEnabled: Boolean,
    onSelectTab: (MainNavTab) -> Unit,
    onExpandDock: () -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tabs = MainNavTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        val totalWidth = maxWidth
        val circleSize = 58.dp
        val gap = 12.dp
        val expandedDockWidth = if (separateSearchItem) totalWidth - circleSize - gap else totalWidth
        val targetDockWidth = if (isCollapsed && !isSearchOpen) circleSize else expandedDockWidth

        val animatedDockWidth by animateDpAsState(
            targetValue = targetDockWidth,
            animationSpec = spring(dampingRatio = 0.74f, stiffness = 360f),
            label = "glasmioDockMorph"
        )

        if (isSearchOpen) {
            // Morphing Floating Liquid Glass Search Bar + Detached Circular X Button (exact video 0:10 & 1:14!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .realLiquidGlass(hazeState = hazeState, palette = palette, shape = RoundedCornerShape(27.dp))
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, "Search", tint = palette.secondaryText, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text("Search Contacts & Calls", color = palette.secondaryText, fontSize = 16.sp)
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(color = palette.primaryText, fontSize = 16.sp),
                            cursorBrush = SolidColor(palette.iosBlue),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .realLiquidGlass(hazeState = hazeState, palette = palette, shape = CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSearchQueryChange("")
                            onToggleSearch(false)
                        }
                ) {
                    Icon(Icons.Rounded.Close, "Close Search", tint = palette.primaryText, modifier = Modifier.size(22.dp))
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Morphing Navigation Capsule (collapses to 58dp circle on scroll down, expands to full pill on scroll up/tap!)
                val showFullTabs = animatedDockWidth > 180.dp
                var dragLensFraction by remember { mutableFloatStateOf(-1f) }

                BoxWithConstraints(
                    modifier = Modifier
                        .width(animatedDockWidth)
                        .height(circleSize)
                        .realLiquidGlass(hazeState = hazeState, palette = palette, shape = RoundedCornerShape(29.dp))
                        .padding(4.dp)
                        .pointerInput(showFullTabs, tabs.size) {
                            if (showFullTabs) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (dragLensFraction >= 0f) {
                                            val targetIdx = (dragLensFraction * (tabs.size - 1)).roundToInt().coerceIn(0, tabs.size - 1)
                                            if (tabs[targetIdx] != selectedTab) {
                                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectTab(tabs[targetIdx])
                                            }
                                        }
                                        dragLensFraction = -1f
                                    },
                                    onDragCancel = { dragLensFraction = -1f },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val frac = (change.position.x / w).coerceIn(0f, 1f)
                                        dragLensFraction = frac
                                        val hovered = (frac * tabs.size).toInt().coerceIn(0, tabs.size - 1)
                                        if (tabs[hovered] != selectedTab) {
                                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectTab(tabs[hovered])
                                        }
                                    }
                                )
                            }
                        }
                ) {
                    if (!showFullTabs) {
                        // Collapsed Floating Circular Active Tab Icon (tap to spring-expand!)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onExpandDock()
                                }
                        ) {
                            Icon(
                                imageVector = selectedTab.icon,
                                contentDescription = selectedTab.label,
                                tint = palette.iosBlue,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    } else {
                        val tabWidth = maxWidth / tabs.size
                        val lensOffset by animateDpAsState(
                            targetValue = tabWidth * selectedIndex,
                            animationSpec = spring(dampingRatio = 0.66f, stiffness = 420f),
                            label = "glasmioLensSlide"
                        )
                        val lensScale by animateFloatAsState(
                            targetValue = if (dragLensFraction >= 0f) 1.07f else 1f,
                            animationSpec = spring(dampingRatio = 0.6f, stiffness = 480f),
                            label = "lensStretch"
                        )

                        // Sliding Control Lens
                        Box(
                            modifier = Modifier
                                .offset(x = lensOffset)
                                .width(tabWidth)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    scaleX = lensScale
                                    scaleY = lensScale
                                }
                                .clip(RoundedCornerShape(25.dp))
                                .background(palette.glassLensFill)
                                .border(
                                    width = 0.8.dp,
                                    color = palette.glassRimStart.copy(alpha = 0.50f),
                                    shape = RoundedCornerShape(25.dp)
                                )
                        )

                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            tabs.forEach { tab ->
                                val active = tab == selectedTab
                                val itemScale by animateFloatAsState(
                                    targetValue = if (active) 1.04f else 0.96f,
                                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 450f),
                                    label = "tabScale"
                                )
                                val tint by animateColorAsState(
                                    targetValue = if (active) palette.iosBlue else palette.secondaryText,
                                    animationSpec = tween(180),
                                    label = "tabTint"
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .graphicsLayer {
                                            scaleX = itemScale
                                            scaleY = itemScale
                                        }
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectTab(tab)
                                        }
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(tab.icon, tab.label, tint = tint, modifier = Modifier.size(20.dp))
                                        Text(
                                            text = tab.label,
                                            color = tint,
                                            fontSize = 9.5.sp,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Detached Circular Liquid Glass Search Island (exact Glasmio right-side circle!)
                if (separateSearchItem) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(circleSize)
                            .realLiquidGlass(hazeState = hazeState, palette = palette, shape = CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleSearch(true)
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = palette.primaryText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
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
    hazeState: HazeState,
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
            .realLiquidGlass(hazeState = hazeState, palette = palette, shape = RoundedCornerShape(38.dp))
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
