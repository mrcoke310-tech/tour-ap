package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.audio.SoundEffectsManager
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun WalletScreen(
    user: UserProfile?,
    paymentSettings: PaymentSettings,
    deposits: List<DiamondRequest>,
    withdrawals: List<WithdrawalRequest>,
    transactions: List<WalletTransaction>,
    coinLedger: List<CoinLedgerEntry>,
    couponRedemptions: List<CouponRedemption>,
    lowMotionMode: Boolean,
    isBusy: Boolean,
    onSubmitDeposit: (amountDiamonds: Long, amountPkr: Long, tid: String, note: String, proofUri: String, onSuccess: () -> Unit) -> Unit,
    onDeleteDeposit: (requestId: String) -> Unit,
    onRequestWithdrawal: (amount: Long, method: String, holder: String, accountNum: String, details: String, sourceCurrency: String) -> Unit,
    onRedeemCoupon: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showDepositHistoryPage by remember { mutableStateOf(false) }
    val tabs = listOf("Deposit", "Withdraw", "Coupons", "History")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("ARENA WALLET", style = MaterialTheme.typography.headlineMedium, color = SoftWhite)
            Text("1 F Coin = 1 PKR • Diamonds • Winnings", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
        }

        // Balance Summary Cards
        item {
            HoloGlassCard(accentColor = SilverMid, secondaryAccent = PremiumGold) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("F COINS (1 COIN = 1 PKR)", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                        FCoinBadge(
                            amount = user?.novaCoins ?: 0L,
                            label = null,
                            coinSize = 30.dp,
                            lowMotionMode = lowMotionMode
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("DIAMONDS", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                        DiamondBadge(amount = user?.diamonds ?: 0L, label = "DM")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = SubtleBorder)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("TOTAL WITHDRAWABLE (PKR)", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    Text(
                        text = "PKR ${(user?.novaCoins ?: 0L) + (user?.winningBalance ?: 0L)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SuccessGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Sub-Tabs
        item {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MidnightNavy,
                contentColor = ElectricCyan
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = {
                            SoundEffectsManager.playClick()
                            selectedTab = idx
                        },
                        modifier = Modifier.testTag("wallet_tab_${label.lowercase()}"),
                        text = { Text(label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    DepositJazzCashCard(
                        paymentSettings = paymentSettings,
                        isBusy = isBusy,
                        onSubmit = { dm, pkr, tid, note, proofPayload, onSuccess ->
                            onSubmitDeposit(dm, pkr, tid, note, proofPayload, onSuccess)
                        }
                    )
                }
                item {
                    CyberOutlinedButton(
                        text = "DEPOSIT HISTORY (${deposits.size})",
                        onClick = {
                            SoundEffectsManager.playClick()
                            showDepositHistoryPage = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "open_deposit_history_button",
                        accentColor = ElectricCyan
                    )
                }
            }

            1 -> {
                item {
                    WithdrawalFormCard(
                        fCoinBalance = user?.novaCoins ?: 0L,
                        winningBalance = user?.winningBalance ?: 0L,
                        methods = paymentSettings.supportedWithdrawalMethods.ifEmpty { listOf("JazzCash", "EasyPaisa", "Bank Transfer") },
                        isBusy = isBusy,
                        onSubmit = { amt, method, holder, acc, details, source ->
                            SoundEffectsManager.playSuccess()
                            onRequestWithdrawal(amt, method, holder, acc, details, source)
                        }
                    )
                }
                item { SectionHeaderRow(title = "WITHDRAWAL HISTORY") }
                if (withdrawals.isEmpty()) {
                    item { EmptyStateCard("No withdrawals requested yet.") }
                } else {
                    items(withdrawals, key = { it.id }) { wd ->
                        HoloGlassCard(accentColor = statusColorFor(wd.status)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val srcLabel = if (wd.sourceCurrency == "NOVA_COIN") "F Coins" else "Winnings"
                                Text("${wd.amount} PKR ($srcLabel) • ${wd.paymentMethod}", style = MaterialTheme.typography.titleSmall, color = SoftWhite)
                                StatusChip(label = wd.status, color = statusColorFor(wd.status))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${wd.accountHolderName} • ${wd.accountNumber}", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            if (wd.paymentReference.isNotBlank()) {
                                Text("Payout Ref: ${wd.paymentReference}", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                            }
                            if (wd.rejectionReason.isNotBlank()) {
                                Text("Reason: ${wd.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    CouponVaultCard(
                        isBusy = isBusy,
                        onRedeem = { code ->
                            SoundEffectsManager.playCoinChime()
                            onRedeemCoupon(code)
                        }
                    )
                }
                item { SectionHeaderRow(title = "REDEMPTION HISTORY") }
                if (couponRedemptions.isEmpty()) {
                    item { EmptyStateCard("No coupons redeemed yet.") }
                } else {
                    items(couponRedemptions, key = { it.id }) { red ->
                        HoloGlassCard(accentColor = NeonViolet) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(red.couponCode, style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                                val rLabel = if (red.rewardType == "DIAMONDS") "Diamonds" else "F Coins"
                                Text("+${red.rewardAmount} $rLabel", style = MaterialTheme.typography.labelLarge, color = PremiumGold)
                            }
                        }
                    }
                }
            }

            3 -> {
                item { SectionHeaderRow(title = "TRANSACTION HISTORY") }
                if (transactions.isEmpty()) {
                    item { EmptyStateCard("No wallet transactions recorded yet.") }
                } else {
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
                                    val currLabel = if (tx.currency == "NOVA_COIN") "COINS" else tx.currency.replace('_', ' ')
                                    Text("${tx.amount} $currLabel", style = MaterialTheme.typography.labelLarge, color = PremiumGold)
                                    StatusChip(label = tx.status, color = statusColorFor(tx.status))
                                }
                            }
                        }
                    }
                }

                if (coinLedger.isNotEmpty()) {
                    item { SectionHeaderRow(title = "F COIN LEDGER") }
                    items(coinLedger, key = { it.id }) { entry ->
                        HoloGlassCard(accentColor = SilverMid) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.description, style = MaterialTheme.typography.bodySmall, color = SoftWhite)
                                    Text("Balance after: ${entry.balanceAfter} (PKR ${entry.balanceAfter})", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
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
    }

    if (showDepositHistoryPage) {
        DepositHistoryDialog(
            deposits = deposits,
            isBusy = isBusy,
            onDeleteDeposit = { reqId ->
                SoundEffectsManager.playClick()
                onDeleteDeposit(reqId)
            },
            onDismiss = { showDepositHistoryPage = false }
        )
    }
}

@Composable
private fun DepositHistoryDialog(
    deposits: List<DiamondRequest>,
    isBusy: Boolean,
    onDeleteDeposit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var fullScreenUri by remember { mutableStateOf<Pair<String, String>?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        HoloGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp),
            accentColor = ElectricCyan,
            secondaryAccent = PremiumGold
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("DEPOSIT HISTORY", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    Text("${deposits.size} submitted request(s)", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("close_deposit_history_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = SoftWhite)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (deposits.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No deposit history yet.", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(deposits, key = { it.id }) { dep ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MidnightNavy,
                            border = BorderStroke(1.dp, statusColorFor(dep.status).copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("+${dep.amountDiamonds} Diamonds", style = MaterialTheme.typography.titleSmall, color = PremiumGold)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        StatusChip(label = dep.status, color = statusColorFor(dep.status))
                                        IconButton(
                                            onClick = { onDeleteDeposit(dep.id) },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("delete_deposit_${dep.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "Delete deposit record",
                                                tint = ErrorRed
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "TID: ${dep.transactionRef} • ${dep.paymentMethod} (${dep.jazzCashNumberUsed})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSlate
                                )
                                if (dep.proofImageUri.isNotBlank()) {
                                    TextButton(
                                        onClick = { fullScreenUri = dep.proofImageUri to "TID: ${dep.transactionRef} • +${dep.amountDiamonds} Diamonds" },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Filled.Fullscreen, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("View Receipt", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                    }
                                }
                                if (dep.rejectionReason.isNotBlank()) {
                                    Text(
                                        text = "Reason: ${dep.rejectionReason}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ErrorRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fullScreenUri?.let { (img, sub) ->
        FullScreenReceiptViewerDialog(
            imageSource = img,
            title = "PAYMENT RECEIPT",
            subtitle = sub,
            onDismiss = { fullScreenUri = null }
        )
    }
}

@Composable
private fun DepositJazzCashCard(
    paymentSettings: PaymentSettings,
    isBusy: Boolean,
    onSubmit: (amountDiamonds: Long, amountPkr: Long, tid: String, note: String, proofUri: String, onSuccess: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var diamondsInput by remember { mutableStateOf("") }
    var tidInput by remember { mutableStateOf("") }
    var receiptPreviewUri by remember { mutableStateOf<Uri?>(null) }
    var encodedReceiptDataUrl by remember { mutableStateOf<String?>(null) }
    var isEncodingReceipt by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showFullScreenOwnPreview by remember { mutableStateOf(false) }
    var sentConfirmation by remember { mutableStateOf<Pair<Long, String>?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            receiptPreviewUri = uri
            encodedReceiptDataUrl = null
            errorMsg = null
            isEncodingReceipt = true
            scope.launch {
                val encoded = ReceiptImageCodec.encodeUriToDataUrl(context, uri)
                isEncodingReceipt = false
                if (encoded != null) {
                    encodedReceiptDataUrl = encoded
                } else {
                    receiptPreviewUri = null
                    errorMsg = "Could not process selected receipt image. Please pick another screenshot."
                }
            }
        }
    }

    HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("REQUEST DIAMONDS • JAZZCASH", style = MaterialTheme.typography.titleSmall, color = PremiumGold)
            StatusChip(
                label = if (paymentSettings.jazzCashEnabled) "ACTIVE" else "DISABLED",
                color = if (paymentSettings.jazzCashEnabled) SuccessGreen else ErrorRed
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        // Dynamic Admin-Controlled JazzCash Details
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ElevatedNavy,
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("SEND PAYMENT TO JAZZCASH", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(paymentSettings.jazzCashNumber, style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                        Text(paymentSettings.jazzCashAccountName, style = MaterialTheme.typography.bodySmall, color = SoftWhite)
                    }
                    IconButton(
                        onClick = {
                            SoundEffectsManager.playClick()
                            clipboard.setText(AnnotatedString(paymentSettings.jazzCashNumber))
                            copied = true
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("copy_jazzcash_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy JazzCash number", tint = ElectricCyan)
                    }
                }
                if (copied) {
                    Text("JazzCash number copied!", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(paymentSettings.paymentInstructions, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = diamondsInput,
            onValueChange = { diamondsInput = it.filter(Char::isDigit) },
            label = { Text("How many Diamonds needed") },
            placeholder = { Text("e.g. 100") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("deposit_diamonds_input")
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = tidInput,
            onValueChange = { tidInput = it },
            label = { Text("Transaction ID (TID)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("deposit_tid_input")
        )
        Spacer(modifier = Modifier.height(10.dp))

        CyberOutlinedButton(
            text = when {
                isEncodingReceipt -> "PREPARING RECEIPT..."
                receiptPreviewUri == null -> "UPLOAD RECEIPT IMAGE (REQUIRED)"
                else -> "CHANGE RECEIPT IMAGE"
            },
            onClick = {
                SoundEffectsManager.playClick()
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            enabled = !isEncodingReceipt && !isBusy,
            modifier = Modifier.fillMaxWidth(),
            testTag = "pick_deposit_receipt_button",
            accentColor = if (receiptPreviewUri == null) NeonViolet else SuccessGreen
        )

        if (receiptPreviewUri == null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "* Receipt screenshot is required before submitting.",
                style = MaterialTheme.typography.labelSmall,
                color = PremiumGold
            )
        } else {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = encodedReceiptDataUrl != null) {
                        showFullScreenOwnPreview = true
                    }
            ) {
                ReceiptPreviewImage(
                    imageSource = encodedReceiptDataUrl ?: receiptPreviewUri.toString(),
                    contentDescription = "Selected payment receipt",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                if (isEncodingReceipt) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }
            }
        }

        errorMsg?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
        }

        Spacer(modifier = Modifier.height(12.dp))
        CyberNeonButton(
            text = "SUBMIT DIAMOND REQUEST",
            onClick = {
                val dm = diamondsInput.toLongOrNull() ?: 0L
                val cleanTid = tidInput.trim()
                val payload = encodedReceiptDataUrl
                when {
                    !paymentSettings.jazzCashEnabled -> errorMsg = "JazzCash deposits are currently disabled."
                    dm < 10L -> errorMsg = "Enter at least 10 Diamonds."
                    cleanTid.length < 4 -> errorMsg = "Enter a valid Transaction ID."
                    isEncodingReceipt -> errorMsg = "Please wait while your receipt image finishes preparing."
                    payload.isNullOrBlank() -> errorMsg = "Please upload your payment receipt image first."
                    else -> {
                        errorMsg = null
                        onSubmit(dm, 0L, cleanTid, "", payload) {
                            SoundEffectsManager.playDiamondChime()
                            sentConfirmation = dm to cleanTid
                            diamondsInput = ""
                            tidInput = ""
                            receiptPreviewUri = null
                            encodedReceiptDataUrl = null
                        }
                    }
                }
            },
            enabled = paymentSettings.jazzCashEnabled && !isBusy && !isEncodingReceipt && !encodedReceiptDataUrl.isNullOrBlank(),
            loading = isBusy || isEncodingReceipt,
            modifier = Modifier.fillMaxWidth(),
            testTag = "submit_deposit_button",
            primaryColor = PremiumGold,
            secondaryColor = NeonViolet
        )
    }

    if (showFullScreenOwnPreview && !encodedReceiptDataUrl.isNullOrBlank()) {
        FullScreenReceiptViewerDialog(
            imageSource = encodedReceiptDataUrl!!,
            title = "RECEIPT PREVIEW",
            subtitle = tidInput.ifBlank { "Selected payment screenshot" },
            onDismiss = { showFullScreenOwnPreview = false }
        )
    }

    sentConfirmation?.let { (sentDiamonds, sentTid) ->
        AlertDialog(
            onDismissRequest = { sentConfirmation = null },
            containerColor = MidnightNavy,
            titleContentColor = SuccessGreen,
            textContentColor = SoftWhite,
            icon = {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Request Sent Successfully",
                    tint = SuccessGreen,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    text = "SUCCESSFULLY SENT!",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Your Diamond request for +$sentDiamonds Diamonds (TID: $sentTid) has been successfully sent to the Admin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftWhite
                    )
                    Text(
                        text = "You will receive a notification with sound as soon as the Admin approves your receipt.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        SoundEffectsManager.playClick()
                        sentConfirmation = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = DeepSpaceBlack),
                    modifier = Modifier.testTag("deposit_success_ok_button")
                ) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun WithdrawalFormCard(
    fCoinBalance: Long,
    winningBalance: Long,
    methods: List<String>,
    isBusy: Boolean,
    onSubmit: (amount: Long, method: String, holder: String, accountNum: String, details: String, sourceCurrency: String) -> Unit
) {
    var sourceCurrency by remember { mutableStateOf("NOVA_COIN") }
    var amountInput by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf(methods.firstOrNull() ?: "JazzCash") }
    var holderName by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val activeBalance = if (sourceCurrency == "NOVA_COIN") fCoinBalance else winningBalance

    HoloGlassCard(accentColor = SuccessGreen) {
        Text("WITHDRAW PKR (1 F COIN = 1 PKR)", style = MaterialTheme.typography.titleSmall, color = SuccessGreen)
        Text(
            text = "F Coins: $fCoinBalance PKR • Winnings: $winningBalance PKR (Min 50)",
            style = MaterialTheme.typography.bodySmall,
            color = MutedSlate
        )
        Spacer(modifier = Modifier.height(10.dp))

        Text("SELECT BALANCE TO WITHDRAW", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = sourceCurrency == "NOVA_COIN",
                onClick = { sourceCurrency = "NOVA_COIN" },
                label = { Text("F Coins ($fCoinBalance PKR)", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("withdraw_source_fcoin")
            )
            FilterChip(
                selected = sourceCurrency == "WINNINGS",
                onClick = { sourceCurrency = "WINNINGS" },
                label = { Text("Winnings ($winningBalance PKR)", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("withdraw_source_winnings")
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            methods.take(3).forEach { method ->
                FilterChip(
                    selected = selectedMethod == method,
                    onClick = { selectedMethod = method },
                    label = { Text(method, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = amountInput,
            onValueChange = { amountInput = it.filter(Char::isDigit) },
            label = { Text("Withdrawal Amount (PKR)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("withdraw_amount_input")
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = holderName,
            onValueChange = { holderName = it },
            label = { Text("Account Holder Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = accountNumber,
            onValueChange = { accountNumber = it },
            label = { Text("$selectedMethod Account / Number") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = details,
            onValueChange = { details = it },
            label = { Text("Additional Details (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        errorMsg?.let {
            Spacer(modifier = Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
        }

        Spacer(modifier = Modifier.height(12.dp))
        CyberNeonButton(
            text = "REQUEST PAYOUT",
            onClick = {
                val amt = amountInput.toLongOrNull() ?: 0L
                when {
                    amt < 50L -> errorMsg = "Minimum withdrawal is 50 PKR."
                    amt > activeBalance -> errorMsg = "Insufficient selected balance ($activeBalance PKR)."
                    holderName.trim().length < 2 -> errorMsg = "Enter account holder name."
                    accountNumber.trim().length < 5 -> errorMsg = "Enter valid account number."
                    else -> {
                        errorMsg = null
                        onSubmit(amt, selectedMethod, holderName, accountNumber, details, sourceCurrency)
                        amountInput = ""
                        details = ""
                    }
                }
            },
            enabled = !isBusy,
            loading = isBusy,
            modifier = Modifier.fillMaxWidth(),
            testTag = "submit_withdrawal_button",
            primaryColor = SuccessGreen,
            secondaryColor = PlasmaBlue
        )
    }
}

@Composable
private fun CouponVaultCard(
    isBusy: Boolean,
    onRedeem: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    HoloGlassCard(accentColor = NeonViolet, secondaryAccent = ElectricCyan) {
        Text("ARENA COUPON VAULT", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
        Text("Redeem coupon codes for F Coins or Diamonds.", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = code,
            onValueChange = { code = it.uppercase() },
            label = { Text("Enter Coupon Code") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("coupon_code_input")
        )
        Spacer(modifier = Modifier.height(12.dp))
        CyberNeonButton(
            text = "REDEEM COUPON",
            onClick = {
                if (code.trim().length >= 3) {
                    onRedeem(code)
                    code = ""
                }
            },
            enabled = code.trim().length >= 3 && !isBusy,
            loading = isBusy,
            modifier = Modifier.fillMaxWidth(),
            testTag = "redeem_coupon_button",
            primaryColor = NeonViolet,
            secondaryColor = ElectricCyan
        )
    }
}

@Composable
fun EmptyStateCard(message: String) {
    HoloGlassCard(accentColor = SubtleBorder) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
    }
}

fun statusColorFor(status: String): Color = when (status.uppercase()) {
    "APPROVED", "PAID", "COMPLETED", "RESOLVED", "ACTIVE" -> SuccessGreen
    "PENDING", "PROCESSING", "IN_REVIEW", "WAITING_FOR_USER" -> PremiumGold
    "REJECTED", "CANCELLED", "BANNED" -> ErrorRed
    else -> ElectricCyan
}
