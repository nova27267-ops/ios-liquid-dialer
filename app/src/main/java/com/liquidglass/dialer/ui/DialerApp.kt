package com.liquidglass.dialer.ui

import android.app.Activity
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.provider.ContactsContract
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.liquidglass.dialer.data.CallLogEntry
import com.liquidglass.dialer.data.ContactEntry
import com.liquidglass.dialer.data.DialerPrefs
import com.liquidglass.dialer.data.DialerSettingsState
import com.liquidglass.dialer.data.GlassStyle
import com.liquidglass.dialer.data.PhoneRepository
import com.liquidglass.dialer.data.ThemeMode
import com.liquidglass.dialer.telecom.CallManager
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

private data class ContactCardData(
    val name: String,
    val number: String,
    val subtitle: String
)

private enum class CallFilter(val label: String) {
    ALL("All"),
    MISSED("Missed"),
    UNKNOWN("Unknown")
}

@Composable
fun DialerApp(
    initialNumber: String,
    isDefaultDialer: Boolean,
    hasPermissions: Boolean,
    onRequestDefaultDialer: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val settings by DialerPrefs.state.collectAsState()
    val palette = rememberApplePalette(
        themeMode = settings.themeMode,
        glassStyle = settings.glassStyle,
        glassIntensity = settings.glassIntensity,
        reduceTransparency = settings.reduceTransparency
    )

    SideEffect {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !palette.isDark
            controller.isAppearanceLightNavigationBars = !palette.isDark
        }
    }

    var selectedTab by remember {
        mutableStateOf(if (initialNumber.isNotEmpty()) MainNavTab.KEYPAD else MainNavTab.CALLS)
    }
    var isDockCollapsed by remember { mutableStateOf(false) }
    var isSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isLiquidStudioOpen by remember { mutableStateOf(false) }
    var activeContactCard by remember { mutableStateOf<ContactCardData?>(null) }

    var dialText by remember(initialNumber) { mutableStateOf(initialNumber) }
    var callLogs by remember { mutableStateOf<List<CallLogEntry>>(emptyList()) }
    var contacts by remember { mutableStateOf<List<ContactEntry>>(emptyList()) }

    val hazeState = remember { HazeState() }

    val scrollConnection = remember(settings.alwaysExpandNavBar) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!settings.alwaysExpandNavBar) {
                    if (available.y < -12f) isDockCollapsed = true
                    else if (available.y > 12f) isDockCollapsed = false
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(settings.alwaysExpandNavBar, selectedTab) {
        if (settings.alwaysExpandNavBar || selectedTab == MainNavTab.KEYPAD) {
            isDockCollapsed = false
        }
    }

    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_DTMF, 65) }.getOrNull()
    }
    DisposableEffect(Unit) { onDispose { toneGenerator?.release() } }

    LaunchedEffect(hasPermissions, selectedTab, isSearchOpen) {
        if (hasPermissions) {
            withContext(Dispatchers.IO) {
                callLogs = PhoneRepository.loadCallLogs(context)
                contacts = PhoneRepository.loadContacts(context)
            }
        }
    }

    fun placeCall(rawNumber: String) {
        val clean = rawNumber.trim()
        if (clean.isEmpty()) return
        if (!hasPermissions) {
            onRequestPermissions()
            return
        }
        val ok = CallManager.placeOutgoingCall(context, clean)
        if (!ok) Toast.makeText(context, "Unable to place call", Toast.LENGTH_SHORT).show()
    }

    fun openAddContact(number: String) {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            type = ContactsContract.Contacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.PHONE, number)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openSms(number: String) {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number)}"))
        runCatching { context.startActivity(intent) }
    }

    fun shareContact(name: String, number: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "$name: $number")
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share Contact")) }
    }

    fun quickToggleTheme() {
        DialerPrefs.update(context) { cur ->
            val next = if (palette.isDark) ThemeMode.DAY else ThemeMode.NIGHT
            cur.copy(themeMode = next)
        }
    }

    BackHandler(enabled = activeContactCard != null || isLiquidStudioOpen || isSearchOpen) {
        when {
            activeContactCard != null -> activeContactCard = null
            isLiquidStudioOpen -> isLiquidStudioOpen = false
            isSearchOpen -> {
                searchQuery = ""
                isSearchOpen = false
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .nestedScroll(scrollConnection)
    ) {
        // 1. Live-Blurred Source Content Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = hazeState)
        ) {
            if (isSearchOpen) {
                GlobalSearchScreen(
                    query = searchQuery,
                    contacts = contacts,
                    callLogs = callLogs,
                    palette = palette,
                    hazeState = hazeState,
                    onCall = { placeCall(it) },
                    onOpenContactCard = { activeContactCard = it }
                )
            } else {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(animationSpec = tween(180), initialScale = 0.985f)) togetherWith
                            fadeOut(tween(130))
                    },
                    label = "rootTabs"
                ) { tab ->
                    when (tab) {
                        MainNavTab.CALLS -> AppleCallsScreen(
                            callLogs = callLogs,
                            contacts = contacts,
                            settings = settings,
                            isDefaultDialer = isDefaultDialer,
                            hasPermissions = hasPermissions,
                            palette = palette,
                            hazeState = hazeState,
                            onRequestDefaultDialer = onRequestDefaultDialer,
                            onRequestPermissions = onRequestPermissions,
                            onQuickToggleTheme = ::quickToggleTheme,
                            onCall = { placeCall(it) },
                            onOpenContactCard = { activeContactCard = it }
                        )
                        MainNavTab.CONTACTS -> AppleContactsScreen(
                            contacts = contacts,
                            settings = settings,
                            hasPermissions = hasPermissions,
                            palette = palette,
                            hazeState = hazeState,
                            onRequestPermissions = onRequestPermissions,
                            onQuickToggleTheme = ::quickToggleTheme,
                            onCall = { placeCall(it) },
                            onOpenContactCard = { activeContactCard = it }
                        )
                        MainNavTab.KEYPAD -> AppleKeypadScreen(
                            dialText = dialText,
                            contacts = contacts,
                            palette = palette,
                            settings = settings,
                            toneGenerator = toneGenerator,
                            onDialTextChange = { dialText = it },
                            onCall = { placeCall(it) },
                            onAddContact = { openAddContact(it) }
                        )
                        MainNavTab.SETTINGS -> AppleSettingsScreen(
                            settings = settings,
                            isDefaultDialer = isDefaultDialer,
                            hasPermissions = hasPermissions,
                            palette = palette,
                            hazeState = hazeState,
                            onRequestDefaultDialer = onRequestDefaultDialer,
                            onRequestPermissions = onRequestPermissions,
                            onQuickToggleTheme = ::quickToggleTheme,
                            onOpenLiquidStudio = { isLiquidStudioOpen = true }
                        )
                    }
                }
            }
        }

        // 2. Floating Glasmio Morphing Liquid Glass Dock (Scroll-Collapsing + Draggable Lens + Morphing Search!)
        if (activeContactCard == null && !isLiquidStudioOpen) {
            GlasmioMorphingBottomDock(
                hazeState = hazeState,
                selectedTab = selectedTab,
                isCollapsed = isDockCollapsed && !settings.alwaysExpandNavBar,
                isSearchOpen = isSearchOpen,
                searchQuery = searchQuery,
                separateSearchItem = settings.separateSearchItem,
                palette = palette,
                hapticEnabled = settings.hapticFeedback,
                onSelectTab = {
                    selectedTab = it
                    isDockCollapsed = false
                },
                onExpandDock = { isDockCollapsed = false },
                onToggleSearch = { open ->
                    isSearchOpen = open
                    if (open) isDockCollapsed = false
                },
                onSearchQueryChange = { searchQuery = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
            )
        }

        // 3. iOS Slide-In Detail Page: Liquid Glass Studio (exact Glasmio 0:51–1:04!)
        AnimatedVisibility(
            visible = isLiquidStudioOpen,
            enter = slideInHorizontally(animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f)) { it } + fadeIn(tween(180)),
            exit = slideOutHorizontally(animationSpec = tween(220)) { it } + fadeOut(tween(160))
        ) {
            LiquidGlassStudioScreen(
                settings = settings,
                palette = palette,
                onQuickToggleTheme = ::quickToggleTheme,
                onBack = { isLiquidStudioOpen = false }
            )
        }

        // 4. iOS Slide-In Detail Page: Full-Screen Apple Contact Card with Swipe-Back
        AnimatedVisibility(
            visible = activeContactCard != null,
            enter = slideInHorizontally(animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f)) { it } + fadeIn(tween(180)),
            exit = slideOutHorizontally(animationSpec = tween(220)) { it } + fadeOut(tween(160))
        ) {
            val card = activeContactCard
            if (card != null) {
                val clean = card.number.replace(Regex("[^0-9+]"), "")
                val isFav = clean in settings.favoriteNumbers
                AppleContactCardScreen(
                    card = card,
                    isFavorite = isFav,
                    palette = palette,
                    onBack = { activeContactCard = null },
                    onCall = {
                        activeContactCard = null
                        placeCall(card.number)
                    },
                    onMessage = { openSms(card.number) },
                    onToggleFavorite = { DialerPrefs.toggleFavorite(context, card.number) },
                    onShare = { shareContact(card.name, card.number) },
                    onAddContact = { openAddContact(card.number) }
                )
            }
        }
    }
}

