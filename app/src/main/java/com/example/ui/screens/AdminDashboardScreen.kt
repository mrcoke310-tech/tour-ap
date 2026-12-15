package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.SoundEffectsManager
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class AdminPage(
    val title: String,
    val subtitle: String
) {
    HUB("ADMIN COMMAND CENTER", "Select a dedicated workspace"),
    DEPOSITS("F COIN DEPOSITS", "Receipts & approval queue"),
    WITHDRAWALS("PAYOUT WITHDRAWALS", "Player F Coin cashouts"),
    TOURNAMENTS("MATCH TOURNAMENTS", "Create lobbies, rooms & winners"),
    RESULTS("MATCH RESULTS", "Distribute prizes & clear logs"),
    PLAYERS("PLAYERS & LOOKUP", "Search ID, F Coins & bans"),
    LEADERBOARD("COIN LEADERBOARD", "Top F Coin holders ranked"),
    COUPONS("COUPON VAULT", "Create & manage F Coin codes"),
    CONTENT("EVENTS, NEWS & ADS", "Arena banners & announcements"),
    SUPPORT("SUPPORT INBOX", "Player tickets & replies"),
    SETTINGS("APP & PAYMENT SETTINGS", "JazzCash & global configuration"),
    AUDIT_LOGS("AUDIT LOGS", "Administrative activity trail")
}

