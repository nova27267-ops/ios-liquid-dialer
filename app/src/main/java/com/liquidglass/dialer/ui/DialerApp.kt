package com.liquidglass.dialer.ui

import android.app.Activity
import android.media.AudioManager
import android.media.ToneGenerator
import android.provider.CallLog
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.liquidglass.dialer.data.ContactItem
import com.liquidglass.dialer.data.DialerPrefs
import com.liquidglass.dialer.data.DialerSettingsState
import com.liquidglass.dialer.data.GlassStyle
import com.liquidglass.dialer.data.PhoneRepository
import com.liquidglass.dialer.data.RecentCallItem
import com.liquidglass.dialer.data.ThemeMode
import com.liquidglass.dialer.telecom.CallManager

enum class CallFilter(val label: String) { ALL("All"), MISSED("Missed"), UNKNOWN("Unknown") }

@OptIn(ExperimentalMaterial3Api::class)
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
    val clipboard = LocalClipboardManager.current
    val settings by DialerPrefs.state.collectAsState()
    val palette = rememberApplePalette(settings.themeMode, settings.glassStyle)

    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !palette.isDark
        controller.isAppearanceLightNavigationBars = !palette.isDark
    }

    var selectedTab by remember { mutableStateOf(MainNavTab.KEYPAD) }
    var isSettingsOpen by remember { mutableStateOf(false) }
    var dialedNumber by remember { mutableStateOf(initialNumber) }
    var contacts by remember { mutableStateOf<List<ContactItem>>(emptyList()) }
    var recents by remember { mutableStateOf<List<RecentCallItem>>(emptyList()) }
    var detailSheetTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(initialNumber) {
        if (initialNumber.isNotBlank()) {
            dialedNumber = initialNumber
            selectedTab = MainNavTab.KEYPAD
            isSettingsOpen = false
        }
    }

    LaunchedEffect(hasPermissions, selectedTab, isSettingsOpen) {
        if (hasPermissions) {
            contacts = PhoneRepository.loadContacts(context)
            recents = PhoneRepository.loadRecentCalls(context)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            if ((!isDefaultDialer || !hasPermissions) && !isSettingsOpen) {
                SetupPillBanner(
                    palette = palette,
                    isDefaultDialer = isDefaultDialer,
                    onClick = { if (!isDefaultDialer) onRequestDefaultDialer() else onRequestPermissions() }
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                val activeScreen = if (isSettingsOpen) "SETTINGS" else selectedTab.name
                AnimatedContent(
                    targetState = activeScreen,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(animationSpec = tween(200), initialScale = 0.98f)) togetherWith fadeOut(tween(130))
                    },
                    label = "iosScreenSwitch"
                ) { screen ->
                    when (screen) {
                        "SETTINGS" -> SettingsScreen(
                            palette = palette,
                            settings = settings,
                            isDefaultDialer = isDefaultDialer,
                            hasPermissions = hasPermissions,
                            onRequestDefaultDialer = onRequestDefaultDialer,
                            onRequestPermissions = onRequestPermissions,
                            onUpdate = { DialerPrefs.update(context, it) }
                        )
                        MainNavTab.CALLS.name -> UnifiedCallsScreen(
                            recents = recents,
                            contacts = contacts,
                            settings = settings,
                            palette = palette,
                            onInfo = { name, num -> detailSheetTarget = name to num },
                            onCall = { CallManager.placeCall(context, it, onRequestPermissions) }
                        )
                        MainNavTab.CONTACTS.name -> ContactsScreen(
                            contacts = contacts,
                            favorites = settings.favoriteNumbers,
                            palette = palette,
                            onToggleFav = { DialerPrefs.toggleFavorite(context, it) },
                            onInfo = { name, num -> detailSheetTarget = name to num },
                            onCall = { CallManager.placeCall(context, it, onRequestPermissions) }
                        )
                        else -> KeypadScreen(
                            number = dialedNumber,
                            contacts = contacts,
                            palette = palette,
                            settings = settings,
                            onNumberChange = { dialedNumber = it },
                            onAddContact = { CallManager.openAddContact(context, dialedNumber) },
                            onCall = {
                                if (dialedNumber.isNotBlank()) {
                                    CallManager.placeCall(context, dialedNumber, onRequestPermissions)
                                } else if (recents.isNotEmpty()) {
                                    dialedNumber = recents.first().number
                                }
                            }
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, palette.pageBackground.copy(alpha = 0.88f), palette.pageBackground)
                    )
                )
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            AppleFloatingGlassDock(
                selectedTab = selectedTab,
                isSettingsOpen = isSettingsOpen,
                palette = palette,
                hapticEnabled = settings.hapticFeedback,
                onSelectTab = {
                    isSettingsOpen = false
                    selectedTab = it
                },
                onToggleSettings = { isSettingsOpen = !isSettingsOpen }
            )
        }

        // iOS Contact Info Bottom Sheet
        detailSheetTarget?.let { (name, num) ->
            val clean = num.replace(Regex("[^0-9+]"), "")
            val isFav = clean in settings.favoriteNumbers
            ModalBottomSheet(
                onDismissRequest = { detailSheetTarget = null },
                containerColor = palette.groupedCardBg
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(palette.iosBlue.copy(alpha = 0.18f))
                    ) {
                        Text(
                            text = name.firstOrNull()?.uppercase() ?: "#",
                            color = palette.iosBlue,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(name, color = palette.primaryText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(PhoneRepository.formatDisplayNumber(num), color = palette.secondaryText, fontSize = 15.sp)
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SheetActionPill(Icons.Rounded.Call, "Call", palette.iosGreen, palette) {
                            detailSheetTarget = null
                            CallManager.placeCall(context, num, onRequestPermissions)
                        }
                        SheetActionPill(Icons.Rounded.Message, "Message", palette.iosBlue, palette) {
                            detailSheetTarget = null
                            CallManager.openSms(context, num)
                        }
                        SheetActionPill(
                            if (isFav) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            if (isFav) "Unstar" else "Favorite",
                            Color(0xFFFFB300),
                            palette
                        ) {
                            DialerPrefs.toggleFavorite(context, num)
                        }
                        SheetActionPill(Icons.Rounded.ContentCopy, "Copy", palette.primaryText, palette) {
                            clipboard.setText(AnnotatedString(num))
                            Toast.makeText(context, "Number copied", Toast.LENGTH_SHORT).show()
                            detailSheetTarget = null
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetActionPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    palette: ApplePalette,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.pageBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = palette.primaryText, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SetupPillBanner(
    palette: ApplePalette,
    isDefaultDialer: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.iosBlue.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.VerifiedUser, null, tint = palette.iosBlue, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = if (!isDefaultDialer) "Set as Default Phone App for iOS Call Screen" else "Allow Phone & Contacts permissions",
            color = palette.iosBlue,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun KeypadScreen(
    number: String,
    contacts: List<ContactItem>,
    palette: ApplePalette,
    settings: DialerSettingsState,
    onNumberChange: (String) -> Unit,
    onAddContact: () -> Unit,
    onCall: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val toneGen = remember {
        try { ToneGenerator(AudioManager.STREAM_DTMF, 65) } catch (_: Exception) { null }
    }
    DisposableEffect(Unit) { onDispose { toneGen?.release() } }

    val matchedContact = remember(number, contacts) {
        val clean = number.replace(Regex("[^0-9+]"), "")
        if (clean.length < 2) null
        else contacts.firstOrNull {
            it.normalizedNumber.contains(clean) || it.t9Key.contains(clean)
        }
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
        try { toneGen?.startTone(tone, 85) } catch (_: Exception) {}
    }

    val rows = listOf(
        listOf("1" to "", "2" to "ABC", "3" to "DEF"),
        listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
        listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
        listOf("*" to "", "0" to "+", "#" to "")
    )

    var callPressed by remember { mutableStateOf(false) }
    val callScale by animateFloatAsState(
        targetValue = if (callPressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 540f),
        label = "callBounce"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp)
            .padding(bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onLongPress = {
                            val pasted = clipboard.getText()?.text?.replace(Regex("[^0-9+*#]"), "").orEmpty()
                            if (pasted.isNotEmpty()) {
                                onNumberChange(pasted)
                                Toast.makeText(context, "Pasted number", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = PhoneRepository.formatDisplayNumber(number),
                    color = palette.primaryText,
                    fontSize = if (number.length > 12) 26.sp else 36.sp,
                    fontWeight = FontWeight.Light,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                if (matchedContact != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.iosBlue.copy(alpha = 0.14f))
                            .clickable { onNumberChange(matchedContact.number) }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${matchedContact.name} · ${matchedContact.number}",
                            color = palette.iosBlue,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (number.length >= 3) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onAddContact)
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, null, tint = palette.iosBlue, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Add Number", color = palette.iosBlue, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { (digit, letters) ->
                    AppleKeypadButton(
                        digit = digit,
                        letters = letters,
                        palette = palette,
                        hapticEnabled = settings.hapticFeedback,
                        onClick = {
                            playTone(digit)
                            onNumberChange(number + digit)
                        },
                        onLongClick = if (digit == "0") {
                            { onNumberChange("$number+") }
                        } else null
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Spacer(Modifier.height(2.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.size(74.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(74.dp)
                    .scale(callScale)
                    .iosTintedGlassButton(palette.iosGreen, CircleShape)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                callPressed = true
                                if (settings.hapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                tryAwaitRelease()
                                callPressed = false
                            },
                            onTap = { onCall() }
                        )
                    }
            ) {
                Icon(Icons.Rounded.Call, "Call", tint = Color.White, modifier = Modifier.size(32.dp))
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(74.dp)
                    .pointerInput(number) {
                        detectTapGestures(
                            onTap = {
                                if (number.isNotEmpty()) {
                                    if (settings.hapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNumberChange(number.dropLast(1))
                                }
                            },
                            onLongPress = { onNumberChange("") }
                        )
                    }
            ) {
                if (number.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Delete",
                        tint = palette.secondaryText,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UnifiedCallsScreen(
    recents: List<RecentCallItem>,
    contacts: List<ContactItem>,
    settings: DialerSettingsState,
    palette: ApplePalette,
    onInfo: (String, String) -> Unit,
    onCall: (String) -> Unit
) {
    var filter by remember { mutableStateOf(CallFilter.ALL) }

    val favoriteContacts = remember(contacts, settings.favoriteNumbers) {
        contacts.filter { it.normalizedNumber in settings.favoriteNumbers }
    }
    val filteredRecents = remember(recents, filter) {
        when (filter) {
            CallFilter.ALL -> recents
            CallFilter.MISSED -> recents.filter { it.type == CallLog.Calls.MISSED_TYPE }
            CallFilter.UNKNOWN -> recents.filter { it.isUnknown }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 116.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (settings.unifiedLayout) "Calls" else "Recents",
                    color = palette.primaryText,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CallFilter.entries.forEach { f ->
                        val active = f == filter
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (active) palette.iosBlue else palette.groupedCardBg)
                                .clickable { filter = f }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = f.label,
                                color = if (active) Color.White else palette.primaryText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        if (settings.unifiedLayout && favoriteContacts.isNotEmpty()) {
            item {
                Text(
                    text = "Favorites",
                    color = palette.secondaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 8.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(favoriteContacts, key = { it.id }) { fav ->
                        val posterColors = listOf(
                            listOf(Color(0xFF2563EB), Color(0xFF0EA5E9)),
                            listOf(Color(0xFF7C3AED), Color(0xFFEC4899)),
                            listOf(Color(0xFF059669), Color(0xFF14B8A6)),
                            listOf(Color(0xFFEA580C), Color(0xFFF59E0B))
                        )[(fav.name.hashCode() and 0x7FFFFFFF) % 4]

                        Box(
                            modifier = Modifier
                                .size(width = 104.dp, height = 114.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Brush.linearGradient(posterColors))
                                .clickable { onCall(fav.number) }
                                .padding(12.dp)
                        ) {
                            Text(
                                text = fav.name.firstOrNull()?.uppercase() ?: "#",
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.TopStart)
                            )
                            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                Text(
                                    text = fav.name,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text("mobile", color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }

        if (filteredRecents.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No calls to show", color = palette.secondaryText, fontSize = 15.sp)
                }
            }
        } else {
            items(filteredRecents, key = { it.id }) { item ->
                val isMissed = item.type == CallLog.Calls.MISSED_TYPE
                val icon = when (item.type) {
                    CallLog.Calls.OUTGOING_TYPE -> Icons.Rounded.CallMade
                    CallLog.Calls.MISSED_TYPE -> Icons.Rounded.CallMissed
                    else -> Icons.Rounded.CallReceived
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCall(item.number) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isMissed) palette.iosRed else palette.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                color = if (isMissed) palette.iosRed else palette.primaryText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.durationLabel} · ${item.formattedTime}",
                                color = palette.secondaryText,
                                fontSize = 12.5.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Info",
                            tint = palette.iosBlue,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { onInfo(item.name, item.number) }
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 52.dp),
                        thickness = 0.5.dp,
                        color = palette.separator
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactsScreen(
    contacts: List<ContactItem>,
    favorites: Set<String>,
    palette: ApplePalette,
    onToggleFav: (String) -> Unit,
    onInfo: (String, String) -> Unit,
    onCall: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val grouped = remember(query, contacts) {
        val list = if (query.isBlank()) contacts else contacts.filter {
            it.name.contains(query, ignoreCase = true) || it.number.contains(query)
        }
        list.groupBy { it.sectionLetter }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Contacts",
            color = palette.primaryText,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.groupedCardBg)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, null, tint = palette.secondaryText, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) Text("Search", color = palette.secondaryText, fontSize = 15.sp)
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = palette.primaryText, fontSize = 15.sp),
                    cursorBrush = SolidColor(palette.iosBlue),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 116.dp)
        ) {
            grouped.forEach { (letter, sectionContacts) ->
                item(key = "hdr_$letter") {
                    Text(
                        text = letter,
                        color = palette.secondaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.groupedCardBg.copy(alpha = 0.65f))
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
                items(sectionContacts, key = { it.id }) { contact ->
                    val isFav = contact.normalizedNumber in favorites
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onInfo(contact.name, contact.number) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(palette.groupedCardBg)
                            ) {
                                Text(
                                    text = contact.name.firstOrNull()?.uppercase() ?: "#",
                                    color = palette.primaryText,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.name,
                                    color = palette.primaryText,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(contact.number, color = palette.secondaryText, fontSize = 13.sp)
                            }
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "Favorite",
                                tint = if (isFav) Color(0xFFFFB300) else palette.secondaryText,
                                modifier = Modifier
                                    .size(23.dp)
                                    .clickable { onToggleFav(contact.number) }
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
                            modifier = Modifier.padding(start = 70.dp),
                            thickness = 0.5.dp,
                            color = palette.separator
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    palette: ApplePalette,
    settings: DialerSettingsState,
    isDefaultDialer: Boolean,
    hasPermissions: Boolean,
    onRequestDefaultDialer: () -> Unit,
    onRequestPermissions: () -> Unit,
    onUpdate: ((DialerSettingsState) -> DialerSettingsState) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Phone Settings", color = palette.primaryText, fontSize = 32.sp, fontWeight = FontWeight.Bold)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.groupedCardBg)
                .padding(14.dp)
        ) {
            Text("Appearance", color = palette.secondaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SegmentChip("Auto", Icons.Rounded.AutoAwesome, settings.themeMode == ThemeMode.AUTO, palette, Modifier.weight(1f)) {
                    onUpdate { it.copy(themeMode = ThemeMode.AUTO) }
                }
                SegmentChip("Day", Icons.Rounded.WbSunny, settings.themeMode == ThemeMode.DAY, palette, Modifier.weight(1f)) {
                    onUpdate { it.copy(themeMode = ThemeMode.DAY) }
                }
                SegmentChip("Night", Icons.Rounded.DarkMode, settings.themeMode == ThemeMode.NIGHT, palette, Modifier.weight(1f)) {
                    onUpdate { it.copy(themeMode = ThemeMode.NIGHT) }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Liquid Glass Style (iOS 26)", color = palette.secondaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SegmentChip("Clear Glass", Icons.Rounded.Layers, settings.glassStyle == GlassStyle.CLEAR, palette, Modifier.weight(1f)) {
                    onUpdate { it.copy(glassStyle = GlassStyle.CLEAR) }
                }
                SegmentChip("Tinted Glass", Icons.Rounded.Layers, settings.glassStyle == GlassStyle.TINTED, palette, Modifier.weight(1f)) {
                    onUpdate { it.copy(glassStyle = GlassStyle.TINTED) }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.groupedCardBg)
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            IosSwitchRow(Icons.Rounded.AutoAwesome, "Unified iOS 26 Layout", "Favorites posters + Calls together", settings.unifiedLayout, palette) { v ->
                onUpdate { it.copy(unifiedLayout = v) }
            }
            HorizontalDivider(color = palette.separator, thickness = 0.5.dp)
            IosSwitchRow(Icons.Rounded.TouchApp, "Slide to Answer", "iOS liquid glass slider on incoming calls", settings.slideToAnswer, palette) { v ->
                onUpdate { it.copy(slideToAnswer = v) }
            }
            HorizontalDivider(color = palette.separator, thickness = 0.5.dp)
            IosSwitchRow(Icons.Rounded.FlashOn, "LED Flash for Alerts", "Blink camera flash on incoming calls", settings.flashOnCall, palette) { v ->
                onUpdate { it.copy(flashOnCall = v) }
            }
            HorizontalDivider(color = palette.separator, thickness = 0.5.dp)
            IosSwitchRow(Icons.Rounded.RecordVoiceOver, "Announce Calls", "Speak caller name aloud when ringing", settings.announceCaller, palette) { v ->
                onUpdate { it.copy(announceCaller = v) }
            }
            HorizontalDivider(color = palette.separator, thickness = 0.5.dp)
            IosSwitchRow(Icons.Rounded.VolumeUp, "Keypad Tones", "Play crisp DTMF dialer sounds", settings.keypadTones, palette) { v ->
                onUpdate { it.copy(keypadTones = v) }
            }
            HorizontalDivider(color = palette.separator, thickness = 0.5.dp)
            IosSwitchRow(Icons.Rounded.Vibration, "Haptic Touch", "Apple-style tactile tap vibration", settings.hapticFeedback, palette) { v ->
                onUpdate { it.copy(hapticFeedback = v) }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.groupedCardBg)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatusRow("Default Phone App", isDefaultDialer, palette, onRequestDefaultDialer)
            HorizontalDivider(color = palette.separator, thickness = 0.5.dp)
            StatusRow("Call, Contacts & Log Permissions", hasPermissions, palette, onRequestPermissions)
        }
    }
}

@Composable
private fun SegmentChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    palette: ApplePalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.iosBlue else palette.pageBackground)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, label, tint = if (selected) Color.White else palette.primaryText, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = if (selected) Color.White else palette.primaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun IosSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    palette: ApplePalette,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = palette.iosBlue, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = palette.primaryText, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = palette.secondaryText, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.iosGreen
            )
        )
    }
}

@Composable
private fun StatusRow(
    title: String,
    ready: Boolean,
    palette: ApplePalette,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !ready, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.VerifiedUser,
            contentDescription = null,
            tint = if (ready) palette.iosGreen else palette.iosBlue,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(title, color = palette.primaryText, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(
            text = if (ready) "Active" else "Enable",
            color = if (ready) palette.iosGreen else palette.iosBlue,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
