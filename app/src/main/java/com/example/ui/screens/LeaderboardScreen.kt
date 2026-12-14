package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.LeaderboardEntry
import com.example.data.MatchResult
import com.example.ui.components.HoloGlassCard
import com.example.ui.components.StatusChip
import com.example.ui.theme.*

@Composable
fun LeaderboardScreen(
    leaderboard: List<LeaderboardEntry>,
    publishedResults: List<MatchResult>
) {
    var selectedPeriod by remember { mutableStateOf("ALL_TIME") }
    var showResultsTab by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("CYBER LEADERBOARD", style = MaterialTheme.typography.headlineMedium, color = SoftWhite)
            Text("Verified tournament rankings & match results", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL_TIME" to "All-Time", "MONTHLY" to "Monthly", "WEEKLY" to "Weekly").forEach { (key, label) ->
                    FilterChip(
                        selected = !showResultsTab && selectedPeriod == key,
                        onClick = {
                            showResultsTab = false
                            selectedPeriod = key
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
                FilterChip(
                    selected = showResultsTab,
                    onClick = { showResultsTab = true },
                    label = { Text("Results", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        if (showResultsTab) {
            if (publishedResults.isEmpty()) {
                item { EmptyStateCard("No verified match results published yet.") }
            } else {
                itemsIndexed(publishedResults, key = { _, item -> item.id }) { _, res ->
                    HoloGlassCard(accentColor = if (res.placement == 1L) PremiumGold else ElectricCyan) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(res.tournamentTitle, style = MaterialTheme.typography.titleSmall, color = SoftWhite)
                                Text(
                                    "Player: ${res.freeFireIgn} • Rank #${res.placement} • ${res.kills} Kills",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ElectricCyan
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${res.pointsEarned} PTS", style = MaterialTheme.typography.labelLarge, color = NeonViolet)
                                if (res.winningAmount > 0L) {
                                    Text("+${res.winningAmount} PRIZE", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val ranked = leaderboard.sortedByDescending { it.totalPoints }
            if (ranked.isEmpty()) {
                item { EmptyStateCard("Rankings populate automatically as players compete in SK Tournaments.") }
            } else {
                // Top-3 Futuristic Podium
                item {
                    TopThreePodium(topThree = ranked.take(3))
                }
                itemsIndexed(ranked, key = { _, entry -> entry.id }) { index, entry ->
                    val rank = index + 1
                    val rankColor = when (rank) {
                        1 -> PremiumGold
                        2 -> NeonViolet
                        3 -> ElectricCyan
                        else -> SubtleBorder
                    }
                    HoloGlassCard(accentColor = rankColor) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "#$rank",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (rank <= 3) rankColor else MutedSlate
                                )
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(ElevatedNavy)
                                        .border(1.dp, rankColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (entry.avatarUri.isNotBlank()) {
                                        AsyncImage(
                                            model = entry.avatarUri,
                                            contentDescription = entry.username,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(Icons.Filled.Person, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(entry.username, style = MaterialTheme.typography.titleSmall, color = SoftWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (entry.vipActive) {
                                            StatusChip(label = "VIP", color = PremiumGold)
                                        }
                                    }
                                    Text(
                                        "${entry.totalWins} Wins • ${entry.totalKills} Kills • ${entry.totalWinnings} Won",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSlate
                                    )
                                }
                            }
                            Text(
                                text = "${entry.totalPoints} PTS",
                                style = MaterialTheme.typography.labelLarge,
                                color = SuccessGreen
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopThreePodium(topThree: List<LeaderboardEntry>) {
    HoloGlassCard(accentColor = PremiumGold, secondaryAccent = NeonViolet) {
        Text("TOP 3 ARENA CHAMPIONS", style = MaterialTheme.typography.labelLarge, color = PremiumGold)
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            PodiumPedestal(entry = topThree.getOrNull(1), rank = 2, height = 74.dp, accent = NeonViolet, modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(8.dp))
            PodiumPedestal(entry = topThree.getOrNull(0), rank = 1, height = 98.dp, accent = PremiumGold, modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(8.dp))
            PodiumPedestal(entry = topThree.getOrNull(2), rank = 3, height = 60.dp, accent = ElectricCyan, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PodiumPedestal(
    entry: LeaderboardEntry?,
    rank: Int,
    height: Dp,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (rank == 1) {
            Icon(Icons.Filled.EmojiEvents, contentDescription = "Champion", tint = PremiumGold, modifier = Modifier.size(22.dp))
        }
        Text(
            text = entry?.username ?: "---",
            style = MaterialTheme.typography.labelMedium,
            color = SoftWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${entry?.totalPoints ?: 0} PTS",
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.35f), ElevatedNavy)))
                .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("#$rank", style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
        }
    }
}