@Composable
fun AdminCommandCenterScreen(
    mainViewModel: MainViewModel,
    adminViewModel: AdminViewModel,
    onBack: () -> Unit
) {
    val users by adminViewModel.allUsers.collectAsStateWithLifecycle()
    val deposits by adminViewModel.allDeposits.collectAsStateWithLifecycle()
    val withdrawals by adminViewModel.allWithdrawals.collectAsStateWithLifecycle()
    val tickets by adminViewModel.allTickets.collectAsStateWithLifecycle()
    val coupons by adminViewModel.allCoupons.collectAsStateWithLifecycle()
    val events by adminViewModel.allEvents.collectAsStateWithLifecycle()
    val ads by adminViewModel.allAds.collectAsStateWithLifecycle()
    val results by adminViewModel.allResults.collectAsStateWithLifecycle()
    val auditLogs by adminViewModel.auditLogs.collectAsStateWithLifecycle()
    val isBusy by adminViewModel.isBusy.collectAsStateWithLifecycle()
    val lookedUpSummary by adminViewModel.lookedUpSummary.collectAsStateWithLifecycle()
    val lookupLoading by adminViewModel.lookupLoading.collectAsStateWithLifecycle()
    val lookupError by adminViewModel.lookupError.collectAsStateWithLifecycle()

    val tournamentsState by mainViewModel.tournaments.collectAsStateWithLifecycle()
    val tournaments = (tournamentsState as? com.example.viewmodel.UiState.Success)?.data.orEmpty()
    val news by mainViewModel.news.collectAsStateWithLifecycle()
    val paymentSettings by mainViewModel.paymentSettings.collectAsStateWithLifecycle()
    val appSettings by mainViewModel.appSettings.collectAsStateWithLifecycle()

    var currentPage by remember { mutableStateOf(AdminPage.HUB) }

    BackHandler(enabled = currentPage != AdminPage.HUB) {
        SoundEffectsManager.playClick()
        currentPage = AdminPage.HUB
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Surface(
                color = MidnightNavy.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, PremiumGold.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            SoundEffectsManager.playClick()
                            if (currentPage == AdminPage.HUB) onBack() else currentPage = AdminPage.HUB
                        },
                        modifier = Modifier.testTag("admin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (currentPage == AdminPage.HUB) "Exit Admin Panel" else "Back to Admin Hub",
                            tint = SoftWhite
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(currentPage.title, style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                        Text(
                            if (currentPage == AdminPage.HUB) AuthHelper.AUTHORIZED_ADMIN_EMAIL else currentPage.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                    StatusChip(label = if (currentPage == AdminPage.HUB) "ADMIN" else "HUB", color = PremiumGold)
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentPage) {
                AdminPage.HUB -> AdminHubMenuPage(
                    users = users,
                    tournaments = tournaments,
                    deposits = deposits,
                    withdrawals = withdrawals,
                    tickets = tickets,
                    coupons = coupons,
                    events = events,
                    news = news,
                    ads = ads,
                    results = results,
                    auditLogs = auditLogs,
                    onSelectPage = { page ->
                        SoundEffectsManager.playClick()
                        currentPage = page
                    }
                )
                AdminPage.DEPOSITS -> AdminDepositsTab(
                    deposits = deposits,
                    isBusy = isBusy,
                    onReviewDeposit = adminViewModel::reviewDeposit,
                    onClearAllDeposits = adminViewModel::clearAllDeposits
                )
                AdminPage.WITHDRAWALS -> AdminWithdrawalsTab(
                    withdrawals = withdrawals,
                    isBusy = isBusy,
                    onUpdateWithdrawal = adminViewModel::updateWithdrawal,
                    onClearAllWithdrawals = adminViewModel::clearAllWithdrawals
                )
                AdminPage.TOURNAMENTS -> AdminTournamentsTab(
                    tournaments = tournaments,
                    isBusy = isBusy,
                    observeParticipants = adminViewModel::observeParticipants,
                    observeRoomCredentials = mainViewModel::observeRoomCredentials,
                    onSaveTournament = adminViewModel::saveTournament,
                    onDeleteTournament = adminViewModel::deleteTournament,
                    onRemoveParticipant = adminViewModel::removeParticipant,
                    onDecideWinner = adminViewModel::decideWinner
                )
                AdminPage.RESULTS -> AdminResultsTab(
                    tournaments = tournaments,
                    results = results,
                    isBusy = isBusy,
                    observeParticipants = adminViewModel::observeParticipants,
                    onPublishResult = adminViewModel::publishResult,
                    onClearAllMatchResults = adminViewModel::clearAllMatchResults
                )
                AdminPage.PLAYERS -> AdminPlayersPage(
                    users = users,
                    lookedUpSummary = lookedUpSummary,
                    lookupLoading = lookupLoading,
                    lookupError = lookupError,
                    isBusy = isBusy,
                    onLookupPlayer = adminViewModel::lookupPlayerById,
                    onClearLookup = adminViewModel::clearLookedUpPlayer,
                    onAdjustUser = adminViewModel::adjustUser,
                    onWarnPlayer = adminViewModel::warnPlayer,
                    onBanOrUnbanPlayer = adminViewModel::banOrUnbanPlayer
                )
                AdminPage.LEADERBOARD -> AdminCoinsLeaderboardPage(
                    users = users
                )
                AdminPage.COUPONS -> AdminCouponsPage(
                    coupons = coupons,
                    isBusy = isBusy,
                    onSaveCoupon = adminViewModel::saveCoupon,
                    onToggleCoupon = adminViewModel::toggleCoupon,
                    onDeleteCoupon = adminViewModel::deleteCoupon
                )
                AdminPage.CONTENT -> AdminContentTab(
                    events = events,
                    news = news,
                    ads = ads,
                    isBusy = isBusy,
                    onSaveEvent = adminViewModel::saveEvent,
                    onDeleteEvent = adminViewModel::deleteEvent,
                    onSaveNews = adminViewModel::saveNews,
                    onDeleteNews = adminViewModel::deleteNews,
                    onSaveAd = adminViewModel::saveAd,
                    onDeleteAd = adminViewModel::deleteAd
                )
                AdminPage.SUPPORT -> AdminSupportTab(
                    tickets = tickets,
                    isBusy = isBusy,
                    observeTicketMessages = mainViewModel::observeTicketMessages,
                    onReplyTicket = adminViewModel::replyTicket
                )
                AdminPage.SETTINGS -> AdminSettingsTab(
                    paymentSettings = paymentSettings,
                    appSettings = appSettings,
                    isBusy = isBusy,
                    onSavePaymentSettings = adminViewModel::savePaymentSettings,
                    onSaveAppSettings = adminViewModel::saveAppSettings
                )
                AdminPage.AUDIT_LOGS -> AdminAuditTab(
                    auditLogs = auditLogs,
                    isBusy = isBusy,
                    onClearAllAuditLogs = adminViewModel::clearAllAuditLogs
                )
            }
        }
    }
}

@Composable
private fun AdminHubMenuPage(
    users: List<UserProfile>,
    tournaments: List<Tournament>,
    deposits: List<DiamondRequest>,
    withdrawals: List<WithdrawalRequest>,
    tickets: List<SupportTicket>,
    coupons: List<Coupon>,
    events: List<EventItem>,
    news: List<NewsItem>,
    ads: List<Advertisement>,
    results: List<MatchResult>,
    auditLogs: List<AdminAuditLog>,
    onSelectPage: (AdminPage) -> Unit
) {
    val totalFCoins = remember(users) { users.sumOf { it.novaCoins } }
    val pendingDeposits = remember(deposits) { deposits.count { it.status == "PENDING" } }
    val pendingWithdrawals = remember(withdrawals) { withdrawals.count { it.status in listOf("PENDING", "APPROVED", "PROCESSING") } }
    val openTickets = remember(tickets) { tickets.count { it.status in listOf("OPEN", "IN_REVIEW", "WAITING_FOR_USER") } }
    val activeTours = remember(tournaments) { tournaments.count { it.status !in listOf("COMPLETED", "CANCELLED") } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HoloGlassCard(accentColor = SilverLight, secondaryAccent = ElectricCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("ARENA CIRCULATION", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                        FCoinBadge(amount = totalFCoins, label = "F Coins", coinSize = 28.dp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${users.size} Players", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                        Text("$activeTours Active Matches", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                    }
                }
            }
        }

        item {
            Text(
                text = "OPEN A DEDICATED SECTION",
                style = MaterialTheme.typography.labelLarge,
                color = ElectricCyan
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AdminHubTile(
                    title = "Deposits",
                    subtitle = "JazzCash F Coin proofs",
                    badge = if (pendingDeposits > 0) "$pendingDeposits PENDING" else "${deposits.size} TOTAL",
                    icon = Icons.Filled.ReceiptLong,
                    accent = if (pendingDeposits > 0) PremiumGold else ElectricCyan,
                    modifier = Modifier.weight(1f).testTag("admin_hub_deposits"),
                    onClick = { onSelectPage(AdminPage.DEPOSITS) }
                )
                AdminHubTile(
                    title = "Withdrawals",
                    subtitle = "F Coin cashouts",
                    badge = if (pendingWithdrawals > 0) "$pendingWithdrawals PENDING" else "${withdrawals.size} TOTAL",
                    icon = Icons.Filled.AccountBalanceWallet,
                    accent = if (pendingWithdrawals > 0) ErrorRed else SuccessGreen,
                    modifier = Modifier.weight(1f).testTag("admin_hub_withdrawals"),
                    onClick = { onSelectPage(AdminPage.WITHDRAWALS) }
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AdminHubTile(
                    title = "Tournaments",
                    subtitle = "Matches, rooms & winners",
                    badge = "$activeTours ACTIVE",
                    icon = Icons.Filled.EmojiEvents,
                    accent = NeonViolet,
                    modifier = Modifier.weight(1f).testTag("admin_hub_tournaments"),
                    onClick = { onSelectPage(AdminPage.TOURNAMENTS) }
                )
                AdminHubTile(
                    title = "Match Results",
                    subtitle = "Payouts & standings",
                    badge = "${results.size} LOGGED",
                    icon = Icons.Filled.Scoreboard,
                    accent = SuccessGreen,
                    modifier = Modifier.weight(1f).testTag("admin_hub_results"),
                    onClick = { onSelectPage(AdminPage.RESULTS) }
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AdminHubTile(
                    title = "Players & IDs",
                    subtitle = "Lookup, coins & bans",
                    badge = "${users.size} USERS",
                    icon = Icons.Filled.Group,
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f).testTag("admin_hub_players"),
                    onClick = { onSelectPage(AdminPage.PLAYERS) }
                )
                AdminHubTile(
                    title = "Coupon Vault",
                    subtitle = "F Coin promo codes",
                    badge = "${coupons.count { it.active }} ACTIVE",
                    icon = Icons.Filled.ConfirmationNumber,
                    accent = PremiumGold,
                    modifier = Modifier.weight(1f).testTag("admin_hub_coupons"),
                    onClick = { onSelectPage(AdminPage.COUPONS) }
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AdminHubTile(
                    title = "Events & News",
                    subtitle = "Banners & updates",
                    badge = "${events.size + news.size + ads.size} ITEMS",
                    icon = Icons.Filled.Campaign,
                    accent = PlasmaBlue,
                    modifier = Modifier.weight(1f).testTag("admin_hub_content"),
                    onClick = { onSelectPage(AdminPage.CONTENT) }
                )
                AdminHubTile(
                    title = "Support Inbox",
                    subtitle = "Help tickets & chat",
                    badge = if (openTickets > 0) "$openTickets OPEN" else "${tickets.size} TOTAL",
                    icon = Icons.Filled.SupportAgent,
                    accent = if (openTickets > 0) NeonViolet else ElectricCyan,
                    modifier = Modifier.weight(1f).testTag("admin_hub_support"),
                    onClick = { onSelectPage(AdminPage.SUPPORT) }
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AdminHubTile(
                    title = "App Settings",
                    subtitle = "JazzCash & config",
                    badge = "LIVE",
                    icon = Icons.Filled.Settings,
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f).testTag("admin_hub_settings"),
                    onClick = { onSelectPage(AdminPage.SETTINGS) }
                )
                AdminHubTile(
                    title = "Audit Logs",
                    subtitle = "Action history & clear",
                    badge = "${auditLogs.size} LOGS",
                    icon = Icons.Filled.History,
                    accent = MutedSlate,
                    modifier = Modifier.weight(1f).testTag("admin_hub_audit"),
                    onClick = { onSelectPage(AdminPage.AUDIT_LOGS) }
                )
            }
        }

        item {
            AdminHubTile(
                title = "F Coin Leaderboard",
                subtitle = "Top coin holders ranked by F Coins",
                badge = "${users.size} RANKED",
                icon = Icons.Filled.Leaderboard,
                accent = PremiumGold,
                modifier = Modifier.fillMaxWidth().testTag("admin_hub_leaderboard"),
                onClick = { onSelectPage(AdminPage.LEADERBOARD) }
            )
        }
    }
}

@Composable
private fun AdminHubTile(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    HoloGlassCard(
        modifier = modifier.heightIn(min = 122.dp),
        accentColor = accent,
        secondaryAccent = MidnightNavy,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(26.dp))
                StatusChip(label = badge, color = accent)
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = SoftWhite, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
        }
    }
}

@Composable
private fun AdminTournamentsTab(
    tournaments: List<Tournament>,
    isBusy: Boolean,
    observeParticipants: (String) -> Flow<List<TournamentParticipant>>,
    observeRoomCredentials: (String) -> Flow<RoomSecret?>,
    onSaveTournament: (
        String?, String, String, String, String, Long, Long, Long, Long,
        String, String, Long, String, String, String, String, String, String, String, () -> Unit
    ) -> Unit,
    onDeleteTournament: (String, String) -> Unit,
    onRemoveParticipant: (Tournament, TournamentParticipant, String) -> Unit,
    onDecideWinner: (Tournament, TournamentParticipant, String, Long, Long, Long, String, () -> Unit) -> Unit
) {
    var editingTournament by remember { mutableStateOf<Tournament?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var participantsFor by remember { mutableStateOf<Tournament?>(null) }
    var decideWinnerFor by remember { mutableStateOf<Tournament?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CyberNeonButton(
                text = "+ CREATE NEW TOURNAMENT",
                onClick = { showCreateDialog = true },
                modifier = Modifier.fillMaxWidth(),
                testTag = "admin_create_tournament_button",
                primaryColor = ElectricCyan,
                secondaryColor = NeonViolet
            )
        }
        items(tournaments, key = { it.id }) { t ->
            val secret by remember(t.id) { observeRoomCredentials(t.id) }.collectAsStateWithLifecycle(initialValue = null)
            HoloGlassCard(accentColor = ElectricCyan, secondaryAccent = NeonViolet) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t.title, style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                        Text(
                            "${t.mapName} • ${t.teamSizeType} • ${t.joinedPlayers}/${t.maxPlayers} • Fee: ${t.entryFee} F Coins",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                        Text(
                            "${t.matchDate} at ${t.matchTime} • ${if (secret != null) "Room Set" else "Room Pending"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (secret != null) SuccessGreen else PremiumGold
                        )
                        if (t.winnerIgn.isNotBlank()) {
                            Text(
                                "Winner: ${t.winnerIgn}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PremiumGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    StatusChip(label = t.statusEnum.label, color = if (t.status == "LIVE") ErrorRed else ElectricCyan)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CyberOutlinedButton(
                        text = "EDIT / ROOM",
                        onClick = { editingTournament = t },
                        modifier = Modifier.weight(1f)
                    )
                    CyberOutlinedButton(
                        text = "PLAYERS (${t.joinedPlayers})",
                        onClick = { participantsFor = t },
                        accentColor = ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        SoundEffectsManager.playClick()
                        onDeleteTournament(t.id, "Removed by admin")
                    }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete tournament", tint = ErrorRed)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                CyberNeonButton(
                    text = if (t.winnerUserId.isBlank()) "DECIDE WINNER" else "UPDATE WINNER (${t.winnerIgn})",
                    onClick = { decideWinnerFor = t },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "admin_decide_winner_${t.id}",
                    primaryColor = PremiumGold,
                    secondaryColor = NeonViolet
                )
            }
        }
    }

    if (showCreateDialog || editingTournament != null) {
        val secretFlow = editingTournament?.let { observeRoomCredentials(it.id) }
        val existingSecret by (secretFlow?.collectAsStateWithLifecycle(initialValue = null)
            ?: remember { mutableStateOf(null) })

        TournamentEditorDialog(
            existing = editingTournament,
            existingSecret = existingSecret,
            isBusy = isBusy,
            onSave = { title, mode, map, team, fee, prize, kill, maxP, date, time, tsMillis, status, rules, thumb, rId, rPass, rOpen, rInstr ->
                onSaveTournament(
                    editingTournament?.id, title, mode, map, team, fee, prize, kill, maxP,
                    date, time, tsMillis, status, rules, thumb, rId, rPass, rOpen, rInstr
                ) {
                    showCreateDialog = false
                    editingTournament = null
                }
            },
            onDismiss = {
                showCreateDialog = false
                editingTournament = null
            }
        )
    }

    participantsFor?.let { tour ->
        val players by observeParticipants(tour.id).collectAsStateWithLifecycle(initialValue = emptyList())
        Dialog(onDismissRequest = { participantsFor = null }) {
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
                Text("PARTICIPANTS — ${tour.title}", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                Spacer(modifier = Modifier.height(8.dp))
                if (players.isEmpty()) {
                    Text("No players registered yet.", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(players, key = { it.id }) { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${p.freeFireIgn} (UID: ${p.freeFireUid})", style = MaterialTheme.typography.bodyMedium, color = SoftWhite)
                                    Text("${p.status} • Paid ${p.feePaid} F Coins", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                                }
                                if (p.status == "REGISTERED") {
                                    TextButton(onClick = {
                                        SoundEffectsManager.playClick()
                                        onRemoveParticipant(tour, p, "Removed & refunded by admin")
                                    }) {
                                        Text("REFUND", color = ErrorRed)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                CyberNeonButton(text = "CLOSE", onClick = { participantsFor = null }, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    decideWinnerFor?.let { tour ->
        val players by observeParticipants(tour.id).collectAsStateWithLifecycle(initialValue = emptyList())
        DecideWinnerDialog(
            tournament = tour,
            participants = players.filter { it.status == "REGISTERED" },
            isBusy = isBusy,
            onConfirmWinner = { participant, winnerTitle, prizeAmount, kills, points, note ->
                onDecideWinner(tour, participant, winnerTitle, prizeAmount, kills, points, note) {
                    SoundEffectsManager.playVictoryFanfare()
                    decideWinnerFor = null
                }
            },
            onDismiss = { decideWinnerFor = null }
        )
    }
}

@Composable
private fun DecideWinnerDialog(
    tournament: Tournament,
    participants: List<TournamentParticipant>,
    isBusy: Boolean,
    onConfirmWinner: (TournamentParticipant, String, Long, Long, Long, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedParticipant by remember(participants) { mutableStateOf(participants.firstOrNull()) }
    var prizeCoins by remember(tournament.id) { mutableStateOf(tournament.prizePool.toString()) }
    var kills by remember { mutableStateOf("8") }
    var note by remember { mutableStateOf("Official Match Winner") }

    Dialog(onDismissRequest = onDismiss) {
        HoloGlassCard(accentColor = PremiumGold, secondaryAccent = SuccessGreen) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("SELECT WINNER — ${tournament.title}", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                Text(
                    "Select the winning player to mark this tournament Completed and credit their F Coin prize.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
                if (participants.isEmpty()) {
                    Text("No registered participants in this tournament yet.", style = MaterialTheme.typography.bodyMedium, color = ErrorRed)
                } else {
                    Text("SELECT WINNING PLAYER", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(participants, key = { it.id }) { p ->
                            FilterChip(
                                selected = selectedParticipant?.id == p.id,
                                onClick = {
                                    SoundEffectsManager.playClick()
                                    selectedParticipant = p
                                },
                                label = { Text("${p.freeFireIgn} (${p.freeFireUid})") }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = prizeCoins,
                            onValueChange = { prizeCoins = it.filter(Char::isDigit) },
                            label = { Text("Prize (F Coins)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = kills,
                            onValueChange = { kills = it.filter(Char::isDigit) },
                            label = { Text("Kills") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Admin Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CyberOutlinedButton(text = "CANCEL", onClick = onDismiss, modifier = Modifier.weight(1f))
                    CyberNeonButton(
                        text = "CONFIRM WINNER",
                        onClick = {
                            selectedParticipant?.let { p ->
                                onConfirmWinner(
                                    p,
                                    "",
                                    prizeCoins.toLongOrNull() ?: 0L,
                                    kills.toLongOrNull() ?: 0L,
                                    0L,
                                    note
                                )
                            }
                        },
                        enabled = !isBusy && selectedParticipant != null,
                        loading = isBusy,
                        modifier = Modifier.weight(1f),
                        testTag = "confirm_decide_winner_button",
                        primaryColor = PremiumGold,
                        secondaryColor = SuccessGreen
                    )
                }
            }
        }
    }
}

private fun parse12hComponents(rawTime: String): Triple<Int, Int, String> {
    val match = Regex("(\\d{1,2}):(\\d{2})\\s*(AM|PM)?", RegexOption.IGNORE_CASE).find(rawTime.trim())
    if (match != null) {
        val hRaw = match.groupValues[1].toIntOrNull() ?: 9
        val mRaw = (match.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
        val amPmGroup = match.groupValues[3].uppercase()
        return if (amPmGroup == "AM" || amPmGroup == "PM") {
            Triple(hRaw.coerceIn(1, 12), mRaw, amPmGroup)
        } else {
            val amPm = if (hRaw >= 12) "PM" else "AM"
            val h12 = when {
                hRaw == 0 -> 12
                hRaw > 12 -> hRaw - 12
                else -> hRaw
            }.coerceIn(1, 12)
            Triple(h12, mRaw, amPm)
        }
    }
    return Triple(9, 0, "PM")
}

private fun buildMatchTimestampMillis(dateStr: String, hour12: Int, minute: Int, amPm: String): Long {
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr.trim()) ?: Date()
        val cal = Calendar.getInstance().apply {
            time = parsed
            val h24 = when {
                amPm == "AM" && hour12 == 12 -> 0
                amPm == "AM" -> hour12
                amPm == "PM" && hour12 == 12 -> 12
                else -> hour12 + 12
            }
            set(Calendar.HOUR_OF_DAY, h24)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        cal.timeInMillis
    } catch (_: Throwable) {
        System.currentTimeMillis() + 3_600_000L
    }
}

@Composable
private fun TournamentEditorDialog(
    existing: Tournament?,
    existingSecret: RoomSecret?,
    isBusy: Boolean,
    onSave: (String, String, String, String, Long, Long, Long, Long, String, String, Long, String, String, String, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val initialTime = remember(existing?.id) { parse12hComponents(existing?.matchTime ?: "09:00 PM") }

    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var mode by remember(existing?.id) { mutableStateOf(existing?.gameMode ?: "Battle Royale") }
    var map by remember(existing?.id) { mutableStateOf(existing?.mapName ?: "Bermuda") }
    var teamSize by remember(existing?.id) { mutableStateOf(existing?.teamSizeType ?: "SOLO") }
    var entryFee by remember(existing?.id) { mutableStateOf((existing?.entryFee ?: 50L).toString()) }
    var prizePool by remember(existing?.id) { mutableStateOf((existing?.prizePool ?: 1500L).toString()) }
    var maxPlayers by remember(existing?.id) { mutableStateOf((existing?.maxPlayers ?: 48L).toString()) }
    var matchDate by remember(existing?.id) { mutableStateOf(existing?.matchDate?.ifBlank { todayStr } ?: todayStr) }
    var hour12 by remember(existing?.id) { mutableIntStateOf(initialTime.first) }
    var minute by remember(existing?.id) { mutableIntStateOf(initialTime.second) }
    var amPm by remember(existing?.id) { mutableStateOf(initialTime.third) }
    var status by remember(existing?.id) { mutableStateOf(existing?.status ?: "UPCOMING") }
    var rules by remember(existing?.id) { mutableStateOf(existing?.rules ?: "No hacks or emulators. Follow slot rules.") }
    var roomId by remember(existingSecret?.roomId) { mutableStateOf(existingSecret?.roomId ?: "") }
    var roomPassword by remember(existingSecret?.roomPassword) { mutableStateOf(existingSecret?.roomPassword ?: "") }
    var roomOpening by remember(existingSecret?.openingTime) { mutableStateOf(existingSecret?.openingTime ?: "08:45 PM") }
    var roomInstructions by remember(existingSecret?.instructions) { mutableStateOf(existingSecret?.instructions ?: "Join 10 mins early.") }

    val formatted12hTime = remember(hour12, minute, amPm) {
        String.format(Locale.US, "%02d:%02d %s", hour12, minute, amPm)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        HoloGlassCard(
            modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(max = 680.dp),
            accentColor = ElectricCyan,
            secondaryAccent = NeonViolet
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (existing == null) "CREATE TOURNAMENT" else "EDIT TOURNAMENT", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("tour_title_input"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mode, onValueChange = { mode = it }, label = { Text("Mode") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = map, onValueChange = { map = it }, label = { Text("Map (Bermuda/Purgatory)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("SOLO", "DUO", "SQUAD").forEach { t ->
                        FilterChip(
                            selected = teamSize == t,
                            onClick = {
                                SoundEffectsManager.playClick()
                                teamSize = t
                            },
                            label = { Text(t) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = entryFee, onValueChange = { entryFee = it.filter(Char::isDigit) }, label = { Text("Entry Fee (F Coins)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = prizePool, onValueChange = { prizePool = it.filter(Char::isDigit) }, label = { Text("Prize Pool (F Coins)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = maxPlayers,
                    onValueChange = { maxPlayers = it.filter(Char::isDigit) },
                    label = { Text("Max Slots") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = matchDate,
                    onValueChange = { matchDate = it },
                    label = { Text("Match Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // 12-Hour Interactive Time Picker
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MidnightNavy,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("MATCH TIME (12-HOUR)", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                            Text(formatted12hTime, style = MaterialTheme.typography.titleMedium, color = PremiumGold, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { SoundEffectsManager.playClick(); hour12 = if (hour12 <= 1) 12 else hour12 - 1 },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease hour", tint = SoftWhite)
                                }
                                Text(String.format(Locale.US, "%02d h", hour12), style = MaterialTheme.typography.titleSmall, color = SoftWhite)
                                IconButton(
                                    onClick = { SoundEffectsManager.playClick(); hour12 = if (hour12 >= 12) 1 else hour12 + 1 },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase hour", tint = SoftWhite)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { SoundEffectsManager.playClick(); minute = if (minute < 5) 55 else minute - 5 },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease minute", tint = SoftWhite)
                                }
                                Text(String.format(Locale.US, "%02d m", minute), style = MaterialTheme.typography.titleSmall, color = SoftWhite)
                                IconButton(
                                    onClick = { SoundEffectsManager.playClick(); minute = (minute + 5) % 60 },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase minute", tint = SoftWhite)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("AM", "PM").forEach { period ->
                                FilterChip(
                                    selected = amPm == period,
                                    onClick = { SoundEffectsManager.playClick(); amPm = period },
                                    label = { Text(period) },
                                    modifier = Modifier.testTag("time_period_${period.lowercase()}")
                                )
                            }
                            listOf(0, 15, 30, 45).forEach { m ->
                                FilterChip(
                                    selected = minute == m,
                                    onClick = { SoundEffectsManager.playClick(); minute = m },
                                    label = { Text(String.format(Locale.US, ":%02d", m), style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                Text("MATCH STATUS", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TournamentStatus.entries) { s ->
                        FilterChip(
                            selected = status == s.name,
                            onClick = { SoundEffectsManager.playClick(); status = s.name },
                            label = { Text(s.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(value = rules, onValueChange = { rules = it }, label = { Text("Rules") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                HorizontalDivider(color = ElevatedNavy)
                Text("PROTECTED ROOM CREDENTIALS", style = MaterialTheme.typography.labelLarge, color = PremiumGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = roomId, onValueChange = { roomId = it }, label = { Text("Room ID") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = roomPassword, onValueChange = { roomPassword = it }, label = { Text("Password") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = roomOpening, onValueChange = { roomOpening = it }, label = { Text("Opening Time (12h e.g. 08:45 PM)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = roomInstructions, onValueChange = { roomInstructions = it }, label = { Text("Room Instructions") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CyberOutlinedButton(text = "CANCEL", onClick = onDismiss, modifier = Modifier.weight(1f))
                    CyberNeonButton(
                        text = "SAVE MATCH",
                        onClick = {
                            SoundEffectsManager.playSuccess()
                            val thumb = if (map.contains("purgatory", ignoreCase = true)) "purgatory" else if (map.contains("bermuda", ignoreCase = true)) "bermuda" else "arena"
                            val tsMillis = buildMatchTimestampMillis(matchDate, hour12, minute, amPm)
                            onSave(
                                title, mode, map, teamSize,
                                entryFee.toLongOrNull() ?: 0L, prizePool.toLongOrNull() ?: 0L,
                                0L, maxPlayers.toLongOrNull() ?: 48L,
                                matchDate, formatted12hTime, tsMillis, status, rules, thumb,
                                roomId, roomPassword, roomOpening, roomInstructions
                            )
                        },
                        enabled = !isBusy && title.trim().length >= 3,
                        loading = isBusy,
                        modifier = Modifier.weight(1f),
                        testTag = "save_tournament_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminResultsTab(
    tournaments: List<Tournament>,
    results: List<MatchResult>,
    isBusy: Boolean,
    observeParticipants: (String) -> Flow<List<TournamentParticipant>>,
    onPublishResult: (Tournament, TournamentParticipant, Long, Long, Long, Long, String, () -> Unit) -> Unit,
    onClearAllMatchResults: () -> Unit
) {
    var selectedTournament by remember { mutableStateOf<Tournament?>(tournaments.firstOrNull()) }
    val participantsFlow = remember(selectedTournament?.id) {
        selectedTournament?.let { observeParticipants(it.id) }
    }
    val participants by (participantsFlow?.collectAsStateWithLifecycle(initialValue = emptyList())
        ?: remember { mutableStateOf(emptyList()) })
    var selectedParticipant by remember { mutableStateOf<TournamentParticipant?>(null) }
    var placement by remember { mutableStateOf("1") }
    var kills by remember { mutableStateOf("5") }
    var points by remember { mutableStateOf("25") }
    var winningAmount by remember { mutableStateOf("500") }
    var note by remember { mutableStateOf("Booyah Champion") }
    var confirmPayout by remember { mutableStateOf(false) }
    var confirmClearResults by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HoloGlassCard(accentColor = SuccessGreen, secondaryAccent = ElectricCyan) {
                Text("PUBLISH RESULT & CREDIT F COINS", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(tournaments, key = { it.id }) { tour ->
                        FilterChip(
                            selected = selectedTournament?.id == tour.id,
                            onClick = {
                                SoundEffectsManager.playClick()
                                selectedTournament = tour
                                selectedParticipant = null
                            },
                            label = { Text(tour.title, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                val registered = participants.filter { it.status == "REGISTERED" }
                if (registered.isEmpty()) {
                    Text("No registered participants in selected match.", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(registered, key = { it.id }) { p ->
                            FilterChip(
                                selected = selectedParticipant?.id == p.id,
                                onClick = {
                                    SoundEffectsManager.playClick()
                                    selectedParticipant = p
                                },
                                label = { Text("${p.freeFireIgn} (${p.freeFireUid})") }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = placement, onValueChange = { placement = it.filter(Char::isDigit) }, label = { Text("Rank #") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = kills, onValueChange = { kills = it.filter(Char::isDigit) }, label = { Text("Kills") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = points, onValueChange = { points = it.filter(Char::isDigit) }, label = { Text("Points") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = winningAmount, onValueChange = { winningAmount = it.filter(Char::isDigit) }, label = { Text("Payout (F Coins)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Result Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                CyberNeonButton(
                    text = "PREVIEW & DISTRIBUTE F COINS",
                    onClick = { confirmPayout = true },
                    enabled = !isBusy && selectedTournament != null && selectedParticipant != null,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "preview_distribute_prize_button",
                    primaryColor = SuccessGreen,
                    secondaryColor = ElectricCyan
                )
            }
        }

        if (results.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("PUBLISHED MATCH RESULTS (${results.size})", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    TextButton(
                        onClick = {
                            SoundEffectsManager.playClick()
                            confirmClearResults = true
                        },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("admin_clear_all_results_button")
                    ) {
                        Text("CLEAR ALL", color = ErrorRed, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        items(results, key = { it.id }) { r ->
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = SuccessGreen) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("${r.freeFireIgn} • #${r.placement}", style = MaterialTheme.typography.titleSmall, color = SoftWhite)
                        Text("${r.tournamentTitle} • ${r.kills} Kills • ${r.pointsEarned} Pts", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                    }
                    Text("+${r.winningAmount} F Coins", style = MaterialTheme.typography.titleSmall, color = SuccessGreen, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (confirmPayout && selectedTournament != null && selectedParticipant != null) {
        AlertDialog(
            onDismissRequest = { confirmPayout = false },
            containerColor = MidnightNavy,
            title = { Text("Confirm F Coin Prize", color = SuccessGreen) },
            text = {
                Text(
                    "Credit ${winningAmount.toLongOrNull() ?: 0L} F Coins to ${selectedParticipant?.freeFireIgn} " +
                        "(Rank #${placement.toLongOrNull() ?: 1L}, ${kills.toLongOrNull() ?: 0L} kills) in ${selectedTournament?.title}? " +
                        "This updates their F Coin Wallet, Ranks, Notifications, and Audit Log atomically.",
                    color = SoftWhite
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        SoundEffectsManager.playCoinChime()
                        onPublishResult(
                            selectedTournament!!,
                            selectedParticipant!!,
                            placement.toLongOrNull() ?: 1L,
                            kills.toLongOrNull() ?: 0L,
                            points.toLongOrNull() ?: 0L,
                            winningAmount.toLongOrNull() ?: 0L,
                            note
                        ) { confirmPayout = false }
                    },
                    enabled = !isBusy
                ) { Text("CONFIRM PAYOUT") }
            },
            dismissButton = {
                TextButton(onClick = {
                    SoundEffectsManager.playClick()
                    confirmPayout = false
                }) { Text("Cancel", color = MutedSlate) }
            }
        )
    }

    if (confirmClearResults) {
        AlertDialog(
            onDismissRequest = { confirmClearResults = false },
            containerColor = MidnightNavy,
            title = { Text("Clear All Match Results?", color = ErrorRed) },
            text = { Text("This deletes published match result records from the history list.", color = SoftWhite) },
            confirmButton = {
                Button(
                    onClick = {
                        SoundEffectsManager.playSuccess()
                        confirmClearResults = false
                        onClearAllMatchResults()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = SoftWhite)
                ) { Text("CLEAR ALL") }
            },
            dismissButton = {
                TextButton(onClick = {
                    SoundEffectsManager.playClick()
                    confirmClearResults = false
                }) { Text("Cancel", color = MutedSlate) }
            }
        )
    }
}
