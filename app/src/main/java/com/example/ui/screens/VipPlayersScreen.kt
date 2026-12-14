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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffectsManager
import com.example.data.LeaderboardEntry
import com.example.data.UserProfile
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun VipPlayersScreen(
    user: UserProfile?,
    leaderboard: List<LeaderboardEntry>,
    lowMotionMode: Boolean,
    onOpenProfile: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copiedId by remember { mutableStateOf(false) }
    val vipPlayers = remember(leaderboard) {
        leaderboard.filter { it.vipActive }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("VIP PLAYERS CLUB", style = MaterialTheme.typography.headlineMedium, color = SoftWhite)
            Text(
                "Exclusive Arena VIP members & live coin balances",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
        }

        // VIP Pass Admin-Only Message Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, PremiumGold.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenProfile)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_vip_banner),
                    contentDescription = "VIP Pass Membership",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(DeepSpaceBlack.copy(alpha = 0.94f), DeepSpaceBlack.copy(alpha = 0.45f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    StatusChip(
                        label = if (user?.hasValidVip() == true) "VIP PASS ACTIVE" else "VIP PASS • ADMIN GRANTED",
                        color = PremiumGold
                    )
                    Text(
                        text = if (user?.hasValidVip() == true) {
                            "${user.vipDiscountPercent}% Tournament Fee Discount Active"
                        } else {
                            "VIP Pass cannot be purchased — granted exclusively by Admin"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = SoftWhite
                    )
                    Text(
                        text = if (!user?.playerIdCode.isNullOrBlank()) {
                            "Your Player ID: ${user?.playerIdCode}"
                        } else {
                            "Share your unique Player ID from Profile with Admin for VIP Badge"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan
                    )
                }
            }
        }

        // Quick Copy Player ID Card
        if (!user?.playerIdCode.isNullOrBlank()) {
            item {
                HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ElectricCyan) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("YOUR ADMIN LOOKUP ID", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            Text(
                                text = user?.playerIdCode.orEmpty(),
                                style = MaterialTheme.typography.titleLarge,
                                color = PremiumGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = {
                                SoundEffectsManager.playClick()
                                clipboard.setText(AnnotatedString(user?.playerIdCode.orEmpty()))
                                copiedId = true
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("vip_screen_copy_id_button")
                        ) {
                            Icon(
                                imageVector = if (copiedId) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = "Copy Player ID",
                                tint = if (copiedId) SuccessGreen else PremiumGold
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeaderRow(title = "ACTIVE VIP PLAYERS (${vipPlayers.size})")
        }

        if (vipPlayers.isEmpty()) {
            item {
                HoloGlassCard(accentColor = PremiumGold.copy(alpha = 0.55f), secondaryAccent = MidnightNavy) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = PremiumGold)
                        Text(
                            text = "No VIP players active yet. Admin awards VIP badges directly via Player ID.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                }
            }
        } else {
            items(vipPlayers, key = { it.userId }) { vip ->
                HoloGlassCard(accentColor = PremiumGold, secondaryAccent = SilverMid) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(PremiumGold.copy(alpha = 0.16f))
                                    .border(1.dp, PremiumGold, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WorkspacePremium,
                                    contentDescription = "VIP Player",
                                    tint = PremiumGold,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = vip.username.ifBlank { "VIP Player" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SoftWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    StatusChip(label = "VIP", color = PremiumGold)
                                }
                                Text(
                                    text = "${vip.totalWins} Wins • ${vip.totalPoints} Pts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSlate
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ElevatedNavy,
                            border = BorderStroke(1.dp, SilverMid.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FCoinBadge(
                                    amount = vip.fCoins,
                                    label = null,
                                    coinSize = 20.dp,
                                    lowMotionMode = lowMotionMode
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