/* ==================== GLOBAL FLOATING SEARCH SCREEN ==================== */

@Composable
private fun GlobalSearchScreen(
    query: String,
    contacts: List<ContactEntry>,
    callLogs: List<CallLogEntry>,
    palette: ApplePalette,
    hazeState: HazeState,
    onCall: (String) -> Unit,
    onOpenContactCard: (ContactCardData) -> Unit
) {
    val q = query.trim()
    val matchedContacts = remember(contacts, q) {
        if (q.isEmpty()) contacts.take(12)
        else contacts.filter { it.name.contains(q, ignoreCase = true) || it.number.contains(q) }.take(25)
    }
    val matchedCalls = remember(callLogs, q) {
        if (q.isEmpty()) callLogs.take(6)
        else callLogs.filter { it.name.contains(q, ignoreCase = true) || it.number.contains(q) }.take(12)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp, start = 16.dp, end = 16.dp)
    ) {
        item {
            Text(
                text = "Search",
                color = palette.primaryText,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(Modifier.height(14.dp))
        }

        if (matchedContacts.isNotEmpty()) {
            item {
                Text("CONTACTS", color = palette.secondaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp, bottom = 6.dp))
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.groupedCardBg)
                ) {
                    matchedContacts.forEachIndexed { idx, c ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCall(c.number) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(posterGradient(c.name)))
                            ) {
                                Text(c.name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, color = palette.primaryText, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(c.number, color = palette.secondaryText, fontSize = 13.sp)
                            }
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "Info",
                                tint = palette.iosBlue,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clickable { onOpenContactCard(ContactCardData(c.name, c.number, "Mobile")) }
                            )
                        }
                        if (idx < matchedContacts.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(start = 64.dp), color = palette.separator, thickness = 0.6.dp)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }

        if (matchedCalls.isNotEmpty()) {
            item {
                Text("RECENTS", color = palette.secondaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp, bottom = 6.dp))
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.groupedCardBg)
                ) {
                    matchedCalls.forEachIndexed { idx, log ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCall(log.number) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.name, color = palette.primaryText, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                Text(log.number, color = palette.secondaryText, fontSize = 13.sp)
                            }
                            Icon(Icons.Rounded.Call, "Call", tint = palette.iosGreen, modifier = Modifier.size(20.dp))
                        }
                        if (idx < matchedCalls.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(start = 14.dp), color = palette.separator, thickness = 0.6.dp)
                        }
                    }
                }
            }
        }
    }
}

