package com.liquidglass.dialer.ui

import android.media.AudioManager
import android.media.ToneGenerator
import android.provider.CallLog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidglass.dialer.data.ContactItem
import com.liquidglass.dialer.data.PhoneRepository
import com.liquidglass.dialer.data.RecentCallItem
import com.liquidglass.dialer.telecom.CallManager

@Composable
fun DialerApp(
    initialNumber: String,
    isDefaultDialer: Boolean,
    hasPermissions: Boolean,
    onRequestDefaultDialer: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(DialerTab.KEYPAD) }
    var dialedNumber by remember { mutableStateOf(initialNumber) }
    var contacts by remember { mutableStateOf<List<ContactItem>>(emptyList()) }
    var recents by remember { mutableStateOf<List<RecentCallItem>>(emptyList()) }

    LaunchedEffect(initialNumber) {
        if (initialNumber.isNotBlank()) {
            dialedNumber = initialNumber
            selectedTab = DialerTab.KEYPAD
        }
    }

    LaunchedEffect(hasPermissions, selectedTab) {
        if (hasPermissions) {
            contacts = PhoneRepository.loadContacts(context)
            recents = PhoneRepository.loadRecentCalls(context)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LiquidAuroraBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            if (!isDefaultDialer || !hasPermissions) {
                SetupGlassBanner(
                    isDefaultDialer = isDefaultDialer,
                    hasPermissions = hasPermissions,
                    onClick = {
                        if (!isDefaultDialer) onRequestDefaultDialer()
                        else onRequestPermissions()
                    }
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "tabTransition"
                ) { tab ->
                    when (tab) {
                        DialerTab.KEYPAD -> KeypadScreen(
                            number = dialedNumber,
                            contacts = contacts,
                            onNumberChange = { dialedNumber = it },
                            onCall = {
                                if (dialedNumber.isNotBlank()) {
                                    CallManager.placeCall(context, dialedNumber)
                                } else if (recents.isNotEmpty()) {
                                    dialedNumber = recents.first().number
                                }
                            }
                        )
                        DialerTab.RECENTS -> RecentsScreen(
                            recents = recents,
                            onCall = { CallManager.placeCall(context, it) }
                        )
                        DialerTab.CONTACTS -> ContactsScreen(
                            contacts = contacts,
                            onCall = { CallManager.placeCall(context, it) }
                        )
                    }
                }
            }

            LiquidGlassBottomBar(
                selectedTab = selectedTab,
                onSelect = { selectedTab = it }
            )
        }
    }
}

@Composable
private fun SetupGlassBanner(
    isDefaultDialer: Boolean,
    hasPermissions: Boolean,
    onClick: () -> Unit
) {
    val label = if (!isDefaultDialer) {
        "Tap to set as Default Phone App (for Liquid Glass Call Screen)"
    } else {
        "Tap to allow Contacts & Call Log permissions"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .liquidGlass(shape = RoundedCornerShape(20.dp), tint = Color(0xFF38BDF8), fillAlpha = 0.20f)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.VerifiedUser,
            contentDescription = null,
            tint = Color(0xFF7DD3FC),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun KeypadScreen(
    number: String,
    contacts: List<ContactItem>,
    onNumberChange: (String) -> Unit,
    onCall: () -> Unit
) {
    val toneGen = remember {
        try {
            ToneGenerator(AudioManager.STREAM_DTMF, 65)
        } catch (_: Exception) {
            null
        }
    }
    DisposableEffect(Unit) {
        onDispose { toneGen?.release() }
    }

    val matchedContact = remember(number, contacts) {
        if (number.length < 2) null
        else contacts.firstOrNull {
            it.number.replace(Regex("[^0-9+]"), "").contains(number)
        }
    }

    fun playTone(digit: String) {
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
        try {
            toneGen?.startTone(tone, 90)
        } catch (_: Exception) {
        }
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
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = number,
                    color = Color.White,
                    fontSize = if (number.length > 12) 28.sp else 36.sp,
                    fontWeight = FontWeight.Light,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (matchedContact != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = matchedContact.name,
                        color = Color(0xFF7DD3FC),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { (digit, letters) ->
                    LiquidGlassDialButton(
                        digit = digit,
                        letters = letters,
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
            Spacer(Modifier.height(14.dp))
        }

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.size(72.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(76.dp)
                    .liquidGlass(
                        shape = CircleShape,
                        tint = Color(0xFF22C55E),
                        fillAlpha = 0.72f,
                        borderAlpha = 0.85f
                    )
                    .clickable(onClick = onCall)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = "Call",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .pointerInput(number) {
                        detectTapGestures(
                            onTap = {
                                if (number.isNotEmpty()) onNumberChange(number.dropLast(1))
                            },
                            onLongPress = {
                                onNumberChange("")
                            }
                        )
                    }
            ) {
                if (number.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Delete",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentsScreen(
    recents: List<RecentCallItem>,
    onCall: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Text(
            text = "Recents",
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 12.dp, bottom = 14.dp)
        )
        if (recents.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No recent calls yet", color = Color.White.copy(alpha = 0.6f))
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(recents, key = { it.id }) { item ->
                    val isMissed = item.type == CallLog.Calls.MISSED_TYPE
                    val icon = when (item.type) {
                        CallLog.Calls.OUTGOING_TYPE -> Icons.Rounded.CallMade
                        CallLog.Calls.MISSED_TYPE -> Icons.Rounded.CallMissed
                        else -> Icons.Rounded.CallReceived
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(shape = RoundedCornerShape(22.dp), fillAlpha = 0.12f)
                            .clickable { onCall(item.number) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isMissed) Color(0xFFFF6B6B) else Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                color = if (isMissed) Color(0xFFFF6B6B) else Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.number,
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = item.formattedTime,
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsScreen(
    contacts: List<ContactItem>,
    onCall: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, contacts) {
        if (query.isBlank()) contacts
        else contacts.filter {
            it.name.contains(query, ignoreCase = true) || it.number.contains(query)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Text(
            text = "Contacts",
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(shape = RoundedCornerShape(24.dp), fillAlpha = 0.14f)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text("Search contacts", color = Color.White.copy(alpha = 0.5f), fontSize = 15.sp)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                    cursorBrush = SolidColor(Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(filtered, key = { it.id }) { contact ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(shape = RoundedCornerShape(22.dp), fillAlpha = 0.12f)
                        .clickable { onCall(contact.number) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .liquidGlass(shape = CircleShape, tint = Color(0xFF38BDF8), fillAlpha = 0.28f)
                    ) {
                        Text(
                            text = contact.name.firstOrNull()?.uppercase() ?: "#",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = contact.name,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = contact.number,
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 13.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Call",
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
