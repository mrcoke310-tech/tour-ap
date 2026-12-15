package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.audio.SoundEffectsManager
import com.example.data.AuthHelper
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun CinematicSplashScreen(
    onFinished: () -> Unit
) {
    LaunchedEffect(Unit) {
        delay(1100)
        onFinished()
    }
    CyberSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            FCoin3D(size = 110.dp, animateSpin = true)
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "SK TOURNAMENTS",
                style = MaterialTheme.typography.displaySmall,
                color = SoftWhite,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "COMPETITIVE FREE FIRE ESPORTS ARENA",
                style = MaterialTheme.typography.labelMedium,
                color = ElectricCyan,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .width(200.dp)
                    .height(4.dp)
                    .clip(CircleShape),
                color = ElectricCyan,
                trackColor = ElevatedNavy
            )
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var autoCheckDone by remember { mutableStateOf(false) }
    val runtimeSha1 = remember(context) { AuthHelper.getAppSigningSha1(context) }
    val hasWebClientId = remember(context) { AuthHelper.isWebClientConfigured(context) }
    val sha1Mismatch = runtimeSha1 != null && !runtimeSha1.equals(AuthHelper.REGISTERED_DEBUG_SHA1, ignoreCase = true)

    LaunchedEffect(Unit) {
        AuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                autoCheckDone = true
                onAuthSuccess()
            },
            onUnauthenticated = {
                autoCheckDone = true
            },
            scope = scope
        )
    }

    CyberSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .height(168.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_arena),
                    contentDescription = "SK Tournaments Arena",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, DeepSpaceBlack.copy(alpha = 0.9f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    StatusChip(label = "ARENA ONLINE", color = ElectricCyan)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "SK TOURNAMENTS",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SoftWhite
                    )
                    Text(
                        text = "Competitive Free Fire Esports & F Coin Arena",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            HoloGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                accentColor = ElectricCyan,
                secondaryAccent = NeonViolet
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FCoin3D(size = 48.dp, animateSpin = false)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ENTER THE ARENA",
                            style = MaterialTheme.typography.titleLarge,
                            color = SoftWhite
                        )
                        Text(
                            text = "Sign in with Google to sync your F Coins, Match Rooms, and Arena Ranks.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                FeatureBulletRow(Icons.Filled.EmojiEvents, "Solo, Duo & Squad Free Fire Tournaments", PremiumGold)
                Spacer(modifier = Modifier.height(6.dp))
                FeatureBulletRow(Icons.Filled.Bolt, "Unified F Coin Rewards & Coupon Vault", SilverLight)
                Spacer(modifier = Modifier.height(6.dp))
                FeatureBulletRow(Icons.Filled.Security, "Protected Room Credentials & JazzCash Wallet", SuccessGreen)

                Spacer(modifier = Modifier.height(16.dp))

                if (!hasWebClientId || sha1Mismatch) {
                    Surface(
                        color = PremiumGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PremiumGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (!hasWebClientId) {
                                    "Firebase config missing in this APK build (GOOGLE_SERVICES_JSON)."
                                } else {
                                    "Signing SHA-1 mismatch in this APK build!"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = PremiumGold
                            )
                            Text(
                                text = "APK SHA-1: ${runtimeSha1 ?: "unknown"}\nExpected: ${AuthHelper.REGISTERED_DEBUG_SHA1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SoftWhite
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Surface(
                        color = ErrorRed.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                CyberNeonButton(
                    text = if (isLoading) "CONNECTING..." else "SIGN IN WITH GOOGLE",
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        AuthHelper.onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                SoundEffectsManager.playSuccess()
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                SoundEffectsManager.playError()
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = { detail ->
                                SoundEffectsManager.playError()
                                isLoading = false
                                errorMessage = buildString {
                                    append("Google Sign-In was cancelled")
                                    if (!detail.isNullOrBlank()) append(": $detail")
                                    if (sha1Mismatch) {
                                        append("\n(APK SHA-1 $runtimeSha1 does not match registered Firebase key)")
                                    }
                                }
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "google_sign_in_button",
                    enabled = autoCheckDone && !isLoading,
                    loading = isLoading || !autoCheckDone,
                    primaryColor = ElectricCyan,
                    secondaryColor = NeonViolet
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Protected by Firebase Authentication & Zero-Trust Rules.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun FeatureBulletRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = SoftWhite)
    }
}