/* ==================== UNIFIED APPLE CALLS SCREEN ==================== */

@Composable
private fun AppleCallsScreen(
    callLogs: List<CallLogEntry>,
    contacts: List<ContactEntry>,
    settings: DialerSettingsState,
    isDefaultDialer: Boolean,
    hasPermissions: Boolean,
    palette: ApplePalette,
    hazeState: HazeState,
    onRequestDefaultDialer: () -> Unit,
    onRequestPermissions: () -> Unit,
    onQuickToggleTheme: () -> Unit,
    onCall: (String) -> Unit,
    onOpenContactCard: (ContactCardData) -> Unit
) {
    var filter by remember { mutableStateOf(CallFilter.ALL) }
    val listState = rememberLazyListState()
    val isTopCollapsed by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 70 }
    }

    val favoriteContacts = remember(contacts, settings.favoriteNumbers) {
        contacts.filter { c ->
            c.number.replace(Regex("[^0-9+]"), "") in settings.favoriteNumbers
        }
    }

    val filteredLogs = remember(callLogs, filter) {
        when (filter) {
            CallFilter.ALL -> callLogs
            CallFilter.MISSED -> callLogs.filter { it.type == 3 }
            CallFilter.UNKNOWN -> callLogs.filter { it.name == it.number || it.name == "Unknown" }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 60.dp, bottom = 112.dp)
        ) {
            item {
                Column(modifier = Modifier.statusBarsPadding().padding(horizontal = 20.dp)) {
                    Text(
                        text = if (settings.unifiedLayout) "Calls" else "Recents",
                        color = palette.primaryText,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(Modifier.height(12.dp))
                    IosLiquidSegmentedControl(
                        options = CallFilter.entries.map { it.label },
                        selectedIndex = CallFilter.entries.indexOf(filter),
                        palette = palette,
                        hapticEnabled = settings.hapticFeedback,
                        onSelect = { filter = CallFilter.entries[it] }
                    )
                }
                Spacer(Modifier.height(14.dp))
            }

            if (!isDefaultDialer || !hasPermissions) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.iosBlue.copy(alpha = 0.14f))
                            .border(0.8.dp, palette.iosBlue.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                            .clickable {
                                if (!isDefaultDialer) onRequestDefaultDialer() else onRequestPermissions()
                            }
                            .padding(14.dp)
                    ) {
                        Column {
                            Text(
                                text = if (!isDefaultDialer) "Set as Default Phone App" else "Allow Phone & Contacts Access",
                                color = palette.iosBlue,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Tap to enable real iOS Call Screen & live history",
                                color = palette.secondaryText,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            if (settings.unifiedLayout && favoriteContacts.isNotEmpty() && filter == CallFilter.ALL) {
                item {
                    Text(
                        text = "Favorites",
                        color = palette.secondaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(favoriteContacts, key = { it.id }) { fav ->
                            val grad = posterGradient(fav.name)
                            Box(
                                modifier = Modifier
                                    .width(106.dp)
                                    .height(118.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(Brush.linearGradient(grad))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                                    .clickable { onCall(fav.number) }
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = fav.name.take(1).uppercase(),
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.TopStart)
                                )
                                Text(
                                    text = fav.name,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.align(Alignment.BottomStart)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }

            if (filteredLogs.isEmpty()) {
                item {
                    Text(
                        text = if (hasPermissions) "No Calls" else "Grant permission to view call history",
                        color = palette.secondaryText,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 64.dp)
                    )
                }
            } else {
                items(filteredLogs, key = { it.id }) { log ->
                    val isMissed = log.type == 3
                    val timeText = DateUtils.getRelativeTimeSpanString(
                        log.dateMillis,
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS
                    ).toString()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onCall(log.number) }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (log.type) {
                                2 -> Icons.AutoMirrored.Rounded.CallMade
                                3 -> Icons.AutoMirrored.Rounded.CallMissed
                                else -> Icons.AutoMirrored.Rounded.CallReceived
                            },
                            contentDescription = null,
                            tint = if (isMissed) palette.iosRed else palette.secondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = log.name,
                                color = if (isMissed) palette.iosRed else palette.primaryText,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (log.name != log.number) log.number else "mobile",
                                color = palette.secondaryText,
                                fontSize = 13.5.sp
                            )
                        }
                        Text(
                            text = timeText,
                            color = palette.secondaryText,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Info",
                            tint = palette.iosBlue,
                            modifier = Modifier
                                .size(24.dp)
                                .clickable {
                                    onOpenContactCard(
                                        ContactCardData(
                                            name = log.name,
                                            number = log.number,
                                            subtitle = if (isMissed) "Missed • $timeText" else timeText
                                        )
                                    )
                                }
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 50.dp),
                        color = palette.separator,
                        thickness = 0.6.dp
                    )
                }
            }
        }

        GlasmioProgressiveTopBar(
            title = if (settings.unifiedLayout) "Calls" else "Recents",
            isCollapsed = isTopCollapsed,
            progressiveBlurEnabled = settings.topBarProgressiveBlur,
            hazeState = hazeState,
            palette = palette,
            hapticEnabled = settings.hapticFeedback,
            onQuickToggleTheme = onQuickToggleTheme,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

/* ==================== APPLE CONTACTS SCREEN (A-Z) ==================== */

@Composable
private fun AppleContactsScreen(
    contacts: List<ContactEntry>,
    settings: DialerSettingsState,
    hasPermissions: Boolean,
    palette: ApplePalette,
    hazeState: HazeState,
    onRequestPermissions: () -> Unit,
    onQuickToggleTheme: () -> Unit,
    onCall: (String) -> Unit,
    onOpenContactCard: (ContactCardData) -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val isTopCollapsed by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 70 }
    }

    val grouped = remember(contacts) {
        contacts.groupBy { c ->
            val ch = c.name.firstOrNull()?.uppercaseChar() ?: '#'
            if (ch in 'A'..'Z') ch.toString() else "#"
        }.toSortedMap()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 60.dp, bottom = 112.dp)
        ) {
            item {
                Text(
                    text = "Contacts",
                    color = palette.primaryText,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.statusBarsPadding().padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(10.dp))
            }

            if (!hasPermissions) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.iosBlue.copy(alpha = 0.14f))
                            .clickable { onRequestPermissions() }
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Allow Contacts Permission", color = palette.iosBlue, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                grouped.forEach { (letter, list) ->
                    item(key = "hdr_$letter") {
                        Text(
                            text = letter,
                            color = palette.secondaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.pageBackground)
                                .padding(horizontal = 20.dp, vertical = 6.dp)
                        )
                    }
                    items(list, key = { it.id }) { contact ->
                        val clean = contact.number.replace(Regex("[^0-9+]"), "")
                        val isFav = clean in settings.favoriteNumbers
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onOpenContactCard(ContactCardData(contact.name, contact.number, "Mobile"))
                                }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.name,
                                    color = palette.primaryText,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(contact.number, color = palette.secondaryText, fontSize = 13.sp)
                            }
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "Favorite",
                                tint = if (isFav) Color(0xFFFFD60A) else palette.secondaryText,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clickable { DialerPrefs.toggleFavorite(context, contact.number) }
                            )
                            Spacer(Modifier.width(14.dp))
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Call",
                                tint = palette.iosGreen,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clickable { onCall(contact.number) }
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 20.dp),
                            color = palette.separator,
                            thickness = 0.6.dp
                        )
                    }
                }
            }
        }

        GlasmioProgressiveTopBar(
            title = "Contacts",
            isCollapsed = isTopCollapsed,
            progressiveBlurEnabled = settings.topBarProgressiveBlur,
            hazeState = hazeState,
            palette = palette,
            hapticEnabled = settings.hapticFeedback,
            onQuickToggleTheme = onQuickToggleTheme,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

/* ==================== APPLE T9 KEYPAD SCREEN ==================== */

@Composable
private fun AppleKeypadScreen(
    dialText: String,
    contacts: List<ContactEntry>,
    palette: ApplePalette,
    settings: DialerSettingsState,
    toneGenerator: ToneGenerator?,
    onDialTextChange: (String) -> Unit,
    onCall: (String) -> Unit,
    onAddContact: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current

    val t9Matches = remember(dialText, contacts) {
        val digits = dialText.filter { it.isDigit() }
        if (digits.length < 2) emptyList()
        else contacts.filter { c ->
            c.number.filter { it.isDigit() }.contains(digits) || nameToT9(c.name).contains(digits)
        }.take(2)
    }

    fun playTone(digit: String) {
        if (!settings.keypadTones) return
        val tone = when (digit) {
            "0" -> ToneGenerator.TONE_DTMF_0
            "1" -> ToneGenerator.TONE_DTMF_1
            "2" -> ToneGenerator.TONE_DTMF_2
            "3" -> ToneGenerator.TONE_DTMF_3
            "4" -> ToneGenerator.TONE_DTMF_4
            "5" -> ToneGenerator.TONE_DTMF_5
            "6" -> ToneGenerator.TONE_DTMF_6
            "7" -> ToneGenerator.TONE_DTMF_7
            "8" -> ToneGenerator.TONE_DTMF_8
            "9" -> ToneGenerator.TONE_DTMF_9
            "*" -> ToneGenerator.TONE_DTMF_S
            "#" -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        runCatching { toneGenerator?.startTone(tone, 80) }
    }

    val rows = listOf(
        listOf("1" to "", "2" to "ABC", "3" to "DEF"),
        listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
        listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
        listOf("*" to "", "0" to "+", "#" to "")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 28.dp)
            .padding(bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp)
                .height(106.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onLongPress = {
                            val pasted = clipboard.getText()?.text?.filter { it.isDigit() || it in "+*#" }.orEmpty()
                            if (pasted.isNotEmpty()) {
                                onDialTextChange(pasted)
                                Toast.makeText(context, "Pasted $pasted", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                },
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = formatDisplayNumber(dialText),
                color = palette.primaryText,
                fontSize = when {
                    dialText.length <= 10 -> 36.sp
                    dialText.length <= 14 -> 29.sp
                    else -> 23.sp
                },
                fontWeight = FontWeight.Light,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            if (t9Matches.isNotEmpty()) {
                val top = t9Matches.first()
                Text(
                    text = "${top.name}  •  ${top.number}",
                    color = palette.iosBlue,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { onCall(top.number) }
                )
            } else if (dialText.isNotEmpty()) {
                Text(
                    text = "Add Number",
                    color = palette.iosBlue,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable { onAddContact(dialText) }
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    row.forEach { (digit, letters) ->
                        AppleKeypadButton(
                            digit = digit,
                            letters = letters,
                            palette = palette,
                            hapticEnabled = settings.hapticFeedback,
                            onClick = {
                                playTone(digit)
                                onDialTextChange(dialText + digit)
                            },
                            onLongClick = if (digit == "0") {
                                { onDialTextChange("$dialText+") }
                            } else null
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.size(64.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(74.dp)
                        .iosTintedGlassButton(palette.iosGreen, CircleShape)
                        .clickable {
                            if (settings.hapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCall(dialText)
                        }
                ) {
                    Icon(Icons.Rounded.Call, "Call", tint = Color.White, modifier = Modifier.size(32.dp))
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .pointerInput(dialText, settings.hapticFeedback) {
                            detectTapGestures(
                                onTap = {
                                    if (dialText.isNotEmpty()) {
                                        if (settings.hapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDialTextChange(dialText.dropLast(1))
                                    }
                                },
                                onLongPress = {
                                    if (dialText.isNotEmpty()) {
                                        if (settings.hapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onDialTextChange("")
                                    }
                                }
                            )
                        }
                ) {
                    if (dialText.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Delete",
                            tint = palette.secondaryText,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}

/* ==================== GLASMIO-STYLE SETTINGS SCREEN ==================== */

@Composable
private fun AppleSettingsScreen(
    settings: DialerSettingsState,
    isDefaultDialer: Boolean,
    hasPermissions: Boolean,
    palette: ApplePalette,
    hazeState: HazeState,
    onRequestDefaultDialer: () -> Unit,
    onRequestPermissions: () -> Unit,
    onQuickToggleTheme: () -> Unit,
    onOpenLiquidStudio: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val isTopCollapsed by remember { derivedStateOf { scrollState.value > 70 } }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .padding(top = 60.dp, start = 16.dp, end = 16.dp, bottom = 120.dp)
        ) {
            Text(
                text = "Settings",
                color = palette.primaryText,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(16.dp))

            SettingsSectionTitle("Appearance", palette)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.groupedCardBg)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dark Appearance", color = palette.primaryText, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    IosElasticSwitch(
                        checked = palette.isDark,
                        palette = palette,
                        hapticEnabled = settings.hapticFeedback,
                        onCheckedChange = { dark ->
                            DialerPrefs.update(context) { it.copy(themeMode = if (dark) ThemeMode.NIGHT else ThemeMode.DAY) }
                        }
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.separator, thickness = 0.6.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenLiquidStudio() }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Liquid Glass", color = palette.primaryText, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    val pct = (settings.glassIntensity * 100f).roundToInt()
                    Text(
                        text = if (pct == 55) "Default" else "$pct%",
                        color = palette.secondaryText,
                        fontSize = 15.sp
                    )
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = palette.secondaryText, modifier = Modifier.size(20.dp))
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.separator, thickness = 0.6.dp)
                SettingsToggleRow(
                    title = "TopAppBar Progressive Blur",
                    subtitle = null,
                    checked = settings.topBarProgressiveBlur,
                    palette = palette,
                    hapticEnabled = settings.hapticFeedback
                ) { v -> DialerPrefs.update(context) { it.copy(topBarProgressiveBlur = v) } }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.separator, thickness = 0.6.dp)
                SettingsToggleRow(
                    title = "Reduce Transparency",
                    subtitle = null,
                    checked = settings.reduceTransparency,
                    palette = palette,
                    hapticEnabled = settings.hapticFeedback
                ) { v -> DialerPrefs.update(context) { it.copy(reduceTransparency = v) } }
            }

            Spacer(Modifier.height(18.dp))
            SettingsSectionTitle("Layout", palette)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.groupedCardBg)
                    .padding(14.dp)
            ) {
                SettingsToggleRow(
                    title = "Separate Search Item",
                    subtitle = "Detached circular glass Search button",
                    checked = settings.separateSearchItem,
                    palette = palette,
                    hapticEnabled = settings.hapticFeedback
                ) { v -> DialerPrefs.update(context) { it.copy(separateSearchItem = v) } }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.separator, thickness = 0.6.dp)
                SettingsToggleRow(
                    title = "Always Expand Navigation Bar",
                    subtitle = "Disable scroll-collapse morph animation",
                    checked = settings.alwaysExpandNavBar,
                    palette = palette,
                    hapticEnabled = settings.hapticFeedback
                ) { v -> DialerPrefs.update(context) { it.copy(alwaysExpandNavBar = v) } }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.separator, thickness = 0.6.dp)
                SettingsToggleRow(
                    title = "Unified Calls Layout",
                    subtitle = "Pin Favorites posters above Recents",
                    checked = settings.unifiedLayout,
                    palette = palette,
                    hapticEnabled = settings.hapticFeedback
                ) { v -> DialerPrefs.update(context) { it.copy(unifiedLayout = v) } }
            }

            Spacer(Modifier.height(18.dp))
            SettingsSectionTitle("iOS Phone Features", palette)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.groupedCardBg)
                    .padding(14.dp)
            ) {
                SettingsToggleRow(
                    title = "Slide to Answer",
                    subtitle = "Liquid glass slider on incoming calls",
                    checked = settings.slideToAnswer,
                    palette = palette,
                    hapticEnabled = settings.hapticFeedback
                ) { v -> DialerPrefs.update(context) { it.copy(slideToAnswer = v) } }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.separator, thickness = 0.6.dp)
                SettingsToggleRow(
                    title = "LED Flash for Alerts",
                    subtitle = "Blink rear LED on incoming calls",
                    checked = settings.flashOnCall,
                    palette = palette,
                    hapticEnabled = settings.hapticFeedback
                ) { v -> DialerPrefs.update(context) { it.copy(flashOnCall = v) } }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.separator, thickness = 0.6.dp)
                SettingsToggleRow(
                    title = "Announce Calls",
                    subtitle = "Speak caller name aloud",
                    checked = settings.announceCaller,
                    palette = palette,
                    hapticEnabled = settings.hapticFeedback
                ) { v -> DialerPrefs.update(context) { it.copy(announceCaller = v) } }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.separator, thickness = 0.6.dp)
                SettingsToggleRow(
                    title = "Keypad Tones & Haptics",
                    subtitle = "DTMF sound & Apple Taptic response",
                    checked = settings.keypadTones && settings.hapticFeedback,
                    palette = palette,
                    hapticEnabled = settings.hapticFeedback
                ) { v -> DialerPrefs.update(context) { it.copy(keypadTones = v, hapticFeedback = v) } }
            }

            Spacer(Modifier.height(18.dp))
            SettingsSectionTitle("System", palette)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.groupedCardBg)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onRequestDefaultDialer() }.padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Default Phone App", color = palette.primaryText, fontSize = 16.sp)
                    Text(
                        text = if (isDefaultDialer) "Active" else "Set Now",
                        color = if (isDefaultDialer) palette.iosGreen else palette.iosBlue,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = palette.separator, thickness = 0.6.dp)
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onRequestPermissions() }.padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Phone & Contacts Permissions", color = palette.primaryText, fontSize = 16.sp)
                    Text(
                        text = if (hasPermissions) "Granted" else "Grant",
                        color = if (hasPermissions) palette.iosGreen else palette.iosBlue,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        GlasmioProgressiveTopBar(
            title = "Settings",
            isCollapsed = isTopCollapsed,
            progressiveBlurEnabled = settings.topBarProgressiveBlur,
            hazeState = hazeState,
            palette = palette,
            hapticEnabled = settings.hapticFeedback,
            onQuickToggleTheme = onQuickToggleTheme,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

/* ==================== LIQUID GLASS STUDIO SUBPAGE (EXACT VIDEO 0:51–1:04!) ==================== */

@Composable
private fun LiquidGlassStudioScreen(
    settings: DialerSettingsState,
    palette: ApplePalette,
    onQuickToggleTheme: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val previewHaze = remember { HazeState() }
    var swipeOffset by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { translationX = swipeOffset.coerceAtLeast(0f) }
            .background(palette.pageBackground)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (swipeOffset > 140f) onBack()
                        swipeOffset = 0f
                    },
                    onDragCancel = { swipeOffset = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        if (swipeOffset > 0f || dragAmount > 0f) {
                            swipeOffset = (swipeOffset + dragAmount).coerceAtLeast(0f)
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(palette.groupedCardBg)
                        .border(0.8.dp, palette.glassRimMid, CircleShape)
                        .clickable { onBack() }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, "Back", tint = palette.primaryText, modifier = Modifier.size(18.dp).padding(start = 4.dp))
                }
                Text(
                    text = "${(settings.glassIntensity * 100f).roundToInt()}%",
                    color = palette.secondaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(14.dp))
            Text("Liquid Glass", color = palette.primaryText, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))

            // Live Interactive Backdrop Blur Preview Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .clip(RoundedCornerShape(30.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .haze(state = previewHaze)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1D4ED8), Color(0xFF0EA5E9), Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEC4899))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 66.dp)) {
                        Text("iOS 27 Liquid Glass", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Text("Live Android 12 RenderEffect Blur", color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp)
                    }
                }

                // Floating Glass Search Pill live-blurring the vibrant card!
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(52.dp)
                        .realLiquidGlass(hazeState = previewHaze, palette = palette, shape = RoundedCornerShape(26.dp))
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, null, tint = palette.primaryText.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Search", color = palette.primaryText.copy(alpha = 0.78f), fontSize = 16.sp)
                }
            }

            Spacer(Modifier.height(22.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.groupedCardBg)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Clear", color = palette.secondaryText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Text("Frosted", color = palette.secondaryText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.height(6.dp))
                    IosGlassSlider(
                        value = settings.glassIntensity,
                        palette = palette,
                        hapticEnabled = settings.hapticFeedback,
                        onValueChange = { v ->
                            DialerPrefs.update(context) { it.copy(glassIntensity = v) }
                        }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            IosLiquidSegmentedControl(
                options = listOf("Clear Glass", "Tinted Glass"),
                selectedIndex = if (settings.glassStyle == GlassStyle.CLEAR) 0 else 1,
                palette = palette,
                hapticEnabled = settings.hapticFeedback,
                onSelect = { idx ->
                    DialerPrefs.update(context) {
                        it.copy(glassStyle = if (idx == 0) GlassStyle.CLEAR else GlassStyle.TINTED)
                    }
                }
            )
        }
    }
}

