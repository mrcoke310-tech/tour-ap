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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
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
    onOpenNotifications: () -> Unit,
    onOpenTournaments: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenProfile: () -> Unit,
    onSelectTournament: (Tournament) -> Unit,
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
                    val vipActive = user?.hasValidVip() == true
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ElevatedNavy)
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(
                                    if (vipActive) listOf(PremiumGold, NeonViolet)
                                    else listOf(ElectricCyan, PlasmaBlue)
                                ),
                                shape = CircleShape
                            )
                            .clickable(onClick = onOpenProfile),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = (user?.username ?: "PLAYER").uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = SoftWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (vipActive) {
                                StatusChip(label = "VIP", color = PremiumGold)
                            }
                        }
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
                    // Silver F Coin Balance right next to Notification Bell (no 'F' text suffix)
                    Surface(
                        onClick = onOpenWallet,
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
                            onClick = onOpenAdminPanel,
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
                            onClick = onOpenNotifications,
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
        }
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
            TextButton(onClick = onAction, modifier = Modifier.minimumInteractiveComponentSize()) {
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
                if (tournament.vipOnly) {
                    StatusChip(label = "VIP ONLY", color = PremiumGold)
                }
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
            MetricMini("PRIZE POOL", "${tournament.prizePool} PKR", PremiumGold)
            MetricMini(
                "ENTRY FEE",
                "${tournament.entryFee} ${if (tournament.entryCurrency == "NOVA_COIN") "COINS" else "DM"}",
                ElectricCyan
            )
        }

        if (tournament.winnerTitle.isNotBlank() || tournament.winnerIgn.isNotBlank()) {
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
                        text = "Winner: ${tournament.winnerIgn.ifBlank { "Champion" }} • ${tournament.winnerTitle}",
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
