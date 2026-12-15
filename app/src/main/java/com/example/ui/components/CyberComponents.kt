package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEffectsManager
import com.example.ui.theme.*

@Composable
fun CyberSpaceBackground(
    lowMotionMode: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "bg_particles")
    val phase by if (lowMotionMode) {
        remember { mutableFloatStateOf(0.25f) }
    } else {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(14000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "particle_phase"
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepSpaceBlack, MidnightNavy, DeepSpaceBlack)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Ambient futuristic glow orbs
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricCyan.copy(alpha = 0.13f), Color.Transparent),
                    center = Offset(w * 0.15f, h * 0.12f),
                    radius = w * 0.65f
                ),
                center = Offset(w * 0.15f, h * 0.12f),
                radius = w * 0.65f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonViolet.copy(alpha = 0.15f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.45f),
                    radius = w * 0.7f
                ),
                center = Offset(w * 0.88f, h * 0.45f),
                radius = w * 0.7f
            )

            // Subtle cyber grid lines
            val step = 64.dp.toPx()
            var x = 0f
            while (x < w) {
                drawLine(
                    color = ElectricCyan.copy(alpha = 0.035f),
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 1f
                )
                x += step
            }
            var y = 0f
            while (y < h) {
                drawLine(
                    color = NeonViolet.copy(alpha = 0.035f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
                y += step
            }

            if (!lowMotionMode) {
                for (i in 0 until 18) {
                    val seed = i * 0.618f
                    val px = ((seed * 1.7f + phase * (0.15f + (i % 3) * 0.05f)) % 1f) * w
                    val py = ((seed * 2.3f - phase * (0.2f + (i % 4) * 0.04f) + 1f) % 1f) * h
                    val radius = (1.5f + (i % 3) * 1.2f).dp.toPx()
                    val color = when (i % 3) {
                        0 -> ElectricCyan.copy(alpha = 0.35f)
                        1 -> NeonViolet.copy(alpha = 0.32f)
                        else -> PremiumGold.copy(alpha = 0.25f)
                    }
                    drawCircle(color = color, radius = radius, center = Offset(px, py))
                }
            }
        }
        content()
    }
}

/**
 * Animated 3D Silver F COIN — Metallic silver cyber coin with a bold futuristic 'F' emblem in the center.
 */
@Composable
fun FCoin3D(
    size: Dp = 44.dp,
    animateSpin: Boolean = false,
    lowMotionMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "f_coin_3d")
    val pulse by if (!lowMotionMode) {
        infiniteTransition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "coin_pulse"
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                rotationY = 0f
                scaleX = pulse
                scaleY = pulse
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val r = this.size.minDimension / 2f

            // Silver shimmer aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SilverLight.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r
                ),
                radius = r
            )

            // Metallic Silver Rim
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(SilverHighlight, SilverMid, SilverDark, SilverLight, SilverHighlight),
                    start = Offset(0f, 0f),
                    end = Offset(this.size.width, this.size.height)
                ),
                radius = r * 0.88f
            )

            // Inner Brushed Obsidian-Silver Core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SilverDark.copy(alpha = 0.85f), ElevatedNavy, DeepSpaceBlack),
                    center = Offset(cx * 0.78f, cy * 0.78f),
                    radius = r * 0.73f
                ),
                radius = r * 0.73f
            )

            // Silver Orbital Ring
            drawCircle(
                color = SilverLight.copy(alpha = 0.78f),
                radius = r * 0.62f,
                style = Stroke(width = r * 0.055f)
            )

            // Crisp 'F' Center Emblem
            val left = cx - r * 0.22f
            val rightTop = cx + r * 0.26f
            val rightMid = cx + r * 0.16f
            val top = cy - r * 0.30f
            val bottom = cy + r * 0.30f
            val midY = cy - r * 0.01f

            val fPath = Path().apply {
                moveTo(left, bottom)
                lineTo(left, top)
                lineTo(rightTop, top)
                moveTo(left, midY)
                lineTo(rightMid, midY)
            }
            drawPath(
                path = fPath,
                brush = Brush.linearGradient(
                    colors = listOf(SilverHighlight, SilverLight, SilverMid)
                ),
                style = Stroke(
                    width = r * 0.15f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

@Composable
fun FCoinBadge(
    amount: Long,
    label: String? = null,
    coinSize: Dp = 22.dp,
    lowMotionMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val animatedAmount by animateIntAsState(
        targetValue = amount.toInt().coerceAtLeast(0),
        animationSpec = tween(durationMillis = if (lowMotionMode) 0 else 550),
        label = "f_coin_counter"
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FCoin3D(size = coinSize, animateSpin = false, lowMotionMode = lowMotionMode)
        Text(
            text = if (!label.isNullOrBlank()) "$animatedAmount $label" else "$animatedAmount",
            style = MaterialTheme.typography.labelLarge,
            color = SilverLight,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun HoloGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = ElectricCyan,
    secondaryAccent: Color = NeonViolet,
    cornerRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val cardModifier = modifier
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    GlassCardSurface,
                    MidnightNavy.copy(alpha = 0.92f)
                )
            )
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.55f),
                    secondaryAccent.copy(alpha = 0.35f),
                    accentColor.copy(alpha = 0.18f)
                )
            ),
            shape = shape
        )
        .let {
            if (onClick != null) it.clickable {
                SoundEffectsManager.playClick()
                onClick()
            } else it
        }

    Column(
        modifier = cardModifier.padding(16.dp),
        content = content
    )
}