/* ==================== FULL-SCREEN APPLE CONTACT CARD WITH SWIPE-BACK ==================== */

@Composable
private fun AppleContactCardScreen(
    card: ContactCardData,
    isFavorite: Boolean,
    palette: ApplePalette,
    onBack: () -> Unit,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onAddContact: () -> Unit
) {
    val posterColors = remember(card.name) { posterGradient(card.name) }
    val cardHaze = remember { HazeState() }
    var swipeOffset by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { translationX = swipeOffset.coerceAtLeast(0f) }
            .background(palette.pageBackground)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (swipeOffset > 140f) onBack()
                        swipeOffset = 0f
                    },
                    onDragCancel = { swipeOffset = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        if (swipeOffset > 0f || dragAmount > 0f) {
                            swipeOffset = (swipeOffset + dragAmount).coerceAtLeast(0f)
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .haze(state = cardHaze)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .background(Brush.verticalGradient(posterColors + listOf(palette.pageBackground)))
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                            .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                    ) {
                        Text(
                            text = card.name.take(1).uppercase(),
                            color = Color.White,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = card.name,
                        color = palette.primaryText,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(text = card.subtitle, color = palette.secondaryText, fontSize = 14.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppleContactActionTile(Icons.AutoMirrored.Rounded.Message, "message", palette.iosBlue, palette, Modifier.weight(1f), onMessage)
                AppleContactActionTile(Icons.Rounded.Call, "call", palette.iosGreen, palette, Modifier.weight(1f), onCall)
                AppleContactActionTile(
                    if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    if (isFavorite) "starred" else "favorite",
                    if (isFavorite) Color(0xFFFFD60A) else palette.iosBlue,
                    palette,
                    Modifier.weight(1f),
                    onToggleFavorite
                )
                AppleContactActionTile(Icons.Rounded.Share, "share", palette.iosBlue, palette, Modifier.weight(1f), onShare)
            }

            Spacer(Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.groupedCardBg)
                    .clickable { onCall() }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text("mobile", color = palette.secondaryText, fontSize = 13.sp)
                Spacer(Modifier.height(3.dp))
                Text(formatDisplayNumber(card.number), color = palette.iosBlue, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            }

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.groupedCardBg)
            ) {
                ContactGroupedRow("Send Message", palette.iosBlue, onMessage)
                HorizontalDivider(modifier = Modifier.padding(start = 16.dp), color = palette.separator, thickness = 0.6.dp)
                ContactGroupedRow("Share Contact", palette.iosBlue, onShare)
                HorizontalDivider(modifier = Modifier.padding(start = 16.dp), color = palette.separator, thickness = 0.6.dp)
                ContactGroupedRow(if (isFavorite) "Remove from Favorites" else "Add to Favorites", palette.iosBlue, onToggleFavorite)
                if (card.name == card.number) {
                    HorizontalDivider(modifier = Modifier.padding(start = 16.dp), color = palette.separator, thickness = 0.6.dp)
                    ContactGroupedRow("Create New Contact", palette.iosBlue, onAddContact)
                }
            }

            Spacer(Modifier.height(48.dp))
        }

        // Floating Real-Blur Liquid Glass Back Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 16.dp, top = 12.dp)
                .height(40.dp)
                .realLiquidGlass(hazeState = cardHaze, palette = palette, shape = RoundedCornerShape(20.dp), blurRadius = 18.dp)
                .clickable { onBack() }
                .padding(horizontal = 14.dp)
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, "Back", tint = palette.primaryText, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(2.dp))
            Text("Back", color = palette.primaryText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun AppleContactActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    palette: ApplePalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(66.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.groupedCardBg)
            .clickable { onClick() }
            .padding(vertical = 8.dp)
    ) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = tint, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ContactGroupedRow(title: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(title, color = color, fontSize = 16.sp, fontWeight = FontWeight.Normal)
    }
}

