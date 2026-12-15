package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffectsManager
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun TournamentsScreen(
    tournaments: List<Tournament>,
    onSelectTournament: (Tournament) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    val filters = listOf("ALL", "SOLO", "DUO", "SQUAD", "OPEN", "ONGOING", "COMPLETED")

    val filtered = remember(tournaments, selectedFilter) {
        when (selectedFilter) {
            "SOLO" -> tournaments.filter { it.teamSizeType == "SOLO" }
            "DUO" -> tournaments.filter { it.teamSizeType == "DUO" }
            "SQUAD" -> tournaments.filter { it.teamSizeType == "SQUAD" }
            "OPEN" -> tournaments.filter { it.status in listOf("REGISTRATION_OPEN", "ALMOST_FULL", "UPCOMING") }
            "ONGOING" -> tournaments.filter { it.status == "LIVE" }
            "COMPLETED" -> tournaments.filter { it.status == "COMPLETED" }
            else -> tournaments
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("ESPORTS ARENAS", style = MaterialTheme.typography.headlineMedium, color = SoftWhite)
            Text("Join Solo, Duo & Squad Free Fire battles", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { filter ->
                    val selected = selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = {
                            SoundEffectsManager.playClick()
                            selectedFilter = filter
                        },
                        label = { Text(filter, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                            selectedLabelColor = ElectricCyan,
                            containerColor = ElevatedNavy,
                            labelColor = MutedSlate
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                HoloGlassCard(accentColor = NeonViolet) {
                    Text(
                        text = "No tournaments match '$selectedFilter'. Check back soon for new Free Fire lobbies.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(filtered, key = { it.id }) { tour ->
                    TournamentSummaryCard(tournament = tour, onClick = { onSelectTournament(tour) })
                }
                item {
                    GoogleAdBannerSlot(
                        placementTag = "tournaments_google_ad_slot",
                        height = 68.dp
                    )
                }
            }
        }
    }
}

@Composable
fun TournamentDetailScreen(
    tournament: Tournament,
    user: UserProfile?,
    participation: TournamentParticipant?,
    roomSecret: RoomSecret?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onJoin: (ffUid: String, ffIgn: String, teamName: String, teammates: List<String>) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var showJoinDialog by remember { mutableStateOf(false) }
    var copiedNotice by remember { mutableStateOf<String?>(null) }

    // Live Countdown Ticker
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(tournament.matchTimestampMillis) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val remainingMillis = (tournament.matchTimestampMillis - nowMillis).coerceAtLeast(0L)
    val hrs = (remainingMillis / 3_600_000L)
    val mins = (remainingMillis % 3_600_000L) / 60_000L
    val secs = (remainingMillis % 60_000L) / 1000L
    val countdownText = String.format("%02dh : %02dm : %02ds", hrs, mins, secs)

    val finalFee = tournament.entryFee.coerceAtLeast(0L)
    val isRegistered = participation?.status == "REGISTERED"

    val thumbRes = when {
        tournament.mapName.contains("purgatory", ignoreCase = true) -> R.drawable.img_map_purgatory
        tournament.thumbnailKey.contains("arena", ignoreCase = true) -> R.drawable.img_hero_arena
        else -> R.drawable.img_map_bermuda
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(
                onClick = {
                    SoundEffectsManager.playClick()
                    onBack()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("tournament_detail_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ElectricCyan)
            }
            Text("TOURNAMENT BRIEFING", style = MaterialTheme.typography.titleLarge, color = SoftWhite)
        }

        // Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .clip(RoundedCornerShape(20.dp))
        ) {
            Image(
                painter = painterResource(id = thumbRes),
                contentDescription = tournament.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, DeepSpaceBlack.copy(alpha = 0.92f))))
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusChip(label = tournament.statusEnum.label, color = ElectricCyan)
                    StatusChip(label = tournament.teamTypeEnum.label, color = NeonViolet)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(tournament.title, style = MaterialTheme.typography.headlineMedium, color = SoftWhite)
            }
        }

        // Countdown & Schedule
        HoloGlassCard(accentColor = ElectricCyan) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Timer, contentDescription = null, tint = ElectricCyan)
                    Column {
                        Text("MATCH COUNTDOWN", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                        Text(countdownText, style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(tournament.matchDate, style = MaterialTheme.typography.labelMedium, color = SoftWhite)
                    Text(tournament.matchTime, style = MaterialTheme.typography.labelSmall, color = PremiumGold)
                }
            }
        }

        // Prize & Entry Breakdown
        HoloGlassCard(accentColor = PremiumGold) {
            Text("PRIZE & ENTRY MATRIX", style = MaterialTheme.typography.labelLarge, color = PremiumGold)
            Spacer(modifier = Modifier.height(10.dp))
            DetailRow("Game / Mode / Map", "${tournament.gameName} • ${tournament.gameMode} • ${tournament.mapName}")
            DetailRow("Format", tournament.teamTypeEnum.label)
            DetailRow("Prize Pool", "${tournament.prizePool} F Coins", PremiumGold)
            DetailRow(
                "Entry Fee",
                if (finalFee > 0L) "$finalFee F Coins" else "FREE ENTRY",
                ElectricCyan
            )
            DetailRow("Slots", "${tournament.joinedPlayers} / ${tournament.maxPlayers} (${tournament.remainingSlots} remaining)")
        }

        if (tournament.winnerIgn.isNotBlank()) {
            HoloGlassCard(accentColor = PremiumGold, secondaryAccent = SuccessGreen) {
                Text("TOURNAMENT WINNER", style = MaterialTheme.typography.labelLarge, color = PremiumGold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tournament.winnerIgn,
                    style = MaterialTheme.typography.titleMedium,
                    color = SoftWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Match Room Credentials (Gated strictly to registered participants)
        HoloGlassCard(accentColor = if (isRegistered) SuccessGreen else NeonViolet) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isRegistered) Icons.Filled.Verified else Icons.Filled.Lock,
                    contentDescription = null,
                    tint = if (isRegistered) SuccessGreen else NeonViolet
                )
                Text(
                    text = if (isRegistered) "AUTHORIZED MATCH ROOM" else "MATCH ROOM LOCKED",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isRegistered) SuccessGreen else NeonViolet
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (!isRegistered) {
                Text(
                    text = "Room ID and Password are protected by zero-trust security rules and unlock automatically once your registration is confirmed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
            } else if (roomSecret == null) {
                Text(
                    text = "You are registered! Admin will publish the Room ID & Password before ${tournament.matchTime}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PremiumGold
                )
            } else {
                CredentialCopyRow("ROOM ID", roomSecret.roomId) {
                    SoundEffectsManager.playSuccess()
                    clipboard.setText(AnnotatedString(roomSecret.roomId))
                    copiedNotice = "Room ID copied"
                }
                Spacer(modifier = Modifier.height(8.dp))
                CredentialCopyRow("PASSWORD", roomSecret.roomPassword) {
                    SoundEffectsManager.playSuccess()
                    clipboard.setText(AnnotatedString(roomSecret.roomPassword))
                    copiedNotice = "Room Password copied"
                }
                if (roomSecret.openingTime.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Room Opens: ${roomSecret.openingTime}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                }
                if (roomSecret.instructions.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(roomSecret.instructions, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                }
                copiedNotice?.let {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                }
            }
        }

        // Rules
        HoloGlassCard(accentColor = SubtleBorder) {
            Text("TOURNAMENT RULES", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tournament.rules.ifBlank { "Fair play mandatory. No hacks, teaming, or unauthorized emulators. Screenshot results if disputed." },
                style = MaterialTheme.typography.bodyMedium,
                color = SoftWhite
            )
        }

        // Action CTA
        val canJoin = !isRegistered &&
            tournament.status in listOf("UPCOMING", "REGISTRATION_OPEN", "ALMOST_FULL") &&
            tournament.remainingSlots > 0

        if (isRegistered) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SuccessGreen.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SuccessGreen),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "REGISTERED AS ${participation?.freeFireIgn} (UID: ${participation?.freeFireUid})",
                    style = MaterialTheme.typography.labelLarge,
                    color = SuccessGreen,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            CyberNeonButton(
                text = when {
                    tournament.status == "CANCELLED" -> "TOURNAMENT CANCELLED"
                    tournament.status == "COMPLETED" -> "MATCH COMPLETED"
                    tournament.remainingSlots <= 0L -> "SLOTS FULL"
                    finalFee > 0L -> "JOIN TOURNAMENT ($finalFee F COINS)"
                    else -> "JOIN TOURNAMENT (FREE)"
                },
                onClick = { showJoinDialog = true },
                enabled = canJoin && !isBusy,
                loading = isBusy,
                modifier = Modifier.fillMaxWidth(),
                testTag = "join_tournament_button"
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
    }

    if (showJoinDialog) {
        JoinTournamentDialog(
            tournament = tournament,
            user = user,
            finalFee = finalFee,
            onDismiss = { showJoinDialog = false },
            onConfirm = { uid, ign, team, mates ->
                showJoinDialog = false
                onJoin(uid, ign, team, mates)
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String, valueColor: Color = SoftWhite) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
        Text(value, style = MaterialTheme.typography.bodySmall, color = valueColor, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CredentialCopyRow(label: String, value: String, onCopy: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ElevatedNavy,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                Text(value, style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
            }
            IconButton(
                onClick = onCopy,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("copy_${label.lowercase().replace(" ", "_")}_button")
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy $label", tint = SoftWhite)
            }
        }
    }
}

@Composable
private fun JoinTournamentDialog(
    tournament: Tournament,
    user: UserProfile?,
    finalFee: Long,
    onDismiss: () -> Unit,
    onConfirm: (ffUid: String, ffIgn: String, teamName: String, teammates: List<String>) -> Unit
) {
    var ffUid by remember { mutableStateOf(user?.freeFireUid ?: "") }
    var ffIgn by remember { mutableStateOf(user?.freeFireIgn ?: "") }
    var teamName by remember { mutableStateOf("") }
    var mate1 by remember { mutableStateOf("") }
    var mate2 by remember { mutableStateOf("") }
    var mate3 by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        title = {
            Text("JOIN ${tournament.title.uppercase()}", style = MaterialTheme.typography.titleMedium, color = SoftWhite)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Entry Fee: ${if (finalFee > 0L) "$finalFee F Coins" else "FREE"} (${tournament.teamTypeEnum.label})",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
                OutlinedTextField(
                    value = ffUid,
                    onValueChange = { ffUid = it },
                    label = { Text("Free Fire UID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("join_ff_uid_input")
                )
                OutlinedTextField(
                    value = ffIgn,
                    onValueChange = { ffIgn = it },
                    label = { Text("Free Fire In-Game Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("join_ff_ign_input")
                )
                if (tournament.teamTypeEnum != TeamSizeType.SOLO) {
                    OutlinedTextField(
                        value = teamName,
                        onValueChange = { teamName = it },
                        label = { Text("Team Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mate1,
                        onValueChange = { mate1 = it },
                        label = { Text("Teammate 1 IGN / UID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (tournament.teamTypeEnum == TeamSizeType.SQUAD) {
                        OutlinedTextField(
                            value = mate2,
                            onValueChange = { mate2 = it },
                            label = { Text("Teammate 2 IGN / UID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = mate3,
                            onValueChange = { mate3 = it },
                            label = { Text("Teammate 3 IGN / UID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                localError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (ffUid.trim().length < 4 || ffIgn.trim().length < 2) {
                        SoundEffectsManager.playError()
                        localError = "Enter a valid Free Fire UID (4+ chars) and IGN (2+ chars)."
                    } else {
                        SoundEffectsManager.playClick()
                        onConfirm(ffUid, ffIgn, teamName, listOf(mate1, mate2, mate3))
                    }
                },
                modifier = Modifier.testTag("confirm_join_tournament_button")
            ) {
                Text("CONFIRM & PAY")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                SoundEffectsManager.playClick()
                onDismiss()
            }) { Text("CANCEL", color = MutedSlate) }
        }
    )
}