@Composable
fun CyberNeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "cyber_button",
    enabled: Boolean = true,
    loading: Boolean = false,
    primaryColor: Color = ElectricCyan,
    secondaryColor: Color = PlasmaBlue
) {
    Button(
        onClick = {
            SoundEffectsManager.playClick()
            onClick()
        },
        enabled = enabled && !loading,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = DeepSpaceBlack,
            disabledContainerColor = ElevatedNavy.copy(alpha = 0.6f),
            disabledContentColor = MutedSlate
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .background(
                    brush = if (enabled && !loading) {
                        Brush.horizontalGradient(listOf(primaryColor, secondaryColor))
                    } else {
                        Brush.horizontalGradient(listOf(ElevatedNavy, ElevatedNavy))
                    },
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 18.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = DeepSpaceBlack,
                    strokeWidth = 2.5.dp
                )
            } else {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (enabled) SoftWhite else MutedSlate,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CyberOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "cyber_outlined_button",
    accentColor: Color = ElectricCyan,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = {
            SoundEffectsManager.playClick()
            onClick()
        },
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (enabled) 0.7f else 0.25f)),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = accentColor,
            disabledContentColor = MutedSlate
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StatusChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
fun FeedbackBannerOverlay(
    banner: FeedbackBannerState?,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = banner != null,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut()
    ) {
        banner?.let {
            val tint = if (it.isError) ErrorRed else SuccessGreen
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .clickable(onClick = onDismiss),
                shape = RoundedCornerShape(14.dp),
                color = MidnightNavy.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, tint.copy(alpha = 0.8f)),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (it.isError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = tint
                    )
                    Text(
                        text = it.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftWhite,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

data class FeedbackBannerState(
    val message: String,
    val isError: Boolean
)

@Composable
fun CoinRewardRevealOverlay(
    amount: Long?,
    onDismiss: () -> Unit
) {
    LaunchedEffect(amount) {
        if (amount != null) {
            SoundEffectsManager.playCoinChime()
        }
    }
    AnimatedVisibility(
        visible = amount != null,
        enter = fadeIn() + scaleIn(initialScale = 0.8f),
        exit = fadeOut()
    ) {
        amount?.let { earned ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DeepSpaceBlack.copy(alpha = 0.82f))
                    .clickable {
                        SoundEffectsManager.playClick()
                        onDismiss()
                    },
                contentAlignment = Alignment.Center
            ) {
                HoloGlassCard(
                    modifier = Modifier
                        .padding(28.dp)
                        .widthIn(max = 360.dp),
                    accentColor = PremiumGold,
                    secondaryAccent = ElectricCyan
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "F COIN UNLOCKED",
                            style = MaterialTheme.typography.labelLarge,
                            color = SilverLight
                        )
                        FCoin3D(size = 96.dp, animateSpin = false, lowMotionMode = false)
                        Text(
                            text = "+$earned F COINS",
                            style = MaterialTheme.typography.displaySmall,
                            color = SilverHighlight,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Credited to your F Coin ledger.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate,
                            textAlign = TextAlign.Center
                        )
                        CyberNeonButton(
                            text = "COLLECT",
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "dismiss_coin_reward_button",
                            primaryColor = ElectricCyan,
                            secondaryColor = PlasmaBlue
                        )
                    }
                }
            }
        }
    }
}

/**
 * Reserved adaptive banner slot for Google AdMob (e.g., 320x50 / 320x100).
 * Swap the inner placeholder Box with AndroidView { AdView(context) } once AdMob App ID and Unit ID are configured.
 */
@Composable
fun GoogleAdBannerSlot(
    placementTag: String,
    modifier: Modifier = Modifier,
    height: Dp = 76.dp
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .testTag(placementTag),
        shape = RoundedCornerShape(14.dp),
        color = MidnightNavy.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ElectricCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "AD",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "GOOGLE ADS BANNER SPACE",
                        style = MaterialTheme.typography.labelMedium,
                        color = SoftWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Adaptive AdMob slot ready • $placementTag",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                }
            }
            StatusChip(label = "SPONSORED", color = MutedSlate)
        }
    }
}

