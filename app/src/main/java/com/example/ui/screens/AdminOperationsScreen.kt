package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.audio.SoundEffectsManager
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.flow.Flow

@Composable
fun AdminDepositsTab(
    deposits: List<DiamondRequest>,
    isBusy: Boolean,
    onReviewDeposit: (DiamondRequest, Boolean, String) -> Unit,
    onClearAllDeposits: () -> Unit
) {
    var rejectTarget by remember { mutableStateOf<DiamondRequest?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var fullScreenReceiptReq by remember { mutableStateOf<DiamondRequest?>(null) }
    var confirmClearAll by remember { mutableStateOf(false) }
    var filterStatus by remember { mutableStateOf("ALL") }
    val filtered = remember(deposits, filterStatus) {
        if (filterStatus == "ALL") deposits else deposits.filter { it.status == filterStatus }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(listOf("ALL", "PENDING", "APPROVED", "REJECTED")) { st ->
                        FilterChip(
                            selected = filterStatus == st,
                            onClick = {
                                SoundEffectsManager.playClick()
                                filterStatus = st
                            },
                            label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (deposits.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            SoundEffectsManager.playClick()
                            confirmClearAll = true
                        },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("admin_clear_all_deposits_button")
                    ) {
                        Text("CLEAR ALL", color = ErrorRed, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            item { EmptyStateCard("No F Coin deposit requests in '$filterStatus'.") }
        }
        items(filtered, key = { it.id }) { req ->
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${req.username} • +${req.requestedFCoins} F Coins", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                        Text("TID: ${req.transactionRef} • ${req.paymentMethod}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                        Text("To: ${req.jazzCashNumberUsed} (${req.accountHolderNameUsed})", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                        if (req.proofNote.isNotBlank()) {
                            Text("Note: ${req.proofNote}", style = MaterialTheme.typography.bodySmall, color = SoftWhite)
                        }
                    }
                    StatusChip(
                        label = req.status,
                        color = when (req.status) {
                            "APPROVED" -> SuccessGreen
                            "REJECTED" -> ErrorRed
                            else -> PremiumGold
                        }
                    )
                }
                if (req.proofImageUri.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                SoundEffectsManager.playClick()
                                fullScreenReceiptReq = req
                            }
                            .testTag("admin_receipt_preview_${req.id}")
                    ) {
                        ReceiptPreviewImage(
                            imageSource = req.proofImageUri,
                            contentDescription = "Deposit screenshot proof",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DeepSpaceBlack.copy(alpha = 0.80f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Fullscreen, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Text("FULL SCREEN", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    CyberOutlinedButton(
                        text = "VIEW FULL SCREEN RECEIPT",
                        onClick = { fullScreenReceiptReq = req },
                        accentColor = ElectricCyan,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "view_fullscreen_receipt_${req.id}"
                    )
                }
                if (req.status == "PENDING") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CyberOutlinedButton(
                            text = "REJECT",
                            onClick = { rejectTarget = req; rejectReason = "" },
                            accentColor = ErrorRed,
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f),
                            testTag = "reject_deposit_${req.id}"
                        )
                        CyberNeonButton(
                            text = "APPROVE & CREDIT",
                            onClick = {
                                SoundEffectsManager.playCoinChime()
                                onReviewDeposit(req, true, "")
                            },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f),
                            primaryColor = SuccessGreen,
                            secondaryColor = ElectricCyan,
                            testTag = "approve_deposit_${req.id}"
                        )
                    }
                }
            }
        }
    }

    fullScreenReceiptReq?.let { req ->
        FullScreenReceiptViewerDialog(
            imageSource = req.proofImageUri,
            title = "${req.username} • +${req.requestedFCoins} F Coins",
            subtitle = "TID: ${req.transactionRef} • Status: ${req.status}",
            showAdminActions = req.status == "PENDING",
            isBusy = isBusy,
            onApprove = {
                SoundEffectsManager.playCoinChime()
                onReviewDeposit(req, true, "")
                fullScreenReceiptReq = null
            },
            onReject = {
                rejectTarget = req
                rejectReason = ""
                fullScreenReceiptReq = null
            },
            onDismiss = { fullScreenReceiptReq = null }
        )
    }

    rejectTarget?.let { req ->
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            containerColor = MidnightNavy,
            title = { Text("Reject Deposit ${req.transactionRef}", color = ErrorRed) },
            text = {
                OutlinedTextField(
                    value = rejectReason,
                    onValueChange = { rejectReason = it },
                    label = { Text("Rejection reason") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        SoundEffectsManager.playError()
                        onReviewDeposit(req, false, rejectReason.ifBlank { "Invalid or unverified payment proof" })
                        rejectTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = SoftWhite)
                ) { Text("REJECT") }
            },
            dismissButton = {
                TextButton(onClick = {
                    SoundEffectsManager.playClick()
                    rejectTarget = null
                }) { Text("Cancel", color = MutedSlate) }
            }
        )
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            containerColor = MidnightNavy,
            title = { Text("Clear All Deposit Receipts?", color = ErrorRed) },
            text = { Text("This will delete all F Coin deposit receipts across the Admin queue.", color = SoftWhite) },
            confirmButton = {
                Button(
                    onClick = {
                        SoundEffectsManager.playSuccess()
                        confirmClearAll = false
                        onClearAllDeposits()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = SoftWhite)
                ) { Text("CLEAR ALL") }
            },
            dismissButton = {
                TextButton(onClick = {
                    SoundEffectsManager.playClick()
                    confirmClearAll = false
                }) { Text("Cancel", color = MutedSlate) }
            }
        )
    }
}

