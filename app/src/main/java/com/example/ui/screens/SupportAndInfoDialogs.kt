package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.audio.SoundEffectsManager
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.flow.Flow

@Composable
fun NotificationsModalDialog(
    notifications: List<AppNotification>,
    isBusy: Boolean = false,
    onMarkRead: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        HoloGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .heightIn(max = 560.dp),
            accentColor = ElectricCyan,
            secondaryAccent = NeonViolet
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = ElectricCyan)
                    Text("NOTIFICATION CENTER", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (notifications.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                SoundEffectsManager.playClick()
                                confirmClear = true
                            },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("clear_all_notifications_button")
                        ) {
                            Text("CLEAR ALL", color = ErrorRed, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    IconButton(
                        onClick = {
                            SoundEffectsManager.playClick()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("close_notifications_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close notifications", tint = MutedSlate)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No arena alerts yet.", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(notifications, key = { it.id }) { item ->
                        val accent = if (!item.read) ElectricCyan else ElevatedNavy
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    SoundEffectsManager.playClick()
                                    if (!item.read && item.id.isNotBlank()) onMarkRead(item.id)
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = MidnightNavy.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, accent.copy(alpha = if (!item.read) 0.7f else 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (!item.read) ElectricCyan else SoftWhite,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusChip(
                                        label = if (!item.read) "NEW" else item.category,
                                        color = if (!item.read) SuccessGreen else MutedSlate
                                    )
                                }
                                Text(item.body, style = MaterialTheme.typography.bodySmall, color = SoftWhite.copy(alpha = 0.88f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = MidnightNavy,
            title = { Text("Clear All Notifications?", color = ErrorRed) },
            text = { Text("This will permanently remove all notifications from your inbox.", color = SoftWhite) },
            confirmButton = {
                Button(
                    onClick = {
                        SoundEffectsManager.playSuccess()
                        confirmClear = false
                        onClearAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = SoftWhite)
                ) { Text("CLEAR ALL") }
            },
            dismissButton = {
                TextButton(onClick = {
                    SoundEffectsManager.playClick()
                    confirmClear = false
                }) { Text("CANCEL", color = MutedSlate) }
            }
        )
    }
}

@Composable
fun SupportTicketCreatorDialog(
    isBusy: Boolean,
    onSubmitTicket: (
        category: String,
        title: String,
        description: String,
        screenshotUri: String,
        relatedTournamentId: String,
        relatedTransactionId: String,
        onSuccess: (String) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val categories = remember {
        listOf(
            "Login/Account issues",
            "Payment problems",
            "F Coin deposit pending/missing",
            "Withdrawal issues",
            "Tournament join issues",
            "Room ID/Password issues",
            "Reward/F Coin issues",
            "Bug or crash report",
            "Other issues"
        )
    }
    var selectedCategory by remember { mutableStateOf(categories[1]) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var relatedTourId by remember { mutableStateOf("") }
    var relatedTxId by remember { mutableStateOf("") }
    var screenshotUri by remember { mutableStateOf("") }
    var createdTicketCode by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) screenshotUri = uri.toString()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        HoloGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .heightIn(max = 640.dp),
            accentColor = ElectricCyan,
            secondaryAccent = NeonViolet
        ) {
            if (createdTicketCode != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(48.dp))
                    Text("TICKET REGISTERED", style = MaterialTheme.typography.titleLarge, color = SoftWhite)
                    Text(createdTicketCode ?: "", style = MaterialTheme.typography.headlineMedium, color = ElectricCyan)
                    Text(
                        "Our support team will review your report and reply directly inside your ticket thread.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                    CyberNeonButton(
                        text = "DONE",
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "ticket_created_done_button"
                    )
                }
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("REPORT A PROBLEM", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                        IconButton(onClick = {
                            SoundEffectsManager.playClick()
                            onDismiss()
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = MutedSlate)
                        }
                    }

                    Text("Category", style = MaterialTheme.typography.labelMedium, color = SoftWhite)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    SoundEffectsManager.playClick()
                                    selectedCategory = cat
                                },
                                label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Subject / Short Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ticket_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Describe the issue in detail") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ticket_description_input")
                    )
                    OutlinedTextField(
                        value = relatedTourId,
                        onValueChange = { relatedTourId = it },
                        label = { Text("Tournament ID / Match (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = relatedTxId,
                        onValueChange = { relatedTxId = it },
                        label = { Text("Transaction ID / Ref (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    CyberOutlinedButton(
                        text = if (screenshotUri.isBlank()) "ATTACH SCREENSHOT (OPTIONAL)" else "CHANGE SCREENSHOT",
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "ticket_screenshot_button"
                    )
                    if (screenshotUri.isNotBlank()) {
                        AsyncImage(
                            model = screenshotUri,
                            contentDescription = "Support screenshot preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }

                    CyberNeonButton(
                        text = "SUBMIT SUPPORT TICKET",
                        onClick = {
                            onSubmitTicket(
                                selectedCategory,
                                title,
                                description,
                                screenshotUri,
                                relatedTourId,
                                relatedTxId
                            ) { code -> createdTicketCode = code }
                        },
                        enabled = !isBusy && title.trim().length >= 3 && description.trim().length >= 5,
                        loading = isBusy,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "submit_support_ticket_button"
                    )
                }
            }
        }
    }
}

@Composable
fun SupportTicketChatDialog(
    ticket: SupportTicket,
    messagesFlow: Flow<List<SupportMessage>>,
    senderName: String,
    isBusy: Boolean,
    onSendReply: (String, () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var replyText by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        HoloGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .heightIn(max = 600.dp),
            accentColor = ElectricCyan,
            secondaryAccent = NeonViolet
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(ticket.ticketCode, style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    Text(ticket.title, style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                }
                StatusChip(
                    label = ticket.status.replace('_', ' '),
                    color = when (ticket.status) {
                        "RESOLVED", "CLOSED" -> SuccessGreen
                        "WAITING_FOR_USER" -> PremiumGold
                        else -> ElectricCyan
                    }
                )
                IconButton(onClick = {
                    SoundEffectsManager.playClick()
                    onDismiss()
                }) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = MutedSlate)
                }
            }
            Text("${ticket.category} • ${ticket.description}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(min = 160.dp, max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Text(
                            "Ticket queued. Send a message or wait for an Admin response.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    val isAdmin = msg.senderRole == "ADMIN"
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isAdmin) NeonViolet.copy(alpha = 0.18f) else ElevatedNavy,
                        border = BorderStroke(1.dp, if (isAdmin) NeonViolet.copy(alpha = 0.55f) else ElectricCyan.copy(alpha = 0.25f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isAdmin) "SK ADMIN SUPPORT" else senderName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isAdmin) PremiumGold else ElectricCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(msg.senderRole, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(msg.message, style = MaterialTheme.typography.bodySmall, color = SoftWhite)
                        }
                    }
                }
            }

            if (ticket.status != "CLOSED") {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = { Text("Write a reply...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ticket_reply_input")
                    )
                    IconButton(
                        onClick = {
                            val trimmed = replyText.trim()
                            if (trimmed.isNotBlank()) {
                                SoundEffectsManager.playSuccess()
                                onSendReply(trimmed) { replyText = "" }
                            } else {
                                SoundEffectsManager.playError()
                            }
                        },
                        enabled = !isBusy && replyText.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElectricCyan.copy(alpha = 0.2f))
                            .testTag("ticket_send_reply_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send reply", tint = ElectricCyan)
                    }
                }
            }
        }
    }
}

@Composable
fun InfoPolicyDialog(
    title: String,
    sections: List<Pair<String, String>>,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        HoloGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .heightIn(max = 600.dp),
            accentColor = ElectricCyan,
            secondaryAccent = NeonViolet
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = MutedSlate)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                sections.forEach { (heading, body) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(heading, style = MaterialTheme.typography.titleSmall, color = SoftWhite, fontWeight = FontWeight.Bold)
                        Text(body, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            CyberNeonButton(
                text = "CLOSE",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                testTag = "close_info_dialog_button"
            )
        }
    }
}
