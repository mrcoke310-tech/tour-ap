package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.flow.Flow

@Composable
fun AdminDepositsTab(
    deposits: List<DiamondRequest>,
    isBusy: Boolean,
    onReviewDeposit: (DiamondRequest, Boolean, String) -> Unit
) {
    var rejectTarget by remember { mutableStateOf<DiamondRequest?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var fullScreenReceiptReq by remember { mutableStateOf<DiamondRequest?>(null) }
    var filterStatus by remember { mutableStateOf("ALL") }
    val filtered = remember(deposits, filterStatus) {
        if (filterStatus == "ALL") deposits else deposits.filter { it.status == filterStatus }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "PENDING", "APPROVED", "REJECTED")) { st ->
                    FilterChip(
                        selected = filterStatus == st,
                        onClick = { filterStatus = st },
                        label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item { Text("No deposit requests in '$filterStatus'.", style = MaterialTheme.typography.bodyMedium, color = MutedSlate) }
        }
        items(filtered, key = { it.id }) { req ->
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${req.username} • ${req.amountDiamonds} DM", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                        Text("TID: ${req.transactionRef} • PKR ${req.amountPkr}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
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
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { fullScreenReceiptReq = req }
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
                            onClick = { onReviewDeposit(req, true, "") },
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
            title = "${req.username} • +${req.amountDiamonds} Diamonds",
            subtitle = "TID: ${req.transactionRef} • Status: ${req.status}",
            showAdminActions = req.status == "PENDING",
            isBusy = isBusy,
            onApprove = {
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
            title = { Text("Reject Deposit ${req.transactionRef}") },
            text = {
                OutlinedTextField(
                    value = rejectReason,
                    onValueChange = { rejectReason = it },
                    label = { Text("Rejection reason") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onReviewDeposit(req, false, rejectReason.ifBlank { "Invalid or unverified payment proof" })
                    rejectTarget = null
                }) { Text("REJECT") }
            },
            dismissButton = { TextButton(onClick = { rejectTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminWithdrawalsTab(
    withdrawals: List<WithdrawalRequest>,
    isBusy: Boolean,
    onUpdateWithdrawal: (WithdrawalRequest, String, String, String) -> Unit
) {
    var actionTarget by remember { mutableStateOf<Pair<WithdrawalRequest, String>?>(null) }
    var inputNote by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf("ALL") }
    val filtered = remember(withdrawals, filterStatus) {
        if (filterStatus == "ALL") withdrawals else withdrawals.filter { it.status == filterStatus }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "PENDING", "PROCESSING", "PAID", "REJECTED")) { st ->
                    FilterChip(
                        selected = filterStatus == st,
                        onClick = { filterStatus = st },
                        label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item { Text("No withdrawal requests in '$filterStatus'.", style = MaterialTheme.typography.bodyMedium, color = MutedSlate) }
        }
        items(filtered, key = { it.id }) { w ->
            HoloGlassCard(accentColor = ElectricCyan, secondaryAccent = NeonViolet) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        val srcLabel = if (w.sourceCurrency == "NOVA_COIN") "F Coins (1:1 PKR)" else "Winnings"
                        Text("${w.username} • PKR ${w.amount}", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                        Text("Source: $srcLabel • ${w.paymentMethod}: ${w.accountNumber} (${w.accountHolderName})", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                        if (w.paymentReference.isNotBlank()) {
                            Text("Payout Ref: ${w.paymentReference}", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                        }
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
                if (w.status != "PAID" && w.status != "REJECTED") {
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (w.status == "PENDING") {
                            item {
                                CyberOutlinedButton(
                                    text = "APPROVE",
                                    onClick = { onUpdateWithdrawal(w, "APPROVED", "", "") },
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
            title = { Text(if (status == "PAID") "Mark Paid (PKR ${w.amount})" else "Reject & Refund") },
            text = {
                OutlinedTextField(
                    value = inputNote,
                    onValueChange = { inputNote = it },
                    label = { Text(if (status == "PAID") "JazzCash/Bank Payout Reference" else "Rejection Reason") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (status == "PAID") {
                        onUpdateWithdrawal(w, "PAID", inputNote.ifBlank { "PAID-ADMIN" }, "")
                    } else {
                        onUpdateWithdrawal(w, "REJECTED", "", inputNote.ifBlank { "Rejected by admin" })
                    }
                    actionTarget = null
                }) { Text("CONFIRM") }
            },
            dismissButton = { TextButton(onClick = { actionTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminUsersTab(
    users: List<UserProfile>,
    isBusy: Boolean,
    onAdjustUser: (UserProfile, Long, Long, Boolean, Long, Long, String, String, () -> Unit) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }
    val filtered = remember(users, search) {
        val q = search.trim()
        if (q.isBlank()) users else users.filter {
            it.username.contains(q, true) || it.email.contains(q, true) || it.freeFireUid.contains(q, true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search username, email, or FF UID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_user_search_input")
            )
        }
        items(filtered, key = { it.userId }) { u ->
            HoloGlassCard(
                accentColor = if (u.accountStatus == "active") ElectricCyan else ErrorRed,
                secondaryAccent = NeonViolet,
                onClick = { editingUser = u }
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${u.username} (${u.playerIdCode})", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                        Text(u.email, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                        Text("F COIN: ${u.novaCoins} • DM: ${u.diamonds} • WIN: PKR ${u.winningBalance}", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusChip(label = u.accountStatus, color = if (u.accountStatus == "active") SuccessGreen else ErrorRed)
                        if (u.hasValidVip()) StatusChip(label = "VIP", color = PremiumGold)
                    }
                }
            }
        }
    }

    editingUser?.let { u ->
        var novaDelta by remember { mutableStateOf("0") }
        var diamondDelta by remember { mutableStateOf("0") }
        var vipActive by remember { mutableStateOf(u.vipActive) }
        var vipDays by remember { mutableStateOf("30") }
        var vipDiscount by remember { mutableStateOf(u.vipDiscountPercent.coerceAtLeast(20L).toString()) }
        var status by remember { mutableStateOf(u.accountStatus) }
        var reason by remember { mutableStateOf("Admin account update") }

        Dialog(onDismissRequest = { editingUser = null }) {
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("MANAGE: ${u.username}", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = novaDelta, onValueChange = { novaDelta = it }, label = { Text("F Coin +/-") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = diamondDelta, onValueChange = { diamondDelta = it }, label = { Text("DM +/-") }, modifier = Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("VIP Membership", color = SoftWhite)
                        Switch(checked = vipActive, onCheckedChange = { vipActive = it })
                    }
                    if (vipActive) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = vipDays, onValueChange = { vipDays = it.filter(Char::isDigit) }, label = { Text("Days") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = vipDiscount, onValueChange = { vipDiscount = it.filter(Char::isDigit) }, label = { Text("Discount %") }, modifier = Modifier.weight(1f))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("active", "suspended", "banned").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Mandatory Audit Reason") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CyberOutlinedButton(text = "CANCEL", onClick = { editingUser = null }, modifier = Modifier.weight(1f))
                        CyberNeonButton(
                            text = "APPLY",
                            onClick = {
                                onAdjustUser(
                                    u,
                                    novaDelta.toLongOrNull() ?: 0L,
                                    diamondDelta.toLongOrNull() ?: 0L,
                                    vipActive,
                                    vipDays.toLongOrNull() ?: 30L,
                                    vipDiscount.toLongOrNull() ?: 20L,
                                    status,
                                    reason
                                ) { editingUser = null }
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
}

@Composable
fun AdminContentTab(
    coupons: List<Coupon>,
    events: List<EventItem>,
    news: List<NewsItem>,
    ads: List<Advertisement>,
    isBusy: Boolean,
    onSaveCoupon: (String, String, Long, Long, Long, () -> Unit) -> Unit,
    onToggleCoupon: (Coupon) -> Unit,
    onDeleteCoupon: (String) -> Unit,
    onSaveEvent: (String, String, String, String, String, () -> Unit) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onSaveNews: (String, String, String, Boolean, () -> Unit) -> Unit,
    onDeleteNews: (String) -> Unit,
    onSaveAd: (String, String, String, Long, () -> Unit) -> Unit,
    onDeleteAd: (String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }
    var cCode by remember { mutableStateOf("") }
    var cType by remember { mutableStateOf("NOVA_COIN") }
    var cAmount by remember { mutableStateOf("50") }
    var cLimit by remember { mutableStateOf("100") }

    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var extra by remember { mutableStateOf("") }
    var flag by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Coupons", "Events", "News", "Ads").forEachIndexed { idx, label ->
                    FilterChip(selected = subTab == idx, onClick = { subTab = idx; title = ""; body = ""; extra = "" }, label = { Text(label) })
                }
            }
        }

        when (subTab) {
            0 -> {
                item {
                    HoloGlassCard(accentColor = PremiumGold) {
                        Text("CREATE COUPON", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                        OutlinedTextField(value = cCode, onValueChange = { cCode = it.uppercase() }, label = { Text("Code (e.g. SKFCOIN50)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("NOVA_COIN", "DIAMONDS").forEach { rt ->
                                FilterChip(
                                    selected = cType == rt,
                                    onClick = { cType = rt },
                                    label = { Text(if (rt == "NOVA_COIN") "F COIN" else rt) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = cAmount, onValueChange = { cAmount = it.filter(Char::isDigit) }, label = { Text("Reward Amount") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = cLimit, onValueChange = { cLimit = it.filter(Char::isDigit) }, label = { Text("Usage Limit") }, modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        CyberNeonButton(
                            text = "PUBLISH COUPON",
                            onClick = {
                                onSaveCoupon(cCode, cType, cAmount.toLongOrNull() ?: 50L, 14L, cLimit.toLongOrNull() ?: 100L) { cCode = "" }
                            },
                            enabled = !isBusy && cCode.trim().length >= 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                items(coupons, key = { it.id }) { c ->
                    HoloGlassCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${c.code} (${c.rewardType})", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                                Text("Reward: ${c.rewardAmount} • Used ${c.usedCount}/${c.usageLimit}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                            }
                            TextButton(onClick = { onToggleCoupon(c) }) { Text(if (c.active) "DISABLE" else "ENABLE", color = PremiumGold) }
                            IconButton(onClick = { onDeleteCoupon(c.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorRed) }
                        }
                    }
                }
            }
            1 -> {
                item {
                    HoloGlassCard(accentColor = ElectricCyan) {
                        Text("CREATE SPECIAL EVENT", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event Title") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = extra, onValueChange = { extra = it }, label = { Text("Date Range (e.g. Dec 15 - Dec 30)") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        CyberNeonButton(
                            text = "PUBLISH EVENT",
                            onClick = { onSaveEvent(title, body, extra.ifBlank { "Live Now" }, "Season End", "Join from arena tab") { title = ""; body = ""; extra = "" } },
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
                            IconButton(onClick = { onDeleteEvent(ev.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorRed) }
                        }
                    }
                }
            }
            2 -> {
                item {
                    HoloGlassCard(accentColor = NeonViolet) {
                        Text("PUBLISH ANNOUNCEMENT", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Headline") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message Body") }, modifier = Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Mark Important", color = SoftWhite)
                            Switch(checked = flag, onCheckedChange = { flag = it })
                        }
                        CyberNeonButton(
                            text = "POST NEWS",
                            onClick = { onSaveNews(title, body, "Announcement", flag) { title = ""; body = "" } },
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
                            IconButton(onClick = { onDeleteNews(n.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorRed) }
                        }
                    }
                }
            }
            else -> {
                item {
                    HoloGlassCard(accentColor = PlasmaBlue) {
                        Text("CREATE AD BANNER", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Banner Title") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Subtitle") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = extra, onValueChange = { extra = it }, label = { Text("Destination URL (Optional)") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        CyberNeonButton(
                            text = "PUBLISH AD",
                            onClick = { onSaveAd(title, body, extra, (ads.size + 1).toLong()) { title = ""; body = ""; extra = "" } },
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
                            IconButton(onClick = { onDeleteAd(ad.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorRed) }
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "OPEN", "IN_REVIEW", "RESOLVED")) { st ->
                    FilterChip(
                        selected = filterStatus == st,
                        onClick = { filterStatus = st },
                        label = { Text(st.replace('_', ' '), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item { Text("No support tickets in '$filterStatus'.", style = MaterialTheme.typography.bodyMedium, color = MutedSlate) }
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            FilterChip(selected = status == st.name, onClick = { status = st.name }, label = { Text(st.label, style = MaterialTheme.typography.labelSmall) })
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
    onSaveAppSettings: (String, String, Long, Long, Boolean, String) -> Unit
) {
    var jcNumber by remember(paymentSettings.jazzCashNumber) { mutableStateOf(paymentSettings.jazzCashNumber) }
    var jcName by remember(paymentSettings.jazzCashAccountName) { mutableStateOf(paymentSettings.jazzCashAccountName) }
    var jcEnabled by remember(paymentSettings.jazzCashEnabled) { mutableStateOf(paymentSettings.jazzCashEnabled) }
    var jcInstructions by remember(paymentSettings.paymentInstructions) { mutableStateOf(paymentSettings.paymentInstructions) }

    var appName by remember(appSettings.appName) { mutableStateOf(appSettings.appName) }
    var supportEmail by remember(appSettings.supportEmail) { mutableStateOf(appSettings.supportEmail) }
    var refBonus by remember(appSettings.referralBonus) { mutableStateOf(appSettings.referralBonus.toString()) }
    var vipDisc by remember(appSettings.vipDiscountPercent) { mutableStateOf(appSettings.vipDiscountPercent.toString()) }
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
                    onClick = { onSavePaymentSettings(jcNumber, jcName, jcEnabled, jcInstructions) },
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = refBonus, onValueChange = { refBonus = it.filter(Char::isDigit) }, label = { Text("Referral Bonus") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = vipDisc, onValueChange = { vipDisc = it.filter(Char::isDigit) }, label = { Text("VIP Discount %") }, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = banner, onValueChange = { banner = it }, label = { Text("Top Announcement Banner") }, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Maintenance Mode", color = ErrorRed, fontWeight = FontWeight.Bold)
                    Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                }
                CyberNeonButton(
                    text = "SAVE APP SETTINGS",
                    onClick = {
                        onSaveAppSettings(
                            appName, supportEmail,
                            refBonus.toLongOrNull() ?: 5L,
                            vipDisc.toLongOrNull() ?: 20L,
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
fun AdminAuditTab(auditLogs: List<AdminAuditLog>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (auditLogs.isEmpty()) {
            item { Text("No admin audit logs recorded yet.", style = MaterialTheme.typography.bodyMedium, color = MutedSlate) }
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
}

@Composable
fun AdminVipLookupTab(
    lookedUpPlayer: UserProfile?,
    lookupLoading: Boolean,
    lookupError: String?,
    isBusy: Boolean,
    onLookupPlayer: (String) -> Unit,
    onClearLookup: () -> Unit,
    onGrantOrRevokeVip: (UserProfile, Boolean, Long, Long, String) -> Unit,
    onWarnPlayer: (UserProfile, String, () -> Unit) -> Unit,
    onBanOrUnbanPlayer: (UserProfile, Boolean, String, () -> Unit) -> Unit
) {
    var playerIdQuery by remember { mutableStateOf("") }
    var vipDaysInput by remember { mutableStateOf("30") }
    var vipDiscountInput by remember { mutableStateOf("20") }
    var showWarnDialog by remember { mutableStateOf(false) }
    var showBanDialog by remember { mutableStateOf(false) }
    var warningText by remember { mutableStateOf("") }
    var banReasonText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
                Text("VIP BADGE & PLAYER ID LOOKUP", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Enter a player's unique ID (e.g. MZ6484458) to inspect their account and grant/revoke VIP, send a warning, or ban/unban.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = playerIdQuery,
                    onValueChange = { playerIdQuery = it.uppercase() },
                    label = { Text("Enter Player ID (e.g. MZ6484458)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_vip_lookup_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CyberNeonButton(
                        text = "FIND PLAYER",
                        onClick = { onLookupPlayer(playerIdQuery) },
                        enabled = !lookupLoading && playerIdQuery.trim().length >= 4,
                        loading = lookupLoading,
                        modifier = Modifier.weight(1f),
                        testTag = "admin_vip_lookup_button",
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
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(err, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                }
            }
        }

        if (lookedUpPlayer == null && lookupError == null && !lookupLoading) {
            item {
                HoloGlassCard(accentColor = SubtleBorder) {
                    Text(
                        text = "No player selected. Registered users are hidden until you enter an exact Player ID above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            }
        }

        lookedUpPlayer?.let { player ->
            val isVip = player.hasValidVip()
            val isBanned = player.accountStatus != "active"

            item {
                HoloGlassCard(
                    accentColor = if (isBanned) ErrorRed else if (isVip) PremiumGold else ElectricCyan,
                    secondaryAccent = NeonViolet
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(player.username, style = MaterialTheme.typography.titleLarge, color = SoftWhite)
                            Text("Player ID: ${player.playerIdCode}", style = MaterialTheme.typography.titleSmall, color = PremiumGold)
                            Text(player.email, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusChip(
                                label = player.accountStatus,
                                color = if (isBanned) ErrorRed else SuccessGreen
                            )
                            StatusChip(
                                label = if (isVip) "VIP ACTIVE" else "NO VIP",
                                color = if (isVip) PremiumGold else MutedSlate
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = SubtleBorder)
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "F Coins: ${player.novaCoins}  •  Diamonds: ${player.diamonds}  •  Warnings: ${player.warningCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan
                    )
                    if (player.freeFireIgn.isNotBlank() || player.freeFireUid.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "FF IGN: ${player.freeFireIgn} • FF UID: ${player.freeFireUid}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftWhite
                        )
                    }
                    if (player.lastWarningMessage.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Last Warning: ${player.lastWarningMessage}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("VIP BADGE CONTROLS", style = MaterialTheme.typography.labelLarge, color = PremiumGold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = vipDaysInput,
                            onValueChange = { vipDaysInput = it.filter(Char::isDigit) },
                            label = { Text("VIP Days") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = vipDiscountInput,
                            onValueChange = { vipDiscountInput = it.filter(Char::isDigit) },
                            label = { Text("Discount %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    CyberNeonButton(
                        text = if (isVip) "REVOKE VIP BADGE" else "GIVE VIP BADGE",
                        onClick = {
                            onGrantOrRevokeVip(
                                player,
                                !isVip,
                                vipDaysInput.toLongOrNull() ?: 30L,
                                vipDiscountInput.toLongOrNull() ?: 20L,
                                if (!isVip) "VIP Badge granted by Admin" else "VIP Badge revoked by Admin"
                            )
                        },
                        enabled = !isBusy,
                        loading = isBusy,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "admin_toggle_vip_badge_button",
                        primaryColor = if (isVip) MutedSlate else PremiumGold,
                        secondaryColor = if (isVip) ElevatedNavy else NeonViolet
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CyberOutlinedButton(
                            text = "SEND WARNING",
                            onClick = {
                                warningText = ""
                                showWarnDialog = true
                            },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f),
                            testTag = "admin_warn_player_button",
                            accentColor = PremiumGold
                        )
                        CyberOutlinedButton(
                            text = if (isBanned) "UNBAN ID" else "BAN ID",
                            onClick = {
                                banReasonText = ""
                                showBanDialog = true
                            },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f),
                            testTag = "admin_ban_player_button",
                            accentColor = if (isBanned) SuccessGreen else ErrorRed
                        )
                    }
                }
            }
        }
    }

    if (showWarnDialog && lookedUpPlayer != null) {
        AlertDialog(
            onDismissRequest = { showWarnDialog = false },
            containerColor = MidnightNavy,
            title = { Text("Send Warning to ${lookedUpPlayer.username}", color = PremiumGold) },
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
                        onWarnPlayer(lookedUpPlayer, warningText) { showWarnDialog = false }
                    },
                    enabled = !isBusy && warningText.trim().length >= 3
                ) { Text("SEND WARNING") }
            },
            dismissButton = {
                TextButton(onClick = { showWarnDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBanDialog && lookedUpPlayer != null) {
        val willBan = lookedUpPlayer.accountStatus == "active"
        AlertDialog(
            onDismissRequest = { showBanDialog = false },
            containerColor = MidnightNavy,
            title = {
                Text(
                    if (willBan) "Ban ${lookedUpPlayer.username}?" else "Unban ${lookedUpPlayer.username}?",
                    color = if (willBan) ErrorRed else SuccessGreen
                )
            },
            text = {
                OutlinedTextField(
                    value = banReasonText,
                    onValueChange = { banReasonText = it },
                    label = { Text("Reason") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_ban_reason_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBanOrUnbanPlayer(lookedUpPlayer, willBan, banReasonText) { showBanDialog = false }
                    },
                    enabled = !isBusy
                ) { Text(if (willBan) "BAN ACCOUNT" else "UNBAN ACCOUNT") }
            },
            dismissButton = {
                TextButton(onClick = { showBanDialog = false }) { Text("Cancel") }
            }
        )
    }
}
