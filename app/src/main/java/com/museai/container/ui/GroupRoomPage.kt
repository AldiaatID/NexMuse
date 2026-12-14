package com.museai.container.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.museai.container.GroupRoom
import com.museai.container.RoomMember
import com.museai.container.SpaceConfig
import com.museai.container.SpaceMessage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun GroupRoomPage(
    room: GroupRoom,
    onAddAccount: () -> Unit,
    warmAccountIds: Set<String>,
    onOpenAccount: (MuseAccount) -> Unit,
    onWakeAccount: (MuseAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var localError by remember { mutableStateOf<String?>(null) }
    var showRoomSettings by remember { mutableStateOf(false) }
    var showAgentGuide by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var draftFieldValue by remember { mutableStateOf(TextFieldValue(room.draft)) }
    val listState = rememberLazyListState()
    val composerFocusRequester = remember { FocusRequester() }

    LaunchedEffect(room.draft) {
        if (draftFieldValue.text != room.draft) {
            draftFieldValue = TextFieldValue(
                text = room.draft,
                selection = TextRange(room.draft.length)
            )
        }
    }

    val mentionQuery = room.activeMentionQuery()
    val mentionSuggestions = remember(room.members, mentionQuery) {
        if (mentionQuery == null) {
            emptyList()
        } else {
            val q = mentionQuery.trim().lowercase()
            room.members.filter { member ->
                q.isEmpty() ||
                    member.account.label.lowercase().contains(q) ||
                    member.mention.contains(q)
            }
        }
    }
    val selectedMembers = room.resolvedSelectedMembers()

    DisposableEffect(room.config.normalizedBaseUrl, room.config.normalizedRoom, room.config.token) {
        if (room.config.isConfigured) {
            room.startPolling()
        }
        onDispose {
            room.stopPolling()
        }
    }

    LaunchedEffect(room.messages.size, room.liveReplies.size) {
        val liveCount = room.liveReplies.values.count { it.generating || it.text.isNotBlank() }
        val last = room.messages.size + liveCount - 1
        if (last >= 0 && room.messages.isNotEmpty()) listState.scrollToItem(last)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(bottom = 78.dp)
    ) {
        Surface(color = MuseColors.SurfaceWhite, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Percakapan grup", style = MaterialTheme.typography.headlineSmall,
                            color = MuseColors.TextPrimary)
                        val title = if (room.config.isLocal) "Riwayat di perangkat" else "Cloudflare Space"
                        Text("$title · ${room.config.normalizedRoom}",
                            style = MaterialTheme.typography.bodySmall, color = MuseColors.TextSecondary,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(onClick = { showRoomSettings = true }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Pengaturan grup")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (room.members.isEmpty()) {
                        TextButton(onClick = onAddAccount) { Text("Tambah akun Muse") }
                    }
                    room.members.forEach { member ->
                        val selected = selectedMembers.any { it.account.id == member.account.id }
                        val activity = room.liveReplies[member.account.id]
                        Surface(
                            onClick = {
                                if (!member.hasSavedCookie) onOpenAccount(member.account)
                                else if (selected) room.removeSelectedMember(member)
                                else room.toggleMember(member.account.id)
                            },
                            shape = CircleShape,
                            color = if (selected) MuseColors.AccentSoft else MuseColors.SurfaceSoft,
                            border = BorderStroke(1.dp, if (selected) MuseColors.Accent else MuseColors.BorderSubtle)
                        ) {
                            Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AccountAvatar(member.account, 22.dp,
                                    showLiveDot = member.account.id in warmAccountIds)
                                Text(
                                    text = when {
                                        activity?.generating == true -> "${member.account.label} · Mengetik…"
                                        !member.hasSavedCookie -> "${member.account.label} · Login"
                                        else -> member.account.label
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MuseColors.AccentText else MuseColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Main content: Setup card OR Live Space messages
        if (!room.config.isConfigured) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                EditorialCard(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = MuseColors.SurfaceWhite,
                    borderColor = MuseColors.BorderSubtle,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Hubungkan Cloudflare Space",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MuseColors.TextPrimary
                        )
                        Text(
                            text = "Semua akun Muse bisa saling baca dan balas di 1 ruang grup bersama melalui Cloudflare Worker gratis (tanpa membebani RAM HP).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MuseColors.TextSecondary
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MuseColors.SurfaceSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Langkah cepat:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MuseColors.TextPrimary
                                )
                                Text(
                                    text = "1. Deploy folder cloudflare-space/ ke Cloudflare Workers (gratis).\n2. Masukkan URL Worker di pengaturan di bawah.\n3. Tekan tombol Undang untuk menyalin instruksi ke tiap akun Muse.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MuseColors.TextSecondary
                                )
                            }
                        }

                        Button(
                            onClick = { room.refreshNow() },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MuseColors.Accent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Hubungkan Ulang Space", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (room.isLoadingMessages && room.messages.isEmpty()) {
                    item(key = "loading_space") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp,
                                color = MuseColors.Accent
                            )
                        }
                    }
                } else if (room.messages.isEmpty()) {
                    item(key = "empty_space") {
                        EditorialCard(
                            shape = RoundedCornerShape(22.dp),
                            containerColor = MuseColors.SurfaceWhite,
                            borderColor = MuseColors.BorderSubtle,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Mulai percakapan",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MuseColors.TextPrimary
                                )
                                Text(
                                    text = "Pilih akun di atas atau ketik @nama. Kirim tanpa pilihan untuk menyapa semua akun yang sudah login.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MuseColors.TextSecondary
                                )

                            }
                        }
                    }
                } else {
                    items(room.messages, key = { it.id }) { msg ->
                        SwipeableReplyMessageItem(
                            message = msg,
                            members = room.members,
                            onSwipeReply = { swipedMsg ->
                                val matchedMember = room.startReplyTo(swipedMsg)
                                if (matchedMember != null) {
                                    onWakeAccount(matchedMember.account)
                                }
                                runCatching { composerFocusRequester.requestFocus() }
                                localError = null
                            },
                            onSwipeTagOnly = { swipedMsg ->
                                val matchedMember = room.tagMemberOnlyFromMessage(swipedMsg)
                                if (matchedMember != null) {
                                    onWakeAccount(matchedMember.account)
                                }
                                runCatching { composerFocusRequester.requestFocus() }
                                localError = null
                            },
                            onDeleteMessage = { targetMsg ->
                                room.deleteMessage(targetMsg)
                            },
                            onResendMessage = { targetMsg ->
                                room.resendMessageToAgents(targetMsg)
                            }
                        )
                    }
                }
                items(room.liveReplies.values.filter { it.generating || it.text.isNotBlank() },
                    key = { "live-${it.member.account.id}" }) { reply ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MuseColors.SurfaceWhite,
                        border = BorderStroke(1.dp, MuseColors.AccentBorder)
                    ) {
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                if (reply.generating) "${reply.member.account.label} · Mengetik…" else reply.member.account.label,
                                color = MuseColors.AccentText,
                                style = MaterialTheme.typography.labelLarge
                            )
                            if (reply.text.isNotBlank()) {
                                Text(reply.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }

        // @ Mention Autocomplete Popup (triggers automatically when typing "@")
        if (mentionSuggestions.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MuseColors.SurfaceWhite,
                border = BorderStroke(1.dp, MuseColors.AccentBorder),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .heightIn(max = 210.dp)
            ) {
                LazyColumn(contentPadding = PaddingValues(vertical = 6.dp)) {
                    items(mentionSuggestions, key = { "suggest_${it.account.id}" }) { member ->
                        val isWarm = member.account.id in warmAccountIds
                        val isSelected = member.account.id in room.selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    room.insertMention(member)
                                    onWakeAccount(member.account)
                                    localError = null
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AccountAvatar(account = member.account, size = 34.dp, showLiveDot = isWarm)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.account.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MuseColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${member.mention}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MuseColors.TextSecondary
                                )
                            }
                            if (isSelected) {
                                Surface(shape = CircleShape, color = MuseColors.AccentSoft) {
                                    Text(
                                        text = "Dipilih",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MuseColors.AccentText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom composer bar
        Surface(
            color = MuseColors.SurfaceWhite,
            border = BorderStroke(1.dp, MuseColors.BorderSubtle),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Swipe-to-reply active banner
                val replyTarget = room.replyingTo
                if (replyTarget != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MuseColors.SurfaceSoft,
                        border = BorderStroke(1.dp, MuseColors.AccentBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(30.dp)
                                    .clip(CircleShape)
                                    .background(MuseColors.Accent)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = "Membalas ${replyTarget.sender}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MuseColors.AccentText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = replyTarget.text.replace('\n', ' ').trim(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MuseColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                onClick = { room.clearReplyTarget() },
                                shape = CircleShape,
                                color = Color.Transparent
                            ) {
                                Box(
                                    modifier = Modifier.size(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Batalkan balasan",
                                        tint = MuseColors.TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Selected Muse account chips (clearly show selected account names)
                if (selectedMembers.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ke:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MuseColors.TextMuted
                        )
                        selectedMembers.forEach { member ->
                            SelectedRecipientChip(
                                member = member,
                                onRemove = { room.removeSelectedMember(member) }
                            )
                        }
                    }
                }

                val activeStatus = room.dispatchStatus
                if (!activeStatus.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MuseColors.AccentSoft,
                        border = BorderStroke(1.dp, MuseColors.AccentBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MuseColors.Accent
                            )
                            Text(
                                text = activeStatus,
                                style = MaterialTheme.typography.labelMedium,
                                color = MuseColors.AccentText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Batal",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MuseColors.StatusDanger,
                                modifier = Modifier
                                    .clickable { room.cancelDispatch() }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                val retryMembers = room.retryMembers
                if (retryMembers.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        retryMembers.forEach { member ->
                            TextButton(
                                onClick = { room.retryAccount(member.account.id) },
                                enabled = room.canRetryNow && member.hasSavedCookie
                            ) {
                                Text("Coba ulang ${member.account.label}", maxLines = 1)
                            }
                        }
                    }
                }

                val shownError = localError ?: room.errorMessage
                if (!shownError.isNullOrBlank()) {
                    Text(
                        text = shownError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MuseColors.StatusDanger
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            if (room.activeMentionQuery() == null) {
                                val sep = if (room.draft.isEmpty() || room.draft.endsWith(" ")) "" else " "
                                room.draft = "${room.draft}$sep@"
                            }
                            localError = null
                        },
                        enabled = room.members.isNotEmpty(),
                        shape = CircleShape,
                        color = MuseColors.AccentSoft,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AlternateEmail,
                                contentDescription = "Pilih akun Muse (@)",
                                tint = MuseColors.Accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draftFieldValue,
                        onValueChange = { value ->
                            draftFieldValue = value
                            room.draft = value.text
                            localError = null
                        },
                        placeholder = {
                            Text(
                                text = "Ketik @ untuk pilih akun, lalu pesan...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MuseColors.TextMuted
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MuseColors.Accent,
                            unfocusedBorderColor = MuseColors.BorderStrong,
                            focusedContainerColor = MuseColors.SurfaceSoft,
                            unfocusedContainerColor = MuseColors.SurfaceSoft,
                            focusedTextColor = MuseColors.TextPrimary,
                            unfocusedTextColor = MuseColors.TextPrimary,
                            cursorColor = MuseColors.Accent
                        ),
                        maxLines = 4,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(composerFocusRequester)
                    )

                    Surface(
                        onClick = {
                            if (room.config.isConfigured) {
                                localError = room.send()
                                runCatching { composerFocusRequester.requestFocus() }
                            } else {
                                room.refreshNow()
                            }
                        },
                        enabled = room.draft.isNotBlank() && !room.isSending,
                        shape = CircleShape,
                        color = if (room.draft.isNotBlank() && !room.isSending) MuseColors.Accent else MuseColors.SurfaceMuted,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (room.isSending) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Kirim pesan ke grup",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (showRoomSettings) {
        SpaceConfigSheet(
            currentConfig = room.config,
            isTesting = room.isTestingConnection || room.isSending,
            statusMessage = room.connectionStatus,
            onDismiss = { showRoomSettings = false },
            onSaveAndTest = { config ->
                room.updateConfig(config) { ok, _ -> if (ok) showRoomSettings = false }
            },
            onCreateNewPrivateRoom = {
                room.createNewPrivateRoom { ok, _ -> if (ok) showRoomSettings = false }
            },
            onRefresh = if (!room.config.isLocal) ({ room.refreshNow() }) else null,
            onAgentGuide = if (!room.config.isLocal && room.config.isConfigured) ({
                showRoomSettings = false
                showAgentGuide = true
            }) else null,
            onClear = if (room.messages.isNotEmpty()) ({
                showRoomSettings = false
                confirmClear = true
            }) else null
        )
    }
    if (showAgentGuide) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val copy: (RoomMember) -> Unit = { member ->
            clipboard.setPrimaryClip(ClipData.newPlainText("Petunjuk Cloudflare Space", room.agentPromptFor(member)))
            Toast.makeText(context, "Petunjuk disalin", Toast.LENGTH_SHORT).show()
        }
        SpaceAgentGuideSheet(
            room = room,
            onDismiss = { showAgentGuide = false },
            onCopyPrompt = copy,
            onCopyAndOpen = { member -> copy(member); showAgentGuide = false; onOpenAccount(member.account) }
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Hapus riwayat grup?") },
            text = { Text("Semua pesan di ruang ${room.config.normalizedRoom} akan dihapus.") },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; room.clearHistory() }) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun SwipeableReplyMessageItem(
    message: SpaceMessage,
    members: List<RoomMember>,
    onSwipeReply: (SpaceMessage) -> Unit,
    onSwipeTagOnly: (SpaceMessage) -> Unit,
    onDeleteMessage: (SpaceMessage) -> Unit,
    onResendMessage: (SpaceMessage) -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val maxDragPx = with(density) { 78.dp.toPx() }
    val triggerPx = with(density) { 48.dp.toPx() }
    val offsetX = remember(message.id) { Animatable(0f) }
    var hapticTriggered by remember(message.id) { mutableStateOf(false) }

    val leftProgress = ((-offsetX.value) / triggerPx).coerceIn(0f, 1f)
    val rightProgress = ((offsetX.value) / triggerPx).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(message.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val current = offsetX.value
                        hapticTriggered = false
                        when {
                            -current >= triggerPx -> onSwipeReply(message)
                            current >= triggerPx -> onSwipeTagOnly(message)
                        }
                        scope.launch {
                            offsetX.animateTo(0f, animationSpec = spring(dampingRatio = 0.78f, stiffness = 500f))
                        }
                    },
                    onDragCancel = {
                        hapticTriggered = false
                        scope.launch {
                            offsetX.animateTo(0f, animationSpec = spring(dampingRatio = 0.78f, stiffness = 500f))
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        val next = (offsetX.value + dragAmount).coerceIn(-maxDragPx, maxDragPx)
                        scope.launch { offsetX.snapTo(next) }
                        val absNext = kotlin.math.abs(next)
                        if (!hapticTriggered && absNext >= triggerPx) {
                            hapticTriggered = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        } else if (hapticTriggered && absNext < triggerPx * 0.7f) {
                            hapticTriggered = false
                        }
                    }
                )
            }
    ) {
        // Right swipe indicator: tag name only (@)
        if (rightProgress > 0.05f) {
            Surface(
                shape = CircleShape,
                color = if (rightProgress >= 1f) MuseColors.Accent else MuseColors.AccentSoft,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(34.dp)
                    .alpha(rightProgress)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AlternateEmail,
                        contentDescription = "Tag nama akun",
                        tint = if (rightProgress >= 1f) Color.White else MuseColors.Accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Left swipe indicator: quote reply
        if (leftProgress > 0.05f) {
            Surface(
                shape = CircleShape,
                color = if (leftProgress >= 1f) MuseColors.Accent else MuseColors.AccentSoft,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .size(34.dp)
                    .alpha(leftProgress)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                        contentDescription = "Balas pesan ini",
                        tint = if (leftProgress >= 1f) Color.White else MuseColors.Accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
        ) {
            SpaceMessageBubble(
                message = message,
                members = members,
                onReplyClick = { onSwipeReply(message) },
                onDeleteClick = { onDeleteMessage(message) },
                onResendClick = if (message.role != "agent") ({ onResendMessage(message) }) else null
            )
        }
    }
}

@Composable
private fun SpaceMessageBubble(
    message: SpaceMessage,
    members: List<RoomMember>,
    onReplyClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onResendClick: (() -> Unit)? = null
) {
    var menuExpanded by remember(message.id) { mutableStateOf(false) }
    val isUser = message.role != "agent"
    val matchedAccount = remember(members, message.sender) {
        members.firstOrNull {
            it.account.label.equals(message.sender, ignoreCase = true) ||
                it.mention.equals(message.sender, ignoreCase = true)
        }?.account
    }
    val timeText = remember(message.createdAt) {
        if (message.createdAt > 0L) {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.createdAt))
        } else {
            ""
        }
    }

    if (isUser) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MuseColors.Accent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message.sender,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (timeText.isNotEmpty()) {
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .clickable { menuExpanded = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Aksi pesan",
                                    tint = Color.White.copy(alpha = 0.88f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            MessageActionDropdown(
                                expanded = menuExpanded,
                                onDismiss = { menuExpanded = false },
                                onReply = {
                                    menuExpanded = false
                                    onReplyClick()
                                },
                                onResend = onResendClick?.let { resend ->
                                    {
                                        menuExpanded = false
                                        resend()
                                    }
                                },
                                onDelete = {
                                    menuExpanded = false
                                    onDeleteClick()
                                }
                            )
                        }
                    }
                }
                SelectionContainer {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
            }
        }
    } else {
        EditorialCard(
            shape = RoundedCornerShape(18.dp),
            containerColor = MuseColors.SurfaceWhite,
            borderColor = MuseColors.BorderSubtle,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (matchedAccount != null) {
                        AccountAvatar(account = matchedAccount, size = 28.dp)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(MuseColors.AccentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = message.sender.take(1).uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MuseColors.AccentText
                            )
                        }
                    }
                    Text(
                        text = message.sender,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MuseColors.TextPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (timeText.isNotEmpty()) {
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                color = MuseColors.TextMuted
                            )
                        }
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .clickable { menuExpanded = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Aksi pesan",
                                    tint = MuseColors.TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            MessageActionDropdown(
                                expanded = menuExpanded,
                                onDismiss = { menuExpanded = false },
                                onReply = {
                                    menuExpanded = false
                                    onReplyClick()
                                },
                                onResend = onResendClick?.let { resend ->
                                    {
                                        menuExpanded = false
                                        resend()
                                    }
                                },
                                onDelete = {
                                    menuExpanded = false
                                    onDeleteClick()
                                }
                            )
                        }
                    }
                }
                SelectionContainer {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MuseColors.TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageActionDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onReply: () -> Unit,
    onResend: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = MuseColors.SurfaceWhite
    ) {
        DropdownMenuItem(
            text = { Text("Balas", color = MuseColors.TextPrimary) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                    contentDescription = null,
                    tint = MuseColors.Accent,
                    modifier = Modifier.size(18.dp)
                )
            },
            onClick = onReply
        )
        if (onResend != null) {
            DropdownMenuItem(
                text = { Text("Kirim ulang ke Muse", color = MuseColors.TextPrimary) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = null,
                        tint = MuseColors.Accent,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = onResend
            )
        }
        DropdownMenuItem(
            text = { Text("Hapus", color = MuseColors.StatusDanger) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MuseColors.StatusDanger,
                    modifier = Modifier.size(18.dp)
                )
            },
            onClick = onDelete
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpaceConfigSheet(
    currentConfig: SpaceConfig,
    isTesting: Boolean,
    statusMessage: String?,
    onDismiss: () -> Unit,
    onSaveAndTest: (SpaceConfig) -> Unit,
    onCreateNewPrivateRoom: () -> Unit,
    onRefresh: (() -> Unit)?,
    onAgentGuide: (() -> Unit)?,
    onClear: (() -> Unit)?
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var url by remember(currentConfig) { mutableStateOf(currentConfig.baseUrl) }
    var roomName by remember(currentConfig) { mutableStateOf(currentConfig.roomName) }
    var token by remember(currentConfig) { mutableStateOf(currentConfig.token) }
    var displayName by remember(currentConfig) { mutableStateOf(currentConfig.displayName) }
    var peerReplies by remember(currentConfig) { mutableStateOf(currentConfig.peerReplies) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MuseColors.SurfaceWhite,
        contentColor = MuseColors.TextPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Pengaturan grup",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MuseColors.TextPrimary
                )
                Text(
                    text = "Masukkan nama ruang untuk kembali ke riwayatnya. Kosongkan URL Worker untuk menyimpan pesan di perangkat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MuseColors.TextSecondary
                )
            }

            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                singleLine = true,
                label = { Text("URL Cloudflare Worker") },
                placeholder = { Text("https://muse-space.nama.workers.dev", color = MuseColors.TextMuted) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = roomName,
                    onValueChange = { if (it.length <= 32) roomName = it },
                    singleLine = true,
                    label = { Text("Room") },
                    placeholder = { Text("main") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 24) displayName = it },
                    singleLine = true,
                    label = { Text("Nama Anda") },
                    placeholder = { Text("Anda") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                singleLine = true,
                label = { Text("Token Worker (opsional)") },
                visualTransformation = PasswordVisualTransformation(),
                placeholder = { Text("Sesuai SPACE_TOKEN di Worker", color = MuseColors.TextMuted) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Percakapan antar-Muse", style = MaterialTheme.typography.titleSmall)
                    Text("Izinkan satu putaran balasan antar-akun per pesan Anda.",
                        style = MaterialTheme.typography.bodySmall, color = MuseColors.TextSecondary)
                }
                Switch(checked = peerReplies, onCheckedChange = { peerReplies = it })
            }
            if (onRefresh != null || onClear != null) {
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    onRefresh?.let { TextButton(onClick = it) { Text("Muat ulang") } }
                    onAgentGuide?.let { TextButton(onClick = it) { Text("Panduan Worker") } }
                    onClear?.let { TextButton(onClick = it) { Text("Hapus riwayat") } }
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MuseColors.TextSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { if (!isTesting) onCreateNewPrivateRoom() },
                    shape = CircleShape,
                    color = MuseColors.SurfaceSoft,
                    border = BorderStroke(1.dp, MuseColors.BorderSubtle),
                    modifier = Modifier.height(48.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Room Baru",
                            style = MaterialTheme.typography.labelLarge,
                            color = MuseColors.TextPrimary
                        )
                    }
                }
                Button(
                    onClick = {
                        onSaveAndTest(
                            SpaceConfig(
                                baseUrl = url,
                                roomName = roomName,
                                token = token,
                                displayName = displayName,
                                peerReplies = peerReplies
                            )
                        )
                    },
                    enabled = !isTesting && SpaceConfig(baseUrl = url).isConfigured,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MuseColors.Accent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(
                        text = if (isTesting) "Menguji Koneksi..." else "Simpan & Uji",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpaceAgentGuideSheet(
    room: GroupRoom,
    onDismiss: () -> Unit,
    onCopyPrompt: (RoomMember) -> Unit,
    onCopyAndOpen: (RoomMember) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MuseColors.SurfaceWhite,
        contentColor = MuseColors.TextPrimary,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Undang Akun Muse ke Space",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MuseColors.TextPrimary
                )
                Text(
                    text = "Salin instruksi lalu tempel sekali ke chat akun muse.ai agar agent mulai membaca & membalas di #${room.config.normalizedRoom}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MuseColors.TextSecondary
                )
            }

            if (room.members.isEmpty()) {
                Text(
                    text = "Belum ada akun Muse. Tambahkan akun dari tab Akun terlebih dahulu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MuseColors.TextSecondary
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(room.members, key = { it.account.id }) { member ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MuseColors.SurfaceSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AccountAvatar(account = member.account, size = 36.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.account.label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MuseColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${member.mention}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MuseColors.TextSecondary
                                    )
                                }
                                Surface(
                                    onClick = { onCopyPrompt(member) },
                                    shape = CircleShape,
                                    color = MuseColors.SurfaceWhite,
                                    border = BorderStroke(1.dp, MuseColors.BorderSubtle)
                                ) {
                                    Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Salin instruksi ${member.account.label}",
                                            tint = MuseColors.TextPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { onCopyAndOpen(member) },
                                    shape = CircleShape,
                                    color = MuseColors.Accent
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Buka",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedRecipientChip(
    member: RoomMember,
    onRemove: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MuseColors.AccentSoft,
        border = BorderStroke(1.dp, MuseColors.AccentBorder)
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onRemove)
                .padding(start = 5.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AccountAvatar(account = member.account, size = 20.dp)
            Text(
                text = member.account.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MuseColors.AccentText,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Hapus ${member.account.label}",
                tint = MuseColors.AccentText,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}
