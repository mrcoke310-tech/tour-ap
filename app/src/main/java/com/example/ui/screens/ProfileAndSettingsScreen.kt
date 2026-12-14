package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.flow.Flow

@Composable
fun ProfileAndSettingsScreen(
    user: UserProfile?,
    appSettings: AppSettings,
    referrals: List<ReferralRecord>,
    supportTickets: List<SupportTicket>,
    localPrefs: LocalAppPreferences,
    isAdminUser: Boolean,
    isBusy: Boolean,
    observeTicketMessages: (ticketId: String, ownerId: String) -> Flow<List<SupportMessage>>,
    onUpdateProfile: (username: String, fullName: String, phone: String, ffUid: String, ffIgn: String, avatarUri: String) -> Unit,
    onApplyReferralCode: (String) -> Unit,
    onClaimReferrerBonus: (ReferralRecord) -> Unit,
    onSubmitSupportTicket: (
        category: String,
        title: String,
        description: String,
        screenshotUri: String,
        relatedTournamentId: String,
        relatedTransactionId: String,
        onSuccess: (String) -> Unit
    ) -> Unit,
    onReplySupportTicket: (SupportTicket, String, String, () -> Unit) -> Unit,
    onSetSoundEffects: (Boolean) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetMatchReminders: (Boolean) -> Unit,
    onSetPromoAlerts: (Boolean) -> Unit,
    onSetLowMotionMode: (Boolean) -> Unit,
    onOpenRecentActivities: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onLogout: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var showEditDialog by remember { mutableStateOf(false) }
    var showTicketCreator by remember { mutableStateOf(false) }
    var activeTicketChat by remember { mutableStateOf<SupportTicket?>(null) }
    var activeInfoDialog by remember { mutableStateOf<String?>(null) }
    var referralInput by remember { mutableStateOf("") }
    var copiedFeedback by remember { mutableStateOf(false) }
    var copiedPlayerId by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null && user != null) {
            onUpdateProfile(
                user.username,
                user.fullName,
                user.phone,
                user.freeFireUid,
                user.freeFireIgn,
                uri.toString()
            )
        }
    }

    val invitedFriends = remember(referrals, user?.userId) {
        referrals.filter { it.referrerUid == user?.userId }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Hero Card
        item {
            HoloGlassCard(accentColor = ElectricCyan, secondaryAccent = NeonViolet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(ElevatedNavy)
                            .border(2.dp, ElectricCyan, CircleShape)
                            .clickable {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            .testTag("change_avatar_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!user?.avatarUri.isNullOrBlank()) {
                            AsyncImage(
                                model = user?.avatarUri,
                                contentDescription = "Player avatar",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Filled.Person, contentDescription = "Player avatar", tint = ElectricCyan, modifier = Modifier.size(36.dp))
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = user?.username ?: "Player",
                                style = MaterialTheme.typography.titleLarge,
                                color = SoftWhite
                            )
                            if (user?.hasValidVip() == true) {
                                StatusChip(label = "VIP", color = PremiumGold)
                            }
                        }
                        Text(
                            text = user?.email ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                        Text(
                            text = if (user?.freeFireUid.isNullOrBlank()) "Tap Edit to link Free Fire UID & IGN"
                            else "FF UID: ${user?.freeFireUid} • IGN: ${user?.freeFireIgn}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                val totalPkr = (user?.novaCoins ?: 0L) + (user?.winningBalance ?: 0L)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatCell("WINS", "${user?.totalWins ?: 0}", SuccessGreen)
                    StatCell("KILLS", "${user?.totalKills ?: 0}", ErrorRed)
                    StatCell("POINTS", "${user?.totalPoints ?: 0}", ElectricCyan)
                    StatCell("PKR", "PKR $totalPkr", PremiumGold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "1 F Coin = 1 PKR • Lifetime Won: PKR ${user?.totalWinnings ?: 0}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CyberOutlinedButton(
                        text = "EDIT PROFILE",
                        onClick = { showEditDialog = true },
                        modifier = Modifier.weight(1f),
                        testTag = "edit_profile_button"
                    )
                    CyberNeonButton(
                        text = "REPORT ISSUE",
                        onClick = { showTicketCreator = true },
                        modifier = Modifier.weight(1f),
                        testTag = "open_report_problem_button",
                        primaryColor = NeonViolet,
                        secondaryColor = PlasmaBlue
                    )
                }
            }
        }

        // Official Admin Warning Banner (if warned)
        if (!user?.lastWarningMessage.isNullOrBlank()) {
            item {
                HoloGlassCard(accentColor = ErrorRed, secondaryAccent = PremiumGold) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = "Admin warning", tint = ErrorRed)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ADMIN WARNING (${user?.warningCount ?: 1})",
                                style = MaterialTheme.typography.labelLarge,
                                color = ErrorRed
                            )
                            Text(
                                text = user?.lastWarningMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftWhite
                            )
                        }
                    }
                }
            }
        }

        // Winner Titles & Trophies Section (awarded by Admin when deciding tournament winners)
        item {
            val titles = user?.winnerTitles.orEmpty()
            val latest = user?.latestWinnerTitle.orEmpty()
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = NeonViolet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = "Winner Titles", tint = PremiumGold)
                        Text("WINNER TITLES & TROPHIES", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                    }
                    StatusChip(label = "${titles.size}", color = PremiumGold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (titles.isEmpty() && latest.isBlank()) {
                    Text(
                        text = "No tournament winner titles yet. Win Admin tournaments to earn official Champion Titles on your profile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                } else {
                    if (latest.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PremiumGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, PremiumGold.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = PremiumGold)
                                Column {
                                    Text("LATEST CHAMPION TITLE", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                                    Text(latest, style = MaterialTheme.typography.titleSmall, color = PremiumGold, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (titles.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            titles.forEach { title ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                    Text(title, style = MaterialTheme.typography.bodyMedium, color = SoftWhite)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Unique Player ID & Recent Activities Entry
        item {
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
                Text("PLAYER ID & RECENT ACTIVITIES", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Share your unique Player ID with Admin to receive your VIP Pass badge.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MidnightNavy,
                    border = BorderStroke(1.dp, PremiumGold.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("YOUR UNIQUE PLAYER ID", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            Text(
                                text = user?.playerIdCode?.ifBlank { "Generating..." } ?: "—",
                                style = MaterialTheme.typography.titleLarge,
                                color = PremiumGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = {
                                val pid = user?.playerIdCode.orEmpty()
                                if (pid.isNotBlank()) {
                                    clipboard.setText(AnnotatedString(pid))
                                    copiedPlayerId = true
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("copy_player_id_button")
                        ) {
                            Icon(
                                imageVector = if (copiedPlayerId) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = "Copy Player ID",
                                tint = if (copiedPlayerId) SuccessGreen else PremiumGold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                CyberOutlinedButton(
                    text = "VIEW RECENT ACTIVITIES",
                    onClick = onOpenRecentActivities,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "open_recent_activities_button",
                    accentColor = ElectricCyan
                )
            }
        }

        // Strict Verified Admin Command Center Entry
        if (isAdminUser) {
            item {
                HoloGlassCard(
                    accentColor = PremiumGold,
                    secondaryAccent = ErrorRed,
                    onClick = onOpenAdminPanel,
                    modifier = Modifier.testTag("admin_command_center_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = PremiumGold, modifier = Modifier.size(34.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ADMIN COMMAND CENTER", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                            Text(
                                "Manage tournaments, deposits, payouts, JazzCash, tickets & users",
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftWhite
                            )
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = PremiumGold)
                    }
                }
            }
        }

        // Referral System Card
        item {
            HoloGlassCard(accentColor = ElectricCyan, secondaryAccent = SuccessGreen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("REFERRAL PROGRAM", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                        Text(
                            "Invite friends & earn 5 Diamonds (1-time random code per account)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                    DiamondBadge(amount = 5L, label = "DM")
                }

                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MidnightNavy,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("YOUR REFERRAL CODE", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            Text(
                                text = user?.referralCode ?: "—",
                                style = MaterialTheme.typography.titleLarge,
                                color = ElectricCyan
                            )
                        }
                        IconButton(
                            onClick = {
                                val code = user?.referralCode.orEmpty()
                                if (code.isNotBlank()) {
                                    clipboard.setText(AnnotatedString(code))
                                    copiedFeedback = true
                                }
                            },
                            modifier = Modifier.testTag("copy_referral_code_button")
                        ) {
                            Icon(
                                imageVector = if (copiedFeedback) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = "Copy referral code",
                                tint = if (copiedFeedback) SuccessGreen else ElectricCyan
                            )
                        }
                    }
                }

                if (user != null && user.referredBy.isBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = referralInput,
                            onValueChange = { referralInput = it.uppercase() },
                            label = { Text("Enter Friend's Code") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("apply_referral_input")
                        )
                        CyberNeonButton(
                            text = "APPLY",
                            onClick = { onApplyReferralCode(referralInput) },
                            enabled = !isBusy && referralInput.trim().length >= 4,
                            loading = isBusy,
                            modifier = Modifier.width(108.dp),
                            testTag = "apply_referral_button"
                        )
                    }
                } else if (!user?.referredBy.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Referral already claimed on this account.", style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                }

                if (invitedFriends.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("INVITED PLAYERS (${invitedFriends.size})", style = MaterialTheme.typography.labelMedium, color = SoftWhite)
                    Spacer(modifier = Modifier.height(6.dp))
                    invitedFriends.forEach { rec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Player ${rec.userId.take(8)} • +${rec.bonusAwarded} DM",
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftWhite
                            )
                            if (!rec.referrerCredited) {
                                TextButton(
                                    onClick = { onClaimReferrerBonus(rec) },
                                    modifier = Modifier.testTag("claim_referrer_bonus_button")
                                ) {
                                    Text("CLAIM +${rec.bonusAwarded}", color = PremiumGold, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                StatusChip(label = "CREDITED", color = SuccessGreen)
                            }
                        }
                    }
                }
            }
        }

        // Support Tickets History Card
        item {
            HoloGlassCard(accentColor = NeonViolet, secondaryAccent = ElectricCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SUPPORT CENTER (${supportTickets.size})", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                    TextButton(
                        onClick = { showTicketCreator = true },
                        modifier = Modifier.testTag("new_ticket_text_button")
                    ) {
                        Text("+ New Ticket", color = ElectricCyan)
                    }
                }
                if (supportTickets.isEmpty()) {
                    Text(
                        "Need help with deposits, rooms, or account issues? Submit a ticket anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        supportTickets.forEach { ticket ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeTicketChat = ticket },
                                shape = RoundedCornerShape(12.dp),
                                color = MidnightNavy,
                                border = BorderStroke(1.dp, ElevatedNavy)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${ticket.ticketCode} • ${ticket.category}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                        Text(ticket.title, style = MaterialTheme.typography.bodyMedium, color = SoftWhite)
                                    }
                                    StatusChip(
                                        label = ticket.status.replace('_', ' '),
                                        color = when (ticket.status) {
                                            "RESOLVED", "CLOSED" -> SuccessGreen
                                            "WAITING_FOR_USER" -> PremiumGold
                                            else -> ElectricCyan
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Settings & Legal Section
        item {
            HoloGlassCard(accentColor = PlasmaBlue, secondaryAccent = ElectricCyan) {
                Text("ARENA SETTINGS & PREFERENCES", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                Spacer(modifier = Modifier.height(6.dp))
                PreferenceToggleRow("Sound Effects", localPrefs.soundEffectsEnabled, onSetSoundEffects)
                PreferenceToggleRow("Haptic Feedback", localPrefs.hapticsEnabled, onSetHaptics)
                PreferenceToggleRow("Match Room Reminders", localPrefs.matchRemindersEnabled, onSetMatchReminders)
                PreferenceToggleRow("Promotions & Event Alerts", localPrefs.promoAlertsEnabled, onSetPromoAlerts)
                PreferenceToggleRow("Low-Motion / Battery Mode", localPrefs.lowMotionMode, onSetLowMotionMode)

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ElevatedNavy)

                SettingsActionRow(Icons.Filled.SportsEsports, "How to Play", "how_to_play_row") {
                    activeInfoDialog = "HOW_TO_PLAY"
                }
                SettingsActionRow(Icons.Filled.PrivacyTip, "Privacy Policy", "privacy_policy_row") {
                    activeInfoDialog = "PRIVACY"
                }
                SettingsActionRow(Icons.Filled.Gavel, "Terms & Conditions", "terms_row") {
                    activeInfoDialog = "TERMS"
                }
                SettingsActionRow(Icons.Filled.Info, "About Us / About SK Tournaments", "about_us_row") {
                    activeInfoDialog = "ABOUT"
                }
                SettingsActionRow(Icons.Filled.SupportAgent, "Contact Support (${appSettings.supportEmail})", "contact_support_row") {
                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${appSettings.supportEmail}"))
                    runCatching { context.startActivity(intent) }.onFailure { showTicketCreator = true }
                }
            }
        }

        // Logout Button
        item {
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("logout_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("SIGN OUT OF SK ARENA", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showEditDialog && user != null) {
        EditProfileDialog(
            user = user,
            isBusy = isBusy,
            onSave = { username, fullName, phone, ffUid, ffIgn ->
                onUpdateProfile(username, fullName, phone, ffUid, ffIgn, user.avatarUri)
                showEditDialog = false
            },
            onDismiss = { showEditDialog = false }
        )
    }

    if (showTicketCreator) {
        SupportTicketCreatorDialog(
            isBusy = isBusy,
            onSubmitTicket = onSubmitSupportTicket,
            onDismiss = { showTicketCreator = false }
        )
    }

    activeTicketChat?.let { ticket ->
        SupportTicketChatDialog(
            ticket = ticket,
            messagesFlow = observeTicketMessages(ticket.id, ticket.userId),
            senderName = user?.username ?: "Player",
            isBusy = isBusy,
            onSendReply = { msg, clear ->
                onReplySupportTicket(ticket, user?.username ?: "Player", msg, clear)
            },
            onDismiss = { activeTicketChat = null }
        )
    }

    when (activeInfoDialog) {
        "HOW_TO_PLAY" -> InfoPolicyDialog(
            title = "HOW TO PLAY — SK ARENA",
            sections = listOf(
                "1. Link Your Free Fire Identity" to "Open Edit Profile and enter your exact Free Fire UID and In-Game Name (IGN) before joining matches.",
                "2. Earn F Coins & Add Diamonds" to "Redeem coupon codes, invite friends with single-use referral codes (+5 Diamonds), or submit JazzCash Diamond requests with receipt proof inside Wallet.",
                "3. Join Admin Matches" to "Pick Solo, Duo, or Squad matches published by Admin. Registration fees are processed atomically and VIP Pass holders receive fee discounts.",
                "4. Unlock Room ID & Password" to "Registered players unlock the protected Room Credentials card inside the match briefing before match start.",
                "5. Win & Withdraw" to "Verified match placements award Winning Balance, which you can withdraw via JazzCash, EasyPaisa, or Bank Transfer."
            ),
            onDismiss = { activeInfoDialog = null }
        )
        "PRIVACY" -> InfoPolicyDialog(
            title = "PRIVACY POLICY",
            sections = listOf(
                "Data We Collect" to "SK Tournaments collects your Google Sign-In display name, email, unique Player ID, Free Fire UID/IGN, payment reference details submitted for deposits or withdrawals, and screenshots attached via the Android Photo Picker.",
                "Security & Access Control" to "Your private wallet ledger, deposits, withdrawals, and support tickets are isolated by verified user authentication and strict Firestore security rules. Only authorized SK Tournaments administration (${AuthHelper.AUTHORIZED_ADMIN_EMAIL}) can review deposits, payouts, and VIP grants.",
                "No Broad Storage Access" to "We use the privacy-preserving Android Photo Picker so the app never accesses unrelated device photos or media folders.",
                "Contact" to "For privacy requests or account inquiries, contact ${appSettings.supportEmail}."
            ),
            onDismiss = { activeInfoDialog = null }
        )
        "TERMS" -> InfoPolicyDialog(
            title = "TERMS & CONDITIONS",
            sections = listOf(
                "Fair Play & Anti-Cheat" to "Hacks, emulators (unless specified), teaming in Solo lobbies, or modified game clients result in immediate disqualification and account suspension without refund.",
                "Deposits & Withdrawals" to "All JazzCash Diamond deposits require a valid Transaction ID and receipt image and are verified manually. Submitting forged receipts results in permanent account ban.",
                "Match Credentials" to "Sharing tournament Room ID and Password with unregistered players is strictly prohibited."
            ),
            onDismiss = { activeInfoDialog = null }
        )
        "ABOUT" -> InfoPolicyDialog(
            title = "ABOUT ${appSettings.appName}",
            sections = listOf(
                "SK TOURNAMENTS" to "A competitive Free Fire esports arena built for Solo, Duo, and Squad players. Powered by Silver F Coin rewards, protected match rooms, transparent leaderboards, and verified payouts.",
                "VIP Membership" to "VIP Pass badges cannot be purchased directly and are granted exclusively by Admin using your unique Player ID.",
                "Official Support" to "Need assistance? Reach us via Report Issue or email ${appSettings.supportEmail}."
            ),
            onDismiss = { activeInfoDialog = null }
        )
    }
}

@Composable
fun RecentActivitiesScreen(
    transactions: List<WalletTransaction>,
    coinLedger: List<CoinLedgerEntry>,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("recent_activities_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Profile", tint = ElectricCyan)
                }
                Column {
                    Text("RECENT ACTIVITIES", style = MaterialTheme.typography.titleLarge, color = SoftWhite)
                    Text("Wallet Transactions & F Coin Ledger", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                }
            }
        }

        if (transactions.isEmpty() && coinLedger.isEmpty()) {
            item {
                EmptyStateCard("No recent activities recorded yet. Join matches, redeem coupons, or request Diamonds to see activity here.")
            }
        }

        if (transactions.isNotEmpty()) {
            item { SectionHeaderRow(title = "TRANSACTION ACTIVITIES") }
            items(transactions, key = { it.id }) { tx ->
                HoloGlassCard(accentColor = statusColorFor(tx.status)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.description, style = MaterialTheme.typography.bodyMedium, color = SoftWhite)
                            Text("${tx.txCode} • ${tx.txType}", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            Text("Bal: ${tx.previousBalance} → ${tx.newBalance}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            val curr = if (tx.currency == "NOVA_COIN") "F COIN" else tx.currency.replace('_', ' ')
                            Text("${tx.amount} $curr", style = MaterialTheme.typography.labelLarge, color = PremiumGold)
                            StatusChip(label = tx.status, color = statusColorFor(tx.status))
                        }
                    }
                }
            }
        }

        if (coinLedger.isNotEmpty()) {
            item { SectionHeaderRow(title = "F COIN ACTIVITIES") }
            items(coinLedger, key = { it.id }) { entry ->
                HoloGlassCard(accentColor = SilverMid) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.description, style = MaterialTheme.typography.bodySmall, color = SoftWhite)
                            Text("Balance after: ${entry.balanceAfter} F COINS", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                        }
                        Text(
                            text = if (entry.delta >= 0) "+${entry.delta}" else "${entry.delta}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (entry.delta >= 0) SuccessGreen else ErrorRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
    }
}

@Composable
private fun PreferenceToggleRow(title: String, checked: Boolean, onChanged: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onChanged(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = SoftWhite)
        Switch(checked = checked, onCheckedChange = onChanged)
    }
}

@Composable
private fun SettingsActionRow(icon: ImageVector, title: String, testTag: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium, color = SoftWhite, modifier = Modifier.weight(1f))
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MutedSlate)
    }
}

@Composable
private fun EditProfileDialog(
    user: UserProfile,
    isBusy: Boolean,
    onSave: (String, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var username by remember { mutableStateOf(user.username) }
    var fullName by remember { mutableStateOf(user.fullName) }
    var phone by remember { mutableStateOf(user.phone) }
    var ffUid by remember { mutableStateOf(user.freeFireUid) }
    var ffIgn by remember { mutableStateOf(user.freeFireIgn) }

    Dialog(onDismissRequest = onDismiss) {
        HoloGlassCard(accentColor = ElectricCyan, secondaryAccent = NeonViolet) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("EDIT ARENA PROFILE", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true)
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone / JazzCash") }, singleLine = true)
                OutlinedTextField(value = ffUid, onValueChange = { ffUid = it }, label = { Text("Free Fire UID") }, singleLine = true)
                OutlinedTextField(value = ffIgn, onValueChange = { ffIgn = it }, label = { Text("Free Fire IGN") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CyberOutlinedButton(text = "CANCEL", onClick = onDismiss, modifier = Modifier.weight(1f))
                    CyberNeonButton(
                        text = "SAVE",
                        onClick = { onSave(username, fullName, phone, ffUid, ffIgn) },
                        enabled = !isBusy && username.trim().length >= 2 && fullName.trim().isNotBlank(),
                        loading = isBusy,
                        modifier = Modifier.weight(1f),
                        testTag = "save_profile_dialog_button"
                    )
                }
            }
        }
    }
}