@Composable
fun AdminWithdrawalsTab(
    withdrawals: List<WithdrawalRequest>,
    isBusy: Boolean,
    onUpdateWithdrawal: (WithdrawalRequest, String, String, String) -> Unit,
    onClearAllWithdrawals: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copiedId by remember { mutableStateOf<String?>(null) }
    var actionTarget by remember { mutableStateOf<Pair<WithdrawalRequest, String>?>(null) }
    var inputNote by remember { mutableStateOf("") }
    var confirmClearAll by remember { mutableStateOf(false) }
    var filterStatus by remember { mutableStateOf("ALL") }
    val filtered = remember(withdrawals, filterStatus) {
        if (filterStatus == "ALL") withdrawals else withdrawals.filter { it.status == filterStatus }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(listOf("ALL", "PENDING", "PROCESSING", "PAID", "REJECTED")) { st ->
                        FilterChip(
                            selected = filterStatus == st,
                            onClick = {
                                SoundEffectsManager.playClick()
                                filterStatus = st
                            },
                            label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (withdrawals.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            SoundEffectsManager.playClick()
                            confirmClearAll = true
                        },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("admin_clear_all_withdrawals_button")
                    ) {
                        Text("CLEAR ALL", color = ErrorRed, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            item { EmptyStateCard("No withdrawal requests in '$filterStatus'.") }
        }
        items(filtered, key = { it.id }) { w ->
            HoloGlassCard(accentColor = ElectricCyan, secondaryAccent = NeonViolet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(w.username, style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                        Text("${w.amount} F Coins Payout Request", style = MaterialTheme.typography.labelLarge, color = PremiumGold)
                    }
                    StatusChip(
                        label = w.status,
                        color = when (w.status) {
                            "PAID" -> SuccessGreen
                            "REJECTED" -> ErrorRed
                            else -> PremiumGold
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Prominent Payout Destination Box for Admin
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ElevatedNavy,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("SEND PAYMENT TO (${w.paymentMethod.uppercase()})", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = w.accountNumber,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Holder Name: ${w.accountHolderName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SoftWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            IconButton(
                                onClick = {
                                    SoundEffectsManager.playSuccess()
                                    clipboard.setText(AnnotatedString(w.accountNumber))
                                    copiedId = w.id
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_copy_wd_number_${w.id}")
                            ) {
                                Icon(
                                    imageVector = if (copiedId == w.id) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                    contentDescription = "Copy payout number",
                                    tint = if (copiedId == w.id) SuccessGreen else ElectricCyan
                                )
                            }
                        }
                        if (copiedId == w.id) {
                            Text("Account number copied!", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                        }
                        if (w.accountDetails.isNotBlank()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = SubtleBorder)
                            Text(
                                text = "Player Details: ${w.accountDetails}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftWhite
                            )
                        }
                    }
                }

                if (w.paymentReference.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Payout Ref: ${w.paymentReference}", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                }
                if (w.rejectionReason.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Reason: ${w.rejectionReason}", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                }

                if (w.status != "PAID" && w.status != "REJECTED") {
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (w.status == "PENDING") {
                            item {
                                CyberOutlinedButton(
                                    text = "APPROVE",
                                    onClick = {
                                        SoundEffectsManager.playSuccess()
                                        onUpdateWithdrawal(w, "APPROVED", "", "")
                                    },
                                    enabled = !isBusy
                                )
                            }
                        }
                        if (w.status in listOf("PENDING", "APPROVED")) {
                            item {
                                CyberOutlinedButton(
                                    text = "PROCESSING",
                                    onClick = { onUpdateWithdrawal(w, "PROCESSING", "", "") },
                                    accentColor = NeonViolet,
                                    enabled = !isBusy
                                )
                            }
                        }
                        item {
                            CyberNeonButton(
                                text = "MARK PAID",
                                onClick = { actionTarget = w to "PAID"; inputNote = "" },
                                enabled = !isBusy,
                                primaryColor = SuccessGreen,
                                secondaryColor = ElectricCyan
                            )
                        }
                        item {
                            CyberOutlinedButton(
                                text = "REJECT & REFUND",
                                onClick = { actionTarget = w to "REJECTED"; inputNote = "" },
                                accentColor = ErrorRed,
                                enabled = !isBusy
                            )
                        }
                    }
                }
            }
        }
    }

    actionTarget?.let { (w, status) ->
        AlertDialog(
            onDismissRequest = { actionTarget = null },
            containerColor = MidnightNavy,
            title = { Text(if (status == "PAID") "Mark Paid (${w.amount} F Coins)" else "Reject & Refund F Coins", color = SoftWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${w.paymentMethod}: ${w.accountNumber} (${w.accountHolderName})",
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan
                    )
                    if (w.accountDetails.isNotBlank()) {
                        Text("Details: ${w.accountDetails}", style = MaterialTheme.typography.labelSmall, color = SoftWhite)
                    }
                    OutlinedTextField(
                        value = inputNote,
                        onValueChange = { inputNote = it },
                        label = { Text(if (status == "PAID") "JazzCash/Bank Payout Reference" else "Rejection Reason") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (status == "PAID") {
                        SoundEffectsManager.playSuccess()
                        onUpdateWithdrawal(w, "PAID", inputNote.ifBlank { "PAID-ADMIN" }, "")
                    } else {
                        SoundEffectsManager.playError()
                        onUpdateWithdrawal(w, "REJECTED", "", inputNote.ifBlank { "Rejected by admin" })
                    }
                    actionTarget = null
                }) { Text("CONFIRM") }
            },
            dismissButton = {
                TextButton(onClick = {
                    SoundEffectsManager.playClick()
                    actionTarget = null
                }) { Text("Cancel", color = MutedSlate) }
            }
        )
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            containerColor = MidnightNavy,
            title = { Text("Clear All Withdrawal Records?", color = ErrorRed) },
            text = { Text("This will delete all withdrawal receipts from the Admin history.", color = SoftWhite) },
            confirmButton = {
                Button(
                    onClick = {
                        SoundEffectsManager.playSuccess()
                        confirmClearAll = false
                        onClearAllWithdrawals()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = SoftWhite)
                ) { Text("CLEAR ALL") }
            },
            dismissButton = {
                TextButton(onClick = {
                    SoundEffectsManager.playClick()
                    confirmClearAll = false
                }) { Text("Cancel", color = MutedSlate) }
            }
        )
    }
}

@Composable
fun AdminPlayersPage(
    users: List<UserProfile>,
    lookedUpSummary: PlayerLookupSummary?,
    lookupLoading: Boolean,
    lookupError: String?,
    isBusy: Boolean,
    onLookupPlayer: (String) -> Unit,
    onClearLookup: () -> Unit,
    onAdjustUser: (UserProfile, Long, String, String, () -> Unit) -> Unit,
    onWarnPlayer: (UserProfile, String, () -> Unit) -> Unit,
    onBanOrUnbanPlayer: (UserProfile, Boolean, String, Boolean, Long, () -> Unit) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var playerIdQuery by remember { mutableStateOf("") }
    var managingUser by remember { mutableStateOf<UserProfile?>(null) }
    var warnTarget by remember { mutableStateOf<UserProfile?>(null) }
    var banTarget by remember { mutableStateOf<UserProfile?>(null) }
    var warningText by remember { mutableStateOf("") }
    var fullScreenLookupReceipt by remember { mutableStateOf<DiamondRequest?>(null) }

    val lookedUpPlayer = lookedUpSummary?.player

    val filtered = remember(users, search, statusFilter) {
        val q = search.trim()
        users.filter { u ->
            val matchesStatus = when (statusFilter) {
                "ACTIVE" -> u.accountStatus == "active"
                "TEMP BAN" -> u.accountStatus == "suspended"
                "PERMA BAN" -> u.accountStatus == "banned"
                else -> true
            }
            val matchesQuery = q.isBlank() ||
                u.username.contains(q, true) ||
                u.email.contains(q, true) ||
                u.freeFireUid.contains(q, true) ||
                u.playerIdCode.contains(q, true)
            matchesStatus && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Exact Player ID Lookup Card
        item {
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
                Text("QUICK PLAYER ID LOOKUP", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Search any player by their unique MZ Player ID to view their latest 3 withdrawals, 3 deposits, 3 F Coin requests, and manage their account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = playerIdQuery,
                    onValueChange = { playerIdQuery = it.uppercase() },
                    label = { Text("Player ID (e.g. MZ6484458)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_player_lookup_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CyberNeonButton(
                        text = "FIND PLAYER",
                        onClick = { onLookupPlayer(playerIdQuery) },
                        enabled = !lookupLoading && playerIdQuery.trim().length >= 4,
                        loading = lookupLoading,
                        modifier = Modifier.weight(1f),
                        testTag = "admin_player_lookup_button",
                        primaryColor = PremiumGold,
                        secondaryColor = ElectricCyan
                    )
                    if (lookedUpPlayer != null || lookupError != null) {
                        CyberOutlinedButton(
                            text = "CLEAR",
                            onClick = {
                                playerIdQuery = ""
                                onClearLookup()
                            },
                            modifier = Modifier.width(100.dp),
                            accentColor = MutedSlate
                        )
                    }
                }
                lookupError?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(err, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                }
            }
        }

        lookedUpSummary?.let { summary ->
            val p = summary.player
            item {
                HoloGlassCard(accentColor = SuccessGreen, secondaryAccent = ElectricCyan) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("MATCHED PLAYER: ${p.username} (${p.playerIdCode})", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                            Text("${p.email} • ${p.novaCoins} F Coins • ${p.totalWins} Wins", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                            if (p.freeFireIgn.isNotBlank() || p.freeFireUid.isNotBlank()) {
                                Text("FF IGN: ${p.freeFireIgn} • UID: ${p.freeFireUid}", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            }
                        }
                        StatusChip(
                            label = when (p.accountStatus) {
                                "suspended" -> "TEMP BANNED"
                                "banned" -> "PERMA BANNED"
                                else -> "ACTIVE"
                            },
                            color = if (p.accountStatus == "active") SuccessGreen else ErrorRed
                        )
                    }
                    if (p.accountStatus != "active") {
                        Spacer(modifier = Modifier.height(6.dp))
                        val banInfo = buildString {
                            if (p.accountStatus == "suspended" && p.banExpiresAtMillis > 0L) {
                                val formatted = java.text.SimpleDateFormat("dd MMM, hh:mm a", java.util.Locale.getDefault())
                                    .format(java.util.Date(p.banExpiresAtMillis))
                                append(if (System.currentTimeMillis() >= p.banExpiresAtMillis) "Temp Ban Expired ($formatted)" else "Temp Ban Until: $formatted")
                            } else {
                                append("Permanently Banned")
                            }
                            if (p.banReason.isNotBlank()) append(" • ${p.banReason}")
                        }
                        Text(banInfo, style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CyberNeonButton(
                            text = "MANAGE COINS",
                            onClick = { managingUser = p },
                            modifier = Modifier.weight(1f),
                            primaryColor = ElectricCyan,
                            secondaryColor = NeonViolet
                        )
                        CyberOutlinedButton(
                            text = "WARN",
                            onClick = { warningText = ""; warnTarget = p },
                            accentColor = PremiumGold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (p.accountStatus == "active") {
                        CyberOutlinedButton(
                            text = "BAN PLAYER (TEMP / PERMANENT)",
                            onClick = { banTarget = p },
                            accentColor = ErrorRed,
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "admin_lookup_ban_button"
                        )
                    } else {
                        CyberNeonButton(
                            text = "UNBAN / RESTORE PLAYER",
                            onClick = {
                                SoundEffectsManager.playSuccess()
                                onBanOrUnbanPlayer(p, false, "Unbanned by Admin", true, 0L) {}
                            },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "admin_lookup_unban_button",
                            primaryColor = SuccessGreen,
                            secondaryColor = ElectricCyan
                        )
                    }
                }
            }

            // Latest 3 Withdrawal Transactions
            item {
                HoloGlassCard(accentColor = NeonViolet, secondaryAccent = ElectricCyan) {
                    Text(
                        text = "LATEST 3 WITHDRAWAL TRANSACTIONS",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonViolet,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    when {
                        summary.latestWithdrawals.isNotEmpty() -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                summary.latestWithdrawals.forEach { w ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ElevatedNavy,
                                        border = BorderStroke(1.dp, SubtleBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("${w.amount} F Coins • ${w.paymentMethod}", style = MaterialTheme.typography.bodyMedium, color = SoftWhite, fontWeight = FontWeight.SemiBold)
                                                StatusChip(
                                                    label = w.status,
                                                    color = when (w.status) {
                                                        "PAID" -> SuccessGreen
                                                        "REJECTED" -> ErrorRed
                                                        else -> PremiumGold
                                                    }
                                                )
                                            }
                                            Text("To: ${w.accountNumber} (${w.accountHolderName})", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                            if (w.accountDetails.isNotBlank()) {
                                                Text("Details: ${w.accountDetails}", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                                            }
                                            if (w.paymentReference.isNotBlank()) {
                                                Text("Payout Ref: ${w.paymentReference}", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        summary.latestWithdrawalTransactions.isNotEmpty() -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                summary.latestWithdrawalTransactions.forEach { tx ->
                                    LookupTransactionRow(tx = tx, accent = NeonViolet)
                                }
                            }
                        }
                        else -> {
                            Text("No withdrawal transactions recorded yet.", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                        }
                    }
                }
            }

            // Latest 3 Deposit Transactions
            item {
                HoloGlassCard(accentColor = SuccessGreen, secondaryAccent = ElectricCyan) {
                    Text(
                        text = "LATEST 3 DEPOSIT TRANSACTIONS",
                        style = MaterialTheme.typography.labelLarge,
                        color = SuccessGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (summary.latestDepositTransactions.isEmpty()) {
                        Text("No completed deposit transactions recorded yet.", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            summary.latestDepositTransactions.forEach { tx ->
                                LookupTransactionRow(tx = tx, accent = SuccessGreen)
                            }
                        }
                    }
                }
            }

            // Latest 3 Diamond / F Coin Requests
            item {
                HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
                    Text(
                        text = "LATEST 3 F COIN / DIAMOND REQUESTS",
                        style = MaterialTheme.typography.labelLarge,
                        color = PremiumGold,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (summary.latestDiamondRequests.isEmpty()) {
                        Text("No F Coin / diamond requests submitted yet.", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            summary.latestDiamondRequests.forEach { req ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ElevatedNavy,
                                    border = BorderStroke(1.dp, SubtleBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("+${req.requestedFCoins} F Coins • ${req.paymentMethod}", style = MaterialTheme.typography.bodyMedium, color = SoftWhite, fontWeight = FontWeight.SemiBold)
                                            StatusChip(
                                                label = req.status,
                                                color = when (req.status) {
                                                    "APPROVED" -> SuccessGreen
                                                    "REJECTED" -> ErrorRed
                                                    else -> PremiumGold
                                                }
                                            )
                                        }
                                        Text("TID: ${req.transactionRef} • To: ${req.jazzCashNumberUsed}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                        if (req.proofNote.isNotBlank()) {
                                            Text("Note: ${req.proofNote}", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                                        }
                                        if (req.proofImageUri.isNotBlank()) {
                                            TextButton(
                                                onClick = {
                                                    SoundEffectsManager.playClick()
                                                    fullScreenLookupReceipt = req
                                                },
                                                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
                                            ) {
                                                Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("VIEW RECEIPT IMAGE", color = ElectricCyan, style = MaterialTheme.typography.labelMedium)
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

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Filter players by name, email, FF UID, or MZ ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_user_search_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("ALL", "ACTIVE", "TEMP BAN", "PERMA BAN")) { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = {
                                SoundEffectsManager.playClick()
                                statusFilter = st
                            },
                            label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item { EmptyStateCard("No players match '$statusFilter'.") }
        }

        items(filtered, key = { it.userId }) { u ->
            HoloGlassCard(
                accentColor = if (u.accountStatus == "active") ElectricCyan else ErrorRed,
                secondaryAccent = NeonViolet,
                onClick = { managingUser = u }
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${u.username} (${u.playerIdCode})", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                        Text(u.email, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                        Text("${u.novaCoins} F Coins • ${u.totalWins} Wins • Warnings: ${u.warningCount}", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        if (u.accountStatus == "suspended" && u.banExpiresAtMillis > 0L) {
                            val formatted = java.text.SimpleDateFormat("dd MMM, hh:mm a", java.util.Locale.getDefault())
                                .format(java.util.Date(u.banExpiresAtMillis))
                            Text("Temp ban ends: $formatted", style = MaterialTheme.typography.labelSmall, color = PremiumGold)
                        } else if (u.accountStatus != "active" && u.banReason.isNotBlank()) {
                            Text("Reason: ${u.banReason}", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusChip(
                            label = when (u.accountStatus) {
                                "suspended" -> "TEMP BAN"
                                "banned" -> "PERMA BAN"
                                else -> "ACTIVE"
                            },
                            color = if (u.accountStatus == "active") SuccessGreen else ErrorRed
                        )
                        TextButton(
                            onClick = {
                                if (u.accountStatus == "active") {
                                    SoundEffectsManager.playClick()
                                    banTarget = u
                                } else {
                                    SoundEffectsManager.playSuccess()
                                    onBanOrUnbanPlayer(u, false, "Unbanned by Admin", true, 0L) {}
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (u.accountStatus == "active") "BAN" else "UNBAN",
                                color = if (u.accountStatus == "active") ErrorRed else SuccessGreen,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    managingUser?.let { u ->
        var coinDelta by remember { mutableStateOf("0") }
        var status by remember { mutableStateOf(u.accountStatus) }
        var reason by remember { mutableStateOf("Admin account update") }

        Dialog(onDismissRequest = { managingUser = null }) {
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("MANAGE: ${u.username}", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                    Text("Current Balance: ${u.novaCoins} F Coins • ${u.totalWins} Wins", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    OutlinedTextField(
                        value = coinDelta,
                        onValueChange = { coinDelta = it },
                        label = { Text("F Coins +/- (e.g. 100 or -50)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("ACCOUNT STATUS", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("active", "suspended", "banned").forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = {
                                    SoundEffectsManager.playClick()
                                    status = st
                                },
                                label = { Text(st) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Mandatory Audit Reason") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CyberOutlinedButton(
                            text = "SEND WARNING",
                            onClick = {
                                managingUser = null
                                warningText = ""
                                warnTarget = u
                            },
                            accentColor = PremiumGold,
                            modifier = Modifier.weight(1f)
                        )
                        CyberOutlinedButton(
                            text = if (u.accountStatus == "active") "BAN OPTIONS" else "UNBAN",
                            onClick = {
                                if (u.accountStatus == "active") {
                                    managingUser = null
                                    banTarget = u
                                } else {
                                    onBanOrUnbanPlayer(u, false, reason.ifBlank { "Unbanned by Admin" }, true, 0L) {
                                        managingUser = null
                                    }
                                }
                            },
                            accentColor = if (u.accountStatus == "active") ErrorRed else SuccessGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CyberOutlinedButton(text = "CANCEL", onClick = { managingUser = null }, modifier = Modifier.weight(1f))
                        CyberNeonButton(
                            text = "APPLY",
                            onClick = {
                                SoundEffectsManager.playSuccess()
                                onAdjustUser(u, coinDelta.toLongOrNull() ?: 0L, status, reason) {
                                    managingUser = null
                                }
                            },
                            enabled = !isBusy && reason.trim().length >= 2,
                            loading = isBusy,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    warnTarget?.let { u ->
        AlertDialog(
            onDismissRequest = { warnTarget = null },
            containerColor = MidnightNavy,
            title = { Text("Send Warning to ${u.username}", color = PremiumGold) },
            text = {
                OutlinedTextField(
                    value = warningText,
                    onValueChange = { warningText = it },
                    label = { Text("Warning Message") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("admin_warning_message_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        SoundEffectsManager.playSuccess()
                        onWarnPlayer(u, warningText) { warnTarget = null }
                    },
                    enabled = !isBusy && warningText.trim().length >= 3
                ) { Text("SEND WARNING") }
            },
            dismissButton = {
                TextButton(onClick = {
                    SoundEffectsManager.playClick()
                    warnTarget = null
                }) { Text("Cancel", color = MutedSlate) }
            }
        )
    }

    fullScreenLookupReceipt?.let { req ->
        FullScreenReceiptViewerDialog(
            imageSource = req.proofImageUri,
            title = "${req.username} • +${req.requestedFCoins} F Coins",
            subtitle = "TID: ${req.transactionRef} • Status: ${req.status}",
            showAdminActions = false,
            isBusy = isBusy,
            onApprove = {},
            onReject = {},
            onDismiss = { fullScreenLookupReceipt = null }
        )
    }

    banTarget?.let { target ->
        BanPlayerDialog(
            player = target,
            isBusy = isBusy,
            onConfirmBan = { isPermanent, durationHours, banReason ->
                onBanOrUnbanPlayer(target, true, banReason, isPermanent, durationHours) {
                    banTarget = null
                }
            },
            onDismiss = { banTarget = null }
        )
    }
}

@Composable
private fun BanPlayerDialog(
    player: UserProfile,
    isBusy: Boolean,
    onConfirmBan: (isPermanent: Boolean, durationHours: Long, reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var isPermanent by remember { mutableStateOf(false) }
    var selectedHours by remember { mutableLongStateOf(24L) }
    var reason by remember { mutableStateOf("Violation of fair-play rules") }
    val durations = listOf(
        1L to "1 Hour",
        6L to "6 Hours",
        24L to "24 Hours",
        72L to "3 Days",
        168L to "7 Days",
        720L to "30 Days"
    )

    Dialog(onDismissRequest = onDismiss) {
        HoloGlassCard(accentColor = ErrorRed, secondaryAccent = PremiumGold) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("BAN PLAYER: ${player.username}", style = MaterialTheme.typography.titleMedium, color = ErrorRed)
                Text("ID: ${player.playerIdCode} • ${player.email}", style = MaterialTheme.typography.labelSmall, color = MutedSlate)

                Text("BAN TYPE", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isPermanent,
                        onClick = { SoundEffectsManager.playClick(); isPermanent = false },
                        label = { Text("Temporary Ban") },
                        modifier = Modifier.testTag("ban_type_temp_chip")
                    )
                    FilterChip(
                        selected = isPermanent,
                        onClick = { SoundEffectsManager.playClick(); isPermanent = true },
                        label = { Text("Permanent Ban") },
                        modifier = Modifier.testTag("ban_type_perma_chip")
                    )
                }

                if (!isPermanent) {
                    Text("TEMPORARY BAN DURATION", style = MaterialTheme.typography.labelSmall, color = PremiumGold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(durations) { (hrs, label) ->
                            FilterChip(
                                selected = selectedHours == hrs,
                                onClick = { SoundEffectsManager.playClick(); selectedHours = hrs },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Ban Reason") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("ban_reason_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CyberOutlinedButton(text = "CANCEL", onClick = onDismiss, modifier = Modifier.weight(1f))
                    CyberNeonButton(
                        text = if (isPermanent) "PERMA BAN" else "TEMP BAN",
                        onClick = {
                            SoundEffectsManager.playError()
                            onConfirmBan(isPermanent, if (isPermanent) 0L else selectedHours, reason)
                        },
                        enabled = !isBusy && reason.trim().length >= 3,
                        loading = isBusy,
                        modifier = Modifier.weight(1f),
                        testTag = "confirm_ban_player_button",
                        primaryColor = ErrorRed,
                        secondaryColor = PremiumGold
                    )
                }
            }
        }
    }
}

@Composable
fun AdminCoinsLeaderboardPage(
    users: List<UserProfile>,
    onCopyPlayerId: (String) -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    var search by remember { mutableStateOf("") }
    var copiedId by remember { mutableStateOf<String?>(null) }

    val rankedPlayers = remember(users, search) {
        val sorted = users.sortedWith(
            compareByDescending<UserProfile> { it.novaCoins }
                .thenByDescending { it.totalWins }
                .thenBy { it.username.lowercase() }
        )
        val q = search.trim()
        if (q.isBlank()) sorted else sorted.filter {
            it.username.contains(q, true) ||
                it.playerIdCode.contains(q, true) ||
                it.freeFireIgn.contains(q, true) ||
                it.email.contains(q, true)
        }
    }
    val topHolder = remember(users) { users.maxByOrNull { it.novaCoins } }
    val totalCirculation = remember(users) { users.sumOf { it.novaCoins } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
                Text("TOP F COIN HOLDER", style = MaterialTheme.typography.labelSmall, color = PremiumGold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = topHolder?.username ?: "No Players Yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = SoftWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (topHolder != null) {
                                "${topHolder.playerIdCode} • ${topHolder.totalWins} Wins"
                            } else "Waiting for players",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan
                        )
                    }
                    FCoinBadge(
                        amount = topHolder?.novaCoins ?: 0L,
                        label = "F Coins",
                        coinSize = 26.dp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Total App F Coins: $totalCirculation • ${users.size} Registered Players",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate
                )
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search coin leaderboard by name, FF IGN, or MZ ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_leaderboard_search_input")
            )
        }

        if (rankedPlayers.isEmpty()) {
            item { EmptyStateCard("No players match your search.") }
        }

        items(rankedPlayers.size) { index ->
            val u = rankedPlayers[index]
            val rank = index + 1
            val rankColor = when (rank) {
                1 -> PremiumGold
                2 -> SilverHighlight
                3 -> NeonViolet
                else -> ElectricCyan
            }
            HoloGlassCard(accentColor = rankColor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = rankColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, rankColor.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "#$rank",
                                style = MaterialTheme.typography.titleMedium,
                                color = rankColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = u.username,
                                style = MaterialTheme.typography.titleMedium,
                                color = SoftWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${u.playerIdCode}${if (u.freeFireIgn.isNotBlank()) " • IGN: ${u.freeFireIgn}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                            Text(
                                text = "${u.email} • ${u.totalWins} Wins",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlate
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FCoinBadge(
                            amount = u.novaCoins,
                            label = "F Coins",
                            coinSize = 20.dp
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (u.accountStatus != "active") {
                                StatusChip(
                                    label = if (u.accountStatus == "suspended") "TEMP BAN" else "BANNED",
                                    color = ErrorRed
                                )
                            }
                            if (u.playerIdCode.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        SoundEffectsManager.playSuccess()
                                        clipboard.setText(AnnotatedString(u.playerIdCode))
                                        copiedId = u.userId
                                        onCopyPlayerId(u.playerIdCode)
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = if (copiedId == u.userId) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                        contentDescription = "Copy Player ID",
                                        tint = if (copiedId == u.userId) SuccessGreen else MutedSlate,
                                        modifier = Modifier.size(16.dp)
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

@Composable
private fun LookupTransactionRow(
    tx: WalletTransaction,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ElevatedNavy,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${tx.amount} F Coins • ${tx.txCode.ifBlank { tx.txType }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = accent,
                    fontWeight = FontWeight.SemiBold
                )
                StatusChip(
                    label = tx.status,
                    color = when (tx.status) {
                        "COMPLETED" -> SuccessGreen
                        "REFUNDED", "FAILED", "REJECTED" -> ErrorRed
                        else -> PremiumGold
                    }
                )
            }
            if (tx.description.isNotBlank()) {
                Text(tx.description, style = MaterialTheme.typography.labelSmall, color = SoftWhite)
            }
            Text(
                text = "Balance: ${tx.previousBalance} → ${tx.newBalance} F Coins",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate
            )
        }
    }
}

@Composable
fun AdminCouponsPage(
    coupons: List<Coupon>,
    isBusy: Boolean,
    onSaveCoupon: (code: String, rewardAmount: Long, usageLimit: Long, onDone: () -> Unit) -> Unit,
    onToggleCoupon: (Coupon) -> Unit,
    onDeleteCoupon: (String) -> Unit
) {
    var cCode by remember { mutableStateOf("") }
    var cAmount by remember { mutableStateOf("50") }
    var cLimit by remember { mutableStateOf("100") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
                Text("CREATE F COIN COUPON", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = cCode,
                    onValueChange = { cCode = it.uppercase() },
                    label = { Text("Coupon Code (e.g. SKFCOIN50)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cAmount,
                        onValueChange = { cAmount = it.filter(Char::isDigit) },
                        label = { Text("F Coin Reward") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cLimit,
                        onValueChange = { cLimit = it.filter(Char::isDigit) },
                        label = { Text("Usage Limit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                CyberNeonButton(
                    text = "PUBLISH COUPON",
                    onClick = {
                        SoundEffectsManager.playSuccess()
                        onSaveCoupon(cCode, cAmount.toLongOrNull() ?: 50L, cLimit.toLongOrNull() ?: 100L) { cCode = "" }
                    },
                    enabled = !isBusy && cCode.trim().length >= 3,
                    loading = isBusy,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (coupons.isEmpty()) {
            item { EmptyStateCard("No coupons created yet.") }
        }
        items(coupons, key = { it.id }) { c ->
            HoloGlassCard(accentColor = if (c.active) ElectricCyan else MutedSlate) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.code, style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                        Text("+${c.rewardAmount} F Coins • Used ${c.usedCount}/${c.usageLimit}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                    }
                    TextButton(onClick = {
                        SoundEffectsManager.playClick()
                        onToggleCoupon(c)
                    }) {
                        Text(if (c.active) "DISABLE" else "ENABLE", color = PremiumGold)
                    }
                    IconButton(onClick = {
                        SoundEffectsManager.playClick()
                        onDeleteCoupon(c.id)
                    }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete coupon", tint = ErrorRed)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminContentTab(
    events: List<EventItem>,
    news: List<NewsItem>,
    ads: List<Advertisement>,
    isBusy: Boolean,
    onSaveEvent: (String, String, String, String, String, () -> Unit) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onSaveNews: (String, String, String, Boolean, () -> Unit) -> Unit,
    onDeleteNews: (String) -> Unit,
    onSaveAd: (String, String, String, Long, () -> Unit) -> Unit,
    onDeleteAd: (String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var extra by remember { mutableStateOf("") }
    var flag by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Events", "News", "Ads").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = subTab == idx,
                        onClick = {
                            SoundEffectsManager.playClick()
                            subTab = idx; title = ""; body = ""; extra = ""
                        },
                        label = { Text(label) }
                    )
                }
            }
        }

        when (subTab) {
            0 -> {
                item {
                    HoloGlassCard(accentColor = ElectricCyan) {
                        Text("CREATE SPECIAL EVENT", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event Title") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = extra, onValueChange = { extra = it }, label = { Text("Date Range (e.g. Dec 15 - Dec 30)") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(10.dp))
                        CyberNeonButton(
                            text = "PUBLISH EVENT",
                            onClick = {
                                SoundEffectsManager.playSuccess()
                                onSaveEvent(title, body, extra.ifBlank { "Live Now" }, "Season End", "Join from arena tab") { title = ""; body = ""; extra = "" }
                            },
                            enabled = !isBusy && title.trim().length >= 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                items(events, key = { it.id }) { ev ->
                    HoloGlassCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.title, style = MaterialTheme.typography.titleSmall, color = SoftWhite)
                                Text(ev.description, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                            }
                            IconButton(onClick = {
                                SoundEffectsManager.playClick()
                                onDeleteEvent(ev.id)
                            }) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorRed) }
                        }
                    }
                }
            }
            1 -> {
                item {
                    HoloGlassCard(accentColor = NeonViolet) {
                        Text("PUBLISH ANNOUNCEMENT", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Headline") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message Body") }, modifier = Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Mark Important", color = SoftWhite)
                            Switch(checked = flag, onCheckedChange = { flag = it })
                        }
                        CyberNeonButton(
                            text = "POST NEWS",
                            onClick = {
                                SoundEffectsManager.playSuccess()
                                onSaveNews(title, body, "Announcement", flag) { title = ""; body = "" }
                            },
                            enabled = !isBusy && title.trim().length >= 3 && body.trim().length >= 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                items(news, key = { it.id }) { n ->
                    HoloGlassCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall, color = SoftWhite)
                                Text(n.body, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                            }
                            IconButton(onClick = {
                                SoundEffectsManager.playClick()
                                onDeleteNews(n.id)
                            }) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorRed) }
                        }
                    }
                }
            }
            else -> {
                item {
                    HoloGlassCard(accentColor = PlasmaBlue) {
                        Text("CREATE AD BANNER", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Banner Title") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Subtitle") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = extra, onValueChange = { extra = it }, label = { Text("Destination URL (Optional)") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(10.dp))
                        CyberNeonButton(
                            text = "PUBLISH AD",
                            onClick = {
                                SoundEffectsManager.playSuccess()
                                onSaveAd(title, body, extra, (ads.size + 1).toLong()) { title = ""; body = ""; extra = "" }
                            },
                            enabled = !isBusy && title.trim().length >= 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                items(ads, key = { it.id }) { ad ->
                    HoloGlassCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ad.title, style = MaterialTheme.typography.titleSmall, color = SoftWhite)
                                Text(ad.subtitle, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                            }
                            IconButton(onClick = {
                                SoundEffectsManager.playClick()
                                onDeleteAd(ad.id)
                            }) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorRed) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSupportTab(
    tickets: List<SupportTicket>,
    isBusy: Boolean,
    observeTicketMessages: (String, String) -> Flow<List<SupportMessage>>,
    onReplyTicket: (SupportTicket, String, String, String, () -> Unit) -> Unit
) {
    var activeTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var filterStatus by remember { mutableStateOf("ALL") }
    val filtered = remember(tickets, filterStatus) {
        if (filterStatus == "ALL") tickets else tickets.filter { it.status == filterStatus }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "OPEN", "IN_REVIEW", "RESOLVED")) { st ->
                    FilterChip(
                        selected = filterStatus == st,
                        onClick = {
                            SoundEffectsManager.playClick()
                            filterStatus = st
                        },
                        label = { Text(st.replace('_', ' '), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item { EmptyStateCard("No support tickets in '$filterStatus'.") }
        }
        items(filtered, key = { it.id }) { t ->
            HoloGlassCard(accentColor = ElectricCyan, onClick = { activeTicket = t }) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${t.ticketCode} • ${t.username}", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        Text(t.title, style = MaterialTheme.typography.titleSmall, color = SoftWhite)
                        Text(t.category, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                    }
                    StatusChip(label = t.status.replace('_', ' '), color = PremiumGold)
                }
            }
        }
    }

    activeTicket?.let { t ->
        val msgs by observeTicketMessages(t.id, t.userId).collectAsStateWithLifecycle(initialValue = emptyList())
        var status by remember(t.id) { mutableStateOf(t.status) }
        var reply by remember { mutableStateOf("") }
        var internalNote by remember(t.id) { mutableStateOf(t.internalAdminNote) }

        Dialog(onDismissRequest = { activeTicket = null }) {
            HoloGlassCard(accentColor = ElectricCyan, secondaryAccent = NeonViolet) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("${t.ticketCode} • ${t.username}", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    Text(t.description, style = MaterialTheme.typography.bodySmall, color = SoftWhite)
                    if (t.screenshotUri.isNotBlank()) {
                        AsyncImage(
                            model = t.screenshotUri,
                            contentDescription = "Ticket screenshot",
                            modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TicketStatus.entries) { st ->
                            FilterChip(
                                selected = status == st.name,
                                onClick = {
                                    SoundEffectsManager.playClick()
                                    status = st.name
                                },
                                label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    if (msgs.isNotEmpty()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = MidnightNavy, border = BorderStroke(1.dp, ElevatedNavy)) {
                            Column(modifier = Modifier.padding(8.dp).heightIn(max = 120.dp)) {
                                msgs.takeLast(3).forEach { m ->
                                    Text("${m.senderRole}: ${m.message}", style = MaterialTheme.typography.bodySmall, color = SoftWhite)
                                }
                            }
                        }
                    }
                    OutlinedTextField(value = internalNote, onValueChange = { internalNote = it }, label = { Text("Internal Admin Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("Reply to Player") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CyberOutlinedButton(text = "CLOSE", onClick = { activeTicket = null }, modifier = Modifier.weight(1f))
                        CyberNeonButton(
                            text = "UPDATE & SEND",
                            onClick = {
                                SoundEffectsManager.playSuccess()
                                onReplyTicket(t, status, reply, internalNote) { activeTicket = null }
                            },
                            enabled = !isBusy,
                            loading = isBusy,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSettingsTab(
    paymentSettings: PaymentSettings,
    appSettings: AppSettings,
    isBusy: Boolean,
    onSavePaymentSettings: (String, String, Boolean, String) -> Unit,
    onSaveAppSettings: (String, String, Long, Boolean, String) -> Unit
) {
    var jcNumber by remember(paymentSettings.jazzCashNumber) { mutableStateOf(paymentSettings.jazzCashNumber) }
    var jcName by remember(paymentSettings.jazzCashAccountName) { mutableStateOf(paymentSettings.jazzCashAccountName) }
    var jcEnabled by remember(paymentSettings.jazzCashEnabled) { mutableStateOf(paymentSettings.jazzCashEnabled) }
    var jcInstructions by remember(paymentSettings.paymentInstructions) { mutableStateOf(paymentSettings.paymentInstructions) }

    var appName by remember(appSettings.appName) { mutableStateOf(appSettings.appName) }
    var supportEmail by remember(appSettings.supportEmail) { mutableStateOf(appSettings.supportEmail) }
    var banner by remember(appSettings.announcementBanner) { mutableStateOf(appSettings.announcementBanner) }
    var maintenance by remember(appSettings.maintenanceMode) { mutableStateOf(appSettings.maintenanceMode) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
                Text("JAZZCASH & PAYMENT SETTINGS", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                Text("Changes propagate immediately to the User Wallet.", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = jcNumber, onValueChange = { jcNumber = it }, label = { Text("JazzCash Account Number") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("admin_jazzcash_number_input"))
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = jcName, onValueChange = { jcName = it }, label = { Text("Account Holder Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = jcInstructions, onValueChange = { jcInstructions = it }, label = { Text("Payment Instructions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("JazzCash Deposits Enabled", color = SoftWhite)
                    Switch(checked = jcEnabled, onCheckedChange = { jcEnabled = it })
                }
                CyberNeonButton(
                    text = "SAVE PAYMENT SETTINGS",
                    onClick = {
                        SoundEffectsManager.playSuccess()
                        onSavePaymentSettings(jcNumber, jcName, jcEnabled, jcInstructions)
                    },
                    enabled = !isBusy && jcNumber.trim().length >= 7 && jcName.trim().length >= 2,
                    loading = isBusy,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "admin_save_payment_settings_button"
                )
            }
        }
        item {
            HoloGlassCard(accentColor = ElectricCyan, secondaryAccent = NeonViolet) {
                Text("GLOBAL APP SETTINGS", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = appName, onValueChange = { appName = it }, label = { Text("App Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = supportEmail, onValueChange = { supportEmail = it }, label = { Text("Support Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = banner, onValueChange = { banner = it }, label = { Text("Top Announcement Banner") }, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Maintenance Mode", color = ErrorRed, fontWeight = FontWeight.Bold)
                    Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                }
                CyberNeonButton(
                    text = "SAVE APP SETTINGS",
                    onClick = {
                        SoundEffectsManager.playSuccess()
                        onSaveAppSettings(
                            appName, supportEmail,
                            appSettings.referralBonus,
                            maintenance, banner
                        )
                    },
                    enabled = !isBusy && appName.trim().length >= 2,
                    loading = isBusy,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "admin_save_app_settings_button"
                )
            }
        }
    }
}

@Composable
fun AdminAuditTab(
    auditLogs: List<AdminAuditLog>,
    isBusy: Boolean,
    onClearAllAuditLogs: () -> Unit
) {
    var confirmClearAll by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (auditLogs.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ADMIN AUDIT TRAIL (${auditLogs.size})", style = MaterialTheme.typography.labelLarge, color = NeonViolet)
                    TextButton(
                        onClick = {
                            SoundEffectsManager.playClick()
                            confirmClearAll = true
                        },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("admin_clear_all_audit_logs_button")
                    ) {
                        Text("CLEAR ALL", color = ErrorRed, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        if (auditLogs.isEmpty()) {
            item { EmptyStateCard("No admin audit logs recorded yet.") }
        }
        items(auditLogs, key = { it.id }) { log ->
            HoloGlassCard(accentColor = NeonViolet) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(log.action, style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                    StatusChip(label = log.targetType, color = PremiumGold)
                }
                Text("Target: ${log.targetId}", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                Text("Reason: ${log.reason}", style = MaterialTheme.typography.bodySmall, color = SoftWhite)
                if (log.details.isNotBlank()) {
                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                }
            }
        }
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            containerColor = MidnightNavy,
            title = { Text("Clear All Audit Logs?", color = ErrorRed) },
            text = { Text("This will delete all recorded audit log entries.", color = SoftWhite) },
            confirmButton = {
                Button(
                    onClick = {
                        SoundEffectsManager.playSuccess()
                        confirmClearAll = false
                        onClearAllAuditLogs()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = SoftWhite)
                ) { Text("CLEAR ALL") }
            },
            dismissButton = {
                TextButton(onClick = {
                    SoundEffectsManager.playClick()
                    confirmClearAll = false
                }) { Text("Cancel", color = MutedSlate) }
            }
        )
    }
}
