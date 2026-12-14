package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
    val lookedUpPlayer by adminViewModel.lookedUpPlayer.collectAsStateWithLifecycle()
    val lookupLoading by adminViewModel.lookupLoading.collectAsStateWithLifecycle()
    val lookupError by adminViewModel.lookupError.collectAsStateWithLifecycle()

    val tournamentsState by mainViewModel.tournaments.collectAsStateWithLifecycle()
    val tournaments = (tournamentsState as? com.example.viewmodel.UiState.Success)?.data.orEmpty()
    val news by mainViewModel.news.collectAsStateWithLifecycle()
    val paymentSettings by mainViewModel.paymentSettings.collectAsStateWithLifecycle()
    val appSettings by mainViewModel.appSettings.collectAsStateWithLifecycle()

    val bottomTabs = remember {
        listOf(
            Triple("Overview", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
            Triple("Matches", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
            Triple("Finance", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
            Triple("VIP / ID", Icons.Filled.WorkspacePremium, Icons.Outlined.WorkspacePremium),
            Triple("More", Icons.Filled.Tune, Icons.Outlined.Tune)
        )
    }
    var selectedBottomTab by remember { mutableIntStateOf(0) }
    var overviewSubTab by remember { mutableIntStateOf(0) }
    var matchesSubTab by remember { mutableIntStateOf(0) }
    var financeSubTab by remember { mutableIntStateOf(0) }
    var moreSubTab by remember { mutableIntStateOf(0) }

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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit Admin Panel", tint = SoftWhite)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ADMIN COMMAND CENTER", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                        Text(AuthHelper.AUTHORIZED_ADMIN_EMAIL, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    }
                    StatusChip(label = "ADMIN", color = PremiumGold)
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MidnightNavy.copy(alpha = 0.96f),
                contentColor = SoftWhite
            ) {
                bottomTabs.forEachIndexed { idx, (label, selIcon, unselIcon) ->
                    val selected = selectedBottomTab == idx
                    NavigationBarItem(
                        selected = selected,
                        onClick = { selectedBottomTab = idx },
                        icon = {
                            Icon(
                                imageVector = if (selected) selIcon else unselIcon,
                                contentDescription = label
                            )
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = PremiumGold,
                            selectedTextColor = PremiumGold,
                            unselectedIconColor = MutedSlate,
                            unselectedTextColor = MutedSlate,
                            indicatorColor = PremiumGold.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier.testTag("admin_bottom_tab_${idx}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedBottomTab) {
                0 -> {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(selected = overviewSubTab == 0, onClick = { overviewSubTab = 0 }, label = { Text("Dashboard") })
                        FilterChip(selected = overviewSubTab == 1, onClick = { overviewSubTab = 1 }, label = { Text("Audit Logs") })
                    }
                    if (overviewSubTab == 0) {
                        AdminOverviewTab(
                            users = users,
                            tournaments = tournaments,
                            deposits = deposits,
                            withdrawals = withdrawals,
                            tickets = tickets,
                            results = results,
                            onJumpToDeposits = { selectedBottomTab = 2; financeSubTab = 0 },
                            onJumpToWithdrawals = { selectedBottomTab = 2; financeSubTab = 1 },
                            onJumpToTournaments = { selectedBottomTab = 1; matchesSubTab = 0 },
                            onJumpToTickets = { selectedBottomTab = 4; moreSubTab = 1 }
                        )
                    } else {
                        AdminAuditTab(auditLogs)
                    }
                }
                1 -> {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(selected = matchesSubTab == 0, onClick = { matchesSubTab = 0 }, label = { Text("Tournaments") })
                        FilterChip(selected = matchesSubTab == 1, onClick = { matchesSubTab = 1 }, label = { Text("Match Results") })
                    }
                    if (matchesSubTab == 0) {
                        AdminTournamentsTab(
                            tournaments = tournaments,
                            isBusy = isBusy,
                            observeParticipants = adminViewModel::observeParticipants,
                            observeRoomCredentials = mainViewModel::observeRoomCredentials,
                            onSaveTournament = adminViewModel::saveTournament,
                            onDeleteTournament = adminViewModel::deleteTournament,
                            onRemoveParticipant = adminViewModel::removeParticipant,
                            onDecideWinner = adminViewModel::decideWinner
                        )
                    } else {
                        AdminResultsTab(
                            tournaments = tournaments,
                            results = results,
                            isBusy = isBusy,
                            observeParticipants = adminViewModel::observeParticipants,
                            onPublishResult = adminViewModel::publishResult
                        )
                    }
                }
                2 -> {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(selected = financeSubTab == 0, onClick = { financeSubTab = 0 }, label = { Text("Deposits (${deposits.count { it.status == "PENDING" }})") })
                        FilterChip(selected = financeSubTab == 1, onClick = { financeSubTab = 1 }, label = { Text("Withdrawals (${withdrawals.count { it.status == "PENDING" }})") })
                    }
                    if (financeSubTab == 0) {
                        AdminDepositsTab(deposits, isBusy, adminViewModel::reviewDeposit)
                    } else {
                        AdminWithdrawalsTab(withdrawals, isBusy, adminViewModel::updateWithdrawal)
                    }
                }
                3 -> {
                    AdminVipLookupTab(
                        lookedUpPlayer = lookedUpPlayer,
                        lookupLoading = lookupLoading,
                        lookupError = lookupError,
                        isBusy = isBusy,
                        onLookupPlayer = adminViewModel::lookupPlayerById,
                        onClearLookup = adminViewModel::clearLookedUpPlayer,
                        onGrantOrRevokeVip = adminViewModel::grantOrRevokeVip,
                        onWarnPlayer = adminViewModel::warnPlayer,
                        onBanOrUnbanPlayer = adminViewModel::banOrUnbanPlayer
                    )
                }
                4 -> {
                    LazyRow(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val moreItems = listOf("Content", "Support", "Settings", "Users")
                        items(moreItems.indices.toList()) { idx ->
                            FilterChip(
                                selected = moreSubTab == idx,
                                onClick = { moreSubTab = idx },
                                label = { Text(moreItems[idx]) },
                                modifier = Modifier.testTag("admin_tab_${moreItems[idx].lowercase()}")
                            )
                        }
                    }
                    when (moreSubTab) {
                        0 -> AdminContentTab(
                            coupons = coupons,
                            events = events,
                            news = news,
                            ads = ads,
                            isBusy = isBusy,
                            onSaveCoupon = adminViewModel::saveCoupon,
                            onToggleCoupon = adminViewModel::toggleCoupon,
                            onDeleteCoupon = adminViewModel::deleteCoupon,
                            onSaveEvent = adminViewModel::saveEvent,
                            onDeleteEvent = adminViewModel::deleteEvent,
                            onSaveNews = adminViewModel::saveNews,
                            onDeleteNews = adminViewModel::deleteNews,
                            onSaveAd = adminViewModel::saveAd,
                            onDeleteAd = adminViewModel::deleteAd
                        )
                        1 -> AdminSupportTab(
                            tickets = tickets,
                            isBusy = isBusy,
                            observeTicketMessages = mainViewModel::observeTicketMessages,
                            onReplyTicket = adminViewModel::replyTicket
                        )
                        2 -> AdminSettingsTab(
                            paymentSettings = paymentSettings,
                            appSettings = appSettings,
                            isBusy = isBusy,
                            onSavePaymentSettings = adminViewModel::savePaymentSettings,
                            onSaveAppSettings = adminViewModel::saveAppSettings
                        )
                        else -> AdminUsersTab(users, isBusy, adminViewModel::adjustUser)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    users: List<UserProfile>,
    tournaments: List<Tournament>,
    deposits: List<DiamondRequest>,
    withdrawals: List<WithdrawalRequest>,
    tickets: List<SupportTicket>,
    results: List<MatchResult>,
    onJumpToDeposits: () -> Unit,
    onJumpToWithdrawals: () -> Unit,
    onJumpToTournaments: () -> Unit,
    onJumpToTickets: () -> Unit
) {
    val totalNova = remember(users) { users.sumOf { it.novaCoins } }
    val totalDiamonds = remember(users) { users.sumOf { it.diamonds } }
    val totalWinnings = remember(users) { users.sumOf { it.winningBalance } }
    val vipCount = remember(users) { users.count { it.hasValidVip() } }
    val pendingDeposits = remember(deposits) { deposits.count { it.status == "PENDING" } }
    val pendingWithdrawals = remember(withdrawals) { withdrawals.count { it.status in listOf("PENDING", "APPROVED", "PROCESSING") } }
    val openTickets = remember(tickets) { tickets.count { it.status in listOf("OPEN", "IN_REVIEW", "WAITING_FOR_USER") } }
    val activeTours = remember(tournaments) { tournaments.count { it.status !in listOf("COMPLETED", "CANCELLED") } }
    val ongoingTours = remember(tournaments) { tournaments.count { it.status == "LIVE" } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
                Text("PENDING ACTION QUEUE", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CyberOutlinedButton(
                        text = "DEPOSITS ($pendingDeposits)",
                        onClick = onJumpToDeposits,
                        accentColor = if (pendingDeposits > 0) PremiumGold else MutedSlate,
                        modifier = Modifier.weight(1f)
                    )
                    CyberOutlinedButton(
                        text = "PAYOUTS ($pendingWithdrawals)",
                        onClick = onJumpToWithdrawals,
                        accentColor = if (pendingWithdrawals > 0) ErrorRed else MutedSlate,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CyberOutlinedButton(
                        text = "MATCHES ($ongoingTours ONGOING)",
                        onClick = onJumpToTournaments,
                        accentColor = ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                    CyberOutlinedButton(
                        text = "TICKETS ($openTickets)",
                        onClick = onJumpToTickets,
                        accentColor = if (openTickets > 0) NeonViolet else MutedSlate,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiCard("USERS", "${users.size}", "$vipCount VIP", ElectricCyan, Modifier.weight(1f))
                AdminKpiCard("TOURNAMENTS", "${tournaments.size}", "$activeTours active", NeonViolet, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiCard("PENDING DEPOSITS", "$pendingDeposits", "JazzCash queue", PremiumGold, Modifier.weight(1f))
                AdminKpiCard("PENDING PAYOUTS", "$pendingWithdrawals", "Withdrawals", ErrorRed, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiCard("OPEN TICKETS", "$openTickets", "${tickets.size} total", ElectricCyan, Modifier.weight(1f))
                AdminKpiCard("MATCH RESULTS", "${results.size}", "Verified payouts", SuccessGreen, Modifier.weight(1f))
            }
        }
        item {
            HoloGlassCard(accentColor = ElectricCyan, secondaryAccent = PremiumGold) {
                Text("ECONOMY TELEMETRY", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                Spacer(modifier = Modifier.height(10.dp))
                val maxEconomy = maxOf(totalNova, totalDiamonds, totalWinnings, 1L).toFloat()
                EconomyBarChart(
                    items = listOf(
                        Triple("F Coins (1:1 PKR)", totalNova, SilverLight),
                        Triple("Diamonds", totalDiamonds, PremiumGold),
                        Triple("Winnings PKR", totalWinnings, SuccessGreen)
                    ),
                    maxVal = maxEconomy
                )
            }
        }
    }
}

@Composable
private fun AdminKpiCard(title: String, value: String, subtitle: String, color: Color, modifier: Modifier) {
    HoloGlassCard(modifier = modifier, accentColor = color, secondaryAccent = MidnightNavy) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SoftWhite)
    }
}

@Composable
private fun EconomyBarChart(items: List<Triple<String, Long, Color>>, maxVal: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { (label, amount, color) ->
            val ratio = (amount.toFloat() / maxVal).coerceIn(0.06f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, style = MaterialTheme.typography.bodySmall, color = SoftWhite)
                    Text("$amount", style = MaterialTheme.typography.labelLarge, color = color)
                }
                Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                    drawRoundRect(
                        color = ElevatedNavy,
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    drawRoundRect(
                        color = color,
                        topLeft = Offset.Zero,
                        size = Size(size.width * ratio, size.height),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }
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
        String?, String, String, String, String, String, Long, Long, Long, Long,
        String, String, Long, String, String, Boolean, Long, String, String, String, String, String, () -> Unit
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
                            "${t.mapName} • ${t.teamSizeType} • ${t.joinedPlayers}/${t.maxPlayers} • Fee: ${t.entryFee} ${if (t.entryCurrency == "NOVA_COIN") "COINS" else "DM"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                        Text(
                            "${t.matchDate} at ${t.matchTime} • ${if (secret != null) "Room Set" else "Room Pending"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (secret != null) SuccessGreen else PremiumGold
                        )
                        if (t.winnerTitle.isNotBlank()) {
                            Text(
                                "Winner: ${t.winnerIgn} (${t.winnerTitle})",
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
                    IconButton(onClick = { onDeleteTournament(t.id, "Removed by admin") }) {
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
            onSave = { title, mode, map, team, cur, fee, prize, kill, maxP, date, time, tsMillis, status, rules, vipOnly, vipDisc, thumb, rId, rPass, rOpen, rInstr ->
                onSaveTournament(
                    editingTournament?.id, title, mode, map, team, cur, fee, prize, kill, maxP,
                    date, time, tsMillis, status, rules, vipOnly, vipDisc, thumb, rId, rPass, rOpen, rInstr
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
                                    Text("${p.status} • Paid ${p.feePaid} ${p.currencyUsed}", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                                }
                                if (p.status == "REGISTERED") {
                                    TextButton(onClick = { onRemoveParticipant(tour, p, "Removed & refunded by admin") }) {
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
    var winnerTitle by remember(tournament.id) { mutableStateOf(tournament.winnerTitle.ifBlank { "${tournament.title} Champion" }) }
    var prizePkr by remember(tournament.id) { mutableStateOf(tournament.prizePool.toString()) }
    var kills by remember { mutableStateOf("8") }
    var points by remember { mutableStateOf("50") }
    var note by remember { mutableStateOf("Official Match Champion") }

    Dialog(onDismissRequest = onDismiss) {
        HoloGlassCard(accentColor = PremiumGold, secondaryAccent = SuccessGreen) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("DECIDE WINNER — ${tournament.title}", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                Text(
                    "Select the winning player to mark this tournament Completed, credit prize PKR, and place the Winner Title in their Profile.",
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
                                onClick = { selectedParticipant = p },
                                label = { Text("${p.freeFireIgn} (${p.freeFireUid})") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = winnerTitle,
                        onValueChange = { winnerTitle = it },
                        label = { Text("Winner Title (e.g. Booyah King)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("decide_winner_title_input")
                    )
                    OutlinedTextField(
                        value = prizePkr,
                        onValueChange = { prizePkr = it.filter(Char::isDigit) },
                        label = { Text("Prize PKR") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = kills,
                            onValueChange = { kills = it.filter(Char::isDigit) },
                            label = { Text("Kills") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = points,
                            onValueChange = { points = it.filter(Char::isDigit) },
                            label = { Text("Points") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                        text = "CROWN WINNER",
                        onClick = {
                            selectedParticipant?.let { p ->
                                onConfirmWinner(
                                    p,
                                    winnerTitle,
                                    prizePkr.toLongOrNull() ?: 0L,
                                    kills.toLongOrNull() ?: 0L,
                                    points.toLongOrNull() ?: 0L,
                                    note
                                )
                            }
                        },
                        enabled = !isBusy && selectedParticipant != null && winnerTitle.trim().length >= 2,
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
    onSave: (String, String, String, String, String, Long, Long, Long, Long, String, String, Long, String, String, Boolean, Long, String, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val initialTime = remember(existing?.id) { parse12hComponents(existing?.matchTime ?: "09:00 PM") }

    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var mode by remember(existing?.id) { mutableStateOf(existing?.gameMode ?: "Battle Royale") }
    var map by remember(existing?.id) { mutableStateOf(existing?.mapName ?: "Bermuda") }
    var teamSize by remember(existing?.id) { mutableStateOf(existing?.teamSizeType ?: "SOLO") }
    var currency by remember(existing?.id) { mutableStateOf(existing?.entryCurrency ?: "DIAMONDS") }
    var entryFee by remember(existing?.id) { mutableStateOf((existing?.entryFee ?: 50L).toString()) }
    var prizePool by remember(existing?.id) { mutableStateOf((existing?.prizePool ?: 1500L).toString()) }
    var maxPlayers by remember(existing?.id) { mutableStateOf((existing?.maxPlayers ?: 48L).toString()) }
    var matchDate by remember(existing?.id) { mutableStateOf(existing?.matchDate?.ifBlank { todayStr } ?: todayStr) }
    var hour12 by remember(existing?.id) { mutableIntStateOf(initialTime.first) }
    var minute by remember(existing?.id) { mutableIntStateOf(initialTime.second) }
    var amPm by remember(existing?.id) { mutableStateOf(initialTime.third) }
    var status by remember(existing?.id) { mutableStateOf(existing?.status ?: "UPCOMING") }
    var rules by remember(existing?.id) { mutableStateOf(existing?.rules ?: "No hacks or emulators. Follow slot rules.") }
    var vipOnly by remember(existing?.id) { mutableStateOf(existing?.vipOnly ?: false) }
    var vipDiscount by remember(existing?.id) { mutableStateOf((existing?.vipDiscountPercent ?: 20L).toString()) }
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
                        FilterChip(selected = teamSize == t, onClick = { teamSize = t }, label = { Text(t) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("DIAMONDS", "NOVA_COIN").forEach { c ->
                        FilterChip(
                            selected = currency == c,
                            onClick = { currency = c },
                            label = { Text(if (c == "NOVA_COIN") "F COIN" else c) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = entryFee, onValueChange = { entryFee = it.filter(Char::isDigit) }, label = { Text("Entry Fee") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = prizePool, onValueChange = { prizePool = it.filter(Char::isDigit) }, label = { Text("Prize Pool (PKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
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
                            // Hour 1..12
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { hour12 = if (hour12 <= 1) 12 else hour12 - 1 },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease hour", tint = SoftWhite)
                                }
                                Text(String.format(Locale.US, "%02d h", hour12), style = MaterialTheme.typography.titleSmall, color = SoftWhite)
                                IconButton(
                                    onClick = { hour12 = if (hour12 >= 12) 1 else hour12 + 1 },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase hour", tint = SoftWhite)
                                }
                            }
                            // Minute 00..59 (step 5)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { minute = if (minute < 5) 55 else minute - 5 },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease minute", tint = SoftWhite)
                                }
                                Text(String.format(Locale.US, "%02d m", minute), style = MaterialTheme.typography.titleSmall, color = SoftWhite)
                                IconButton(
                                    onClick = { minute = (minute + 5) % 60 },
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
                                    onClick = { amPm = period },
                                    label = { Text(period) },
                                    modifier = Modifier.testTag("time_period_${period.lowercase()}")
                                )
                            }
                            listOf(0, 15, 30, 45).forEach { m ->
                                FilterChip(
                                    selected = minute == m,
                                    onClick = { minute = m },
                                    label = { Text(String.format(Locale.US, ":%02d", m), style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                Text("MATCH STATUS", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TournamentStatus.entries) { s ->
                        FilterChip(selected = status == s.name, onClick = { status = s.name }, label = { Text(s.label, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("VIP Only Lobby", style = MaterialTheme.typography.bodySmall, color = SoftWhite)
                    Switch(checked = vipOnly, onCheckedChange = { vipOnly = it })
                }
                OutlinedTextField(value = vipDiscount, onValueChange = { vipDiscount = it.filter(Char::isDigit) }, label = { Text("VIP Discount %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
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
                            val thumb = if (map.contains("purgatory", ignoreCase = true)) "purgatory" else if (map.contains("bermuda", ignoreCase = true)) "bermuda" else "arena"
                            val tsMillis = buildMatchTimestampMillis(matchDate, hour12, minute, amPm)
                            onSave(
                                title, mode, map, teamSize, currency,
                                entryFee.toLongOrNull() ?: 0L, prizePool.toLongOrNull() ?: 0L,
                                0L, maxPlayers.toLongOrNull() ?: 48L,
                                matchDate, formatted12hTime, tsMillis, status, rules, vipOnly,
                                vipDiscount.toLongOrNull() ?: 20L, thumb,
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
    onPublishResult: (Tournament, TournamentParticipant, Long, Long, Long, Long, String, () -> Unit) -> Unit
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HoloGlassCard(accentColor = SuccessGreen, secondaryAccent = ElectricCyan) {
                Text("PUBLISH RESULT & CREDIT WINNINGS", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(tournaments, key = { it.id }) { tour ->
                        FilterChip(
                            selected = selectedTournament?.id == tour.id,
                            onClick = {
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
                                onClick = { selectedParticipant = p },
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
                    OutlinedTextField(value = winningAmount, onValueChange = { winningAmount = it.filter(Char::isDigit) }, label = { Text("Payout PKR") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Result Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                CyberNeonButton(
                    text = "PREVIEW & DISTRIBUTE PRIZE",
                    onClick = { confirmPayout = true },
                    enabled = !isBusy && selectedTournament != null && selectedParticipant != null,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "preview_distribute_prize_button",
                    primaryColor = SuccessGreen,
                    secondaryColor = ElectricCyan
                )
            }
        }
        items(results, key = { it.id }) { r ->
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = SuccessGreen) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("${r.freeFireIgn} • #${r.placement}", style = MaterialTheme.typography.titleSmall, color = SoftWhite)
                        Text("${r.tournamentTitle} • ${r.kills} Kills • ${r.pointsEarned} Pts", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                    }
                    Text("PKR ${r.winningAmount}", style = MaterialTheme.typography.titleSmall, color = SuccessGreen, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (confirmPayout && selectedTournament != null && selectedParticipant != null) {
        AlertDialog(
            onDismissRequest = { confirmPayout = false },
            title = { Text("Confirm Prize Distribution") },
            text = {
                Text(
                    "Credit PKR ${winningAmount.toLongOrNull() ?: 0L} to ${selectedParticipant?.freeFireIgn} " +
                        "(Rank #${placement.toLongOrNull() ?: 1L}, ${kills.toLongOrNull() ?: 0L} kills) in ${selectedTournament?.title}? " +
                        "This updates Winning Balance, Public Leaderboard, Notifications, and Audit Log atomically."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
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
                TextButton(onClick = { confirmPayout = false }) { Text("Cancel") }
            }
        )
    }
}