@Composable
private fun SettingsSectionTitle(title: String, palette: ApplePalette) {
    Text(
        text = title,
        color = palette.secondaryText,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 10.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    palette: ApplePalette,
    hapticEnabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = palette.primaryText, fontSize = 16.sp)
            if (subtitle != null) {
                Text(subtitle, color = palette.secondaryText, fontSize = 12.5.sp)
            }
        }
        IosElasticSwitch(
            checked = checked,
            palette = palette,
            hapticEnabled = hapticEnabled,
            onCheckedChange = onCheckedChange
        )
    }
}

/* ==================== HELPERS ==================== */

private fun posterGradient(name: String): List<Color> {
    val palettes = listOf(
        listOf(Color(0xFF1D4ED8), Color(0xFF0EA5E9)),
        listOf(Color(0xFF7C3AED), Color(0xFFEC4899)),
        listOf(Color(0xFF0F766E), Color(0xFF10B981)),
        listOf(Color(0xFFC2410C), Color(0xFFF59E0B)),
        listOf(Color(0xFF4338CA), Color(0xFF6366F1))
    )
    return palettes[abs(name.hashCode()) % palettes.size]
}

private fun nameToT9(name: String): String = buildString {
    name.uppercase().forEach { ch ->
        when (ch) {
            'A', 'B', 'C' -> append('2')
            'D', 'E', 'F' -> append('3')
            'G', 'H', 'I' -> append('4')
            'J', 'K', 'L' -> append('5')
            'M', 'N', 'O' -> append('6')
            'P', 'Q', 'R', 'S' -> append('7')
            'T', 'U', 'V' -> append('8')
            'W', 'X', 'Y', 'Z' -> append('9')
        }
    }
}

private fun formatDisplayNumber(raw: String): String {
    if (raw.contains('*') || raw.contains('#')) return raw
    val digits = raw.filter { it.isDigit() }
    return when {
        raw.startsWith("+91") && digits.length == 12 -> "+91 ${digits.substring(2, 7)} ${digits.substring(7)}"
        digits.length == 10 && !raw.startsWith("+") -> "${digits.substring(0, 5)} ${digits.substring(5)}"
        else -> raw
    }
}
