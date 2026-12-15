package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.SoundEffectsManager
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun HomeScreen(
    user: UserProfile?,
    appSettings: AppSettings,
    tournaments: List<Tournament>,
    notifications: List<AppNotification>,
    lowMotionMode: Boolean,
    isAdminUser: Boolean,
    isBusy: Boolean,
    onOpenNotifications: () -> Unit,
    onOpenTournaments: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenProfile: () -> Unit,
    onSelectTournament: (Tournament) -> Unit,
    onSaveQuickSetup: (username: String, fullName: String, phone: String, ffUid: String, ffIgn: String) -> Unit,
    onOpenAdminPanel: () -> Unit
) {
    val unreadCount = remember(notifications) { notifications.count { !it.read } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with Avatar, Name, Silver F Coin Balance next to Notification Bell
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ElevatedNavy)
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(listOf(ElectricCyan, PlasmaBlue)),
                                shape = CircleShape
                            )
                            .clickable {
                                SoundEffectsManager.playClick()
                                onOpenProfile()
                            },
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
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Player avatar",
                                tint = ElectricCyan,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = (user?.username ?: "PLAYER").uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = SoftWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (!user?.freeFireIgn.isNullOrBlank()) "IGN: ${user?.freeFireIgn}" else "SK TOURNAMENTS",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Silver F Coin Balance right next to Notification Bell
                    Surface(
                        onClick = {
                            SoundEffectsManager.playClick()
                            onOpenWallet()
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = ElevatedNavy.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, SilverMid.copy(alpha = 0.65f)),
                        modifier = Modifier.testTag("top_f_coin_balance")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FCoinBadge(
                                amount = user?.novaCoins ?: 0L,
                                label = null,
                                coinSize = 24.dp,
                                lowMotionMode = lowMotionMode
                            )
                        }
                    }

                    if (isAdminUser) {
                        FilledTonalIconButton(
                            onClick = {
                                SoundEffectsManager.playClick()
                                onOpenAdminPanel()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_admin_panel_button"),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = NeonViolet.copy(alpha = 0.25f),
                                contentColor = PremiumGold
                            )
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = "Admin Command Center")
                        }
                    }

                    BadgedBox(
                        badge = {
                            if (unreadCount > 0) {
                                Badge(containerColor = ErrorRed, contentColor = SoftWhite) {
                                    Text("$unreadCount")
                                }
                            }
                        }
                    ) {
                        IconButton(
                            onClick = {
                                SoundEffectsManager.playClick()
                                onOpenNotifications()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("notifications_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = "Notifications",
                                tint = ElectricCyan
                            )
                        }
                    }
                }
            }
        }

        // Rectangular Game Banner Image below Coins & Notification header
        item {
            val bannerShape = RoundedCornerShape(16.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(bannerShape)
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(ElectricCyan.copy(alpha = 0.8f), NeonViolet.copy(alpha = 0.7f))),
                        shape = bannerShape
                    )
                    .testTag("home_game_banner_image")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ff_home_banner),
                    contentDescription = "SK Tournaments Battle Arena",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Transparent, DeepSpaceBlack.copy(alpha = 0.78f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusChip(label = "SK ARENA", color = ElectricCyan)
                    Text(
                        text = "SOLO • DUO • SQUAD LOBBIES",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Dynamic Admin Announcement Banner (only shown if Admin entered one)
        if (appSettings.announcementBanner.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ElectricCyan.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = appSettings.announcementBanner,
                            style = MaterialTheme.typography.labelMedium,
                            color = SoftWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // First-time Player Setup card when Free Fire UID is not yet linked
        if (user != null && user.freeFireUid.isBlank() && !isAdminUser) {
            item {
                QuickPlayerSetupCard(
                    user = user,
                    isBusy = isBusy,
                    onSave = onSaveQuickSetup
                )
            }
        }

        // Dedicated Google Ads Banner Space in the middle of Home
        item {
            GoogleAdBannerSlot(
                placementTag = "home_mid_google_ad_slot",
                height = 80.dp
            )
        }

        // Admin-Created Matches Only
        item {
            SectionHeaderRow(
                title = "ADMIN MATCHES",
                actionLabel = "VIEW ALL",
                onAction = onOpenTournaments
            )
        }

        val activeMatches = tournaments.filter { it.status != "CANCELLED" }

        if (activeMatches.isEmpty()) {
            item {
                HoloGlassCard(accentColor = MutedSlate) {
                    Text(
                        text = "No matches published by Admin yet. New Free Fire lobbies appear here as soon as Admin creates them.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            }
        } else {
            items(activeMatches, key = { it.id }) { tour ->
                TournamentSummaryCard(tournament = tour, onClick = { onSelectTournament(tour) })
            }
            item {
                GoogleAdBannerSlot(
                    placementTag = "home_footer_google_ad_slot",
                    height = 68.dp
                )
            }
        }
    }
}

@Composable
private fun QuickPlayerSetupCard(
    user: UserProfile,
    isBusy: Boolean,
    onSave: (username: String, fullName: String, phone: String, ffUid: String, ffIgn: String) -> Unit
) {
    var fullName by remember(user.userId) { mutableStateOf(user.fullName.ifBlank { user.username }) }
    var ffUid by remember(user.userId) { mutableStateOf(user.freeFireUid) }
    var ffIgn by remember(user.userId) { mutableStateOf(user.freeFireIgn) }
    var phone by remember(user.userId) { mutableStateOf(user.phone) }
    var errorText by remember { mutableStateOf<String?>(null) }

    HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
        Text("COMPLETE PLAYER SETUP", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Add your Full Name, Free Fire UID, IGN, and optional Phone Number to join tournaments faster.",
            style = MaterialTheme.typography.bodySmall,
            color = MutedSlate
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Full Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("setup_full_name_input")
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = ffUid,
                onValueChange = { ffUid = it.filter { ch -> ch.isLetterOrDigit() } },
                label = { Text("Free Fire UID") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("setup_ff_uid_input")
            )
            OutlinedTextField(
                value = ffIgn,
                onValueChange = { ffIgn = it },
                label = { Text("Free Fire IGN") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("setup_ff_ign_input")
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone Number (Optional)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("setup_phone_input")
        )
        errorText?.let {
            Spacer(modifier = Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
        }
        Spacer(modifier = Modifier.height(12.dp))
        CyberNeonButton(
            text = "SAVE PLAYER PROFILE",
            onClick = {
                when {
                    fullName.trim().length < 2 -> {
                        SoundEffectsManager.playError()
                        errorText = "Enter your full name (2+ chars)."
                    }
                    ffUid.trim().length < 4 -> {
                        SoundEffectsManager.playError()
                        errorText = "Enter your valid Free Fire UID (4+ chars)."
                    }
                    ffIgn.trim().length < 2 -> {
                        SoundEffectsManager.playError()
                        errorText = "Enter your Free Fire In-Game Name."
                    }
                    else -> {
                        errorText = null
                        SoundEffectsManager.playSuccess()
                        onSave(user.username.ifBlank { fullName.trim() }, fullName.trim(), phone.trim(), ffUid.trim(), ffIgn.trim())
                    }
                }
            },
            enabled = !isBusy,
            loading = isBusy,
            modifier = Modifier.fillMaxWidth(),
            testTag = "save_quick_setup_button",
            primaryColor = PremiumGold,
            secondaryColor = ElectricCyan
        )
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = ElectricCyan
        )
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = {
                    SoundEffectsManager.playClick()
                    onAction()
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium, color = NeonViolet)
            }
        }
    }
}

@Composable
fun TournamentSummaryCard(
    tournament: Tournament,
    onClick: () -> Unit
) {
    val thumbRes = when {
        tournament.thumbnailKey.contains("purgatory", ignoreCase = true) ||
            tournament.mapName.contains("purgatory", ignoreCase = true) -> R.drawable.img_map_purgatory
        tournament.thumbnailKey.contains("arena", ignoreCase = true) -> R.drawable.img_hero_arena
        else -> R.drawable.img_map_bermuda
    }
    val statusColor = when (tournament.statusEnum) {
        TournamentStatus.LIVE -> ErrorRed
        TournamentStatus.REGISTRATION_OPEN -> SuccessGreen
        TournamentStatus.ALMOST_FULL -> PremiumGold
        TournamentStatus.FULL -> NeonViolet
        TournamentStatus.COMPLETED -> PremiumGold
        TournamentStatus.CANCELLED -> MutedSlate
        else -> ElectricCyan
    }

    HoloGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tournament_card_${tournament.id}"),
        accentColor = statusColor,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(14.dp))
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
                    .background(Brush.verticalGradient(listOf(Color.Transparent, DeepSpaceBlack.copy(alpha = 0.85f))))
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusChip(label = tournament.statusEnum.label, color = statusColor)
                StatusChip(label = tournament.teamTypeEnum.label, color = ElectricCyan)
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(tournament.title, style = MaterialTheme.typography.titleMedium, color = SoftWhite)
                Text(
                    "${tournament.gameName} • ${tournament.gameMode} • ${tournament.mapName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MetricMini("PRIZE POOL", "${tournament.prizePool} F Coins", PremiumGold)
            MetricMini(
                "ENTRY FEE",
                if (tournament.entryFee > 0L) "${tournament.entryFee} F Coins" else "FREE",
                ElectricCyan
            )
        }

        if (tournament.winnerIgn.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = PremiumGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, PremiumGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = PremiumGold, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Winner: ${tournament.winnerIgn}",
                        style = MaterialTheme.typography.labelMedium,
                        color = PremiumGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val progress = if (tournament.maxPlayers > 0) {
            (tournament.joinedPlayers.toFloat() / tournament.maxPlayers.toFloat()).coerceIn(0f, 1f)
        } else 0f

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = statusColor,
            trackColor = ElevatedNavy
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "${tournament.joinedPlayers}/${tournament.maxPlayers} Joined (${tournament.remainingSlots} left)",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate
            )
            Text(
                "${tournament.matchDate} ${tournament.matchTime}",
                style = MaterialTheme.typography.labelSmall,
                color = SoftWhite
            )
        }
    }
}

@Composable
private fun MetricMini(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
        Text(value, style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.Bold)
    }
}
