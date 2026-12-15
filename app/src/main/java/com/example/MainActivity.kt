package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.SoundEffectsManager
import com.example.data.*
import com.example.notifications.ArenaNotificationHelper
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TOURNAMENTS("Arenas", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_tournaments"),
    WALLET("Wallet", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet"),
    LEADERBOARD("Ranks", Icons.Filled.Leaderboard, Icons.Outlined.Leaderboard, "nav_leaderboard"),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SKTournamentsTheme {
                SKTournamentsRoot()
            }
        }
    }
}

@Composable
private fun SKTournamentsRoot() {
    var splashDone by remember { mutableStateOf(false) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (!splashDone) {
        CinematicSplashScreen(onFinished = { splashDone = true })
    } else if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(currentUser!!.uid) {
            AuthenticatedArenaApp(firebaseUser = currentUser!!)
        }
    }
}

@Composable
private fun AuthenticatedArenaApp(firebaseUser: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val db = remember(context) {
        val dbId = context.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }
    val mainViewModel: MainViewModel = viewModel(
        key = "main_${firebaseUser.uid}",
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    repository = TournamentRepository(db),
                    prefsRepository = UserPreferencesRepository(context.applicationContext),
                    currentUserId = firebaseUser.uid
                )
            }
        }
    )

    val isAdminUser = remember(firebaseUser.uid, firebaseUser.email, firebaseUser.isEmailVerified) {
        AuthHelper.isAuthorizedAdmin(firebaseUser)
    }

    val adminViewModel: AdminViewModel? = if (isAdminUser) {
        viewModel(
            key = "admin_${firebaseUser.uid}",
            factory = viewModelFactory {
                initializer {
                    AdminViewModel(
                        adminRepo = AdminRepository(db),
                        adminUid = firebaseUser.uid
                    )
                }
            }
        )
    } else {
        null
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(firebaseUser.uid) {
        mainViewModel.bootstrapProfile(firebaseUser)
        ArenaNotificationHelper.ensureChannels(context)
        ArenaNotificationHelper.scheduleBackgroundSyncJob(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ArenaNotificationHelper.hasNotificationPermission(context)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val userState by mainViewModel.userProfile.collectAsStateWithLifecycle()
    val user = (userState as? UiState.Success)?.data
    val tournamentsState by mainViewModel.tournaments.collectAsStateWithLifecycle()
    val tournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
    val leaderboardState by mainViewModel.leaderboard.collectAsStateWithLifecycle()
    val leaderboard = (leaderboardState as? UiState.Success)?.data.orEmpty()

    val appSettings by mainViewModel.appSettings.collectAsStateWithLifecycle()
    val paymentSettings by mainViewModel.paymentSettings.collectAsStateWithLifecycle()
    val events by mainViewModel.events.collectAsStateWithLifecycle()
    val news by mainViewModel.news.collectAsStateWithLifecycle()
    val ads by mainViewModel.advertisements.collectAsStateWithLifecycle()
    val notifications by mainViewModel.notifications.collectAsStateWithLifecycle()
    val deposits by mainViewModel.deposits.collectAsStateWithLifecycle()
    val withdrawals by mainViewModel.withdrawals.collectAsStateWithLifecycle()
    val transactions by mainViewModel.transactions.collectAsStateWithLifecycle()
    val coinLedger by mainViewModel.coinLedger.collectAsStateWithLifecycle()
    val couponRedemptions by mainViewModel.couponRedemptions.collectAsStateWithLifecycle()
    val supportTickets by mainViewModel.supportTickets.collectAsStateWithLifecycle()
    val publishedResults by mainViewModel.publishedResults.collectAsStateWithLifecycle()
    val localPrefs by mainViewModel.localPrefs.collectAsStateWithLifecycle()
    val mainBusy by mainViewModel.isBusy.collectAsStateWithLifecycle()
    val mainFeedback by mainViewModel.feedback.collectAsStateWithLifecycle()
    val coinCelebration by mainViewModel.coinCelebration.collectAsStateWithLifecycle()

    val adminFeedback by (adminViewModel?.feedback?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(null) })

    val activeFeedback = adminFeedback ?: mainFeedback

    LaunchedEffect(localPrefs.soundEffectsEnabled) {
        SoundEffectsManager.enabled = localPrefs.soundEffectsEnabled
    }

    var lastObservedCoins by remember(firebaseUser.uid) { mutableStateOf<Long?>(null) }
    LaunchedEffect(user?.novaCoins) {
        val currentCoins = user?.novaCoins ?: return@LaunchedEffect
        val prev = lastObservedCoins
        if (prev != null && currentCoins > prev) {
            SoundEffectsManager.playCoinChime()
        }
        lastObservedCoins = currentCoins
    }

    LaunchedEffect(tournaments, localPrefs.matchRemindersEnabled) {
        if (localPrefs.matchRemindersEnabled) {
            val now = System.currentTimeMillis()
            tournaments
                .filter { it.matchTimestampMillis > now && it.status in setOf("UPCOMING", "OPEN", "LIVE") }
                .forEach { t ->
                    ArenaNotificationHelper.scheduleTournamentAlarm(
                        context = context,
                        tournamentId = t.id,
                        title = t.title,
                        matchTimestampMillis = t.matchTimestampMillis,
                        matchTimeLabel = t.matchTime
                    )
                }
        }
    }

    LaunchedEffect(deposits) {
        deposits
            .filter { it.status == "APPROVED" }
            .forEach { dep ->
                val key = "dep_approved_${dep.id}"
                if (ArenaNotificationHelper.markNotified(context, key)) {
                    SoundEffectsManager.playCoinChime()
                    ArenaNotificationHelper.showSystemNotification(
                        context = context,
                        channelId = ArenaNotificationHelper.CHANNEL_DIAMONDS,
                        uniqueKey = key,
                        title = "F Coin Request Approved!",
                        body = "+${dep.requestedFCoins} F Coins credited (TID: ${dep.transactionRef})."
                    )
                }
            }
    }

    LaunchedEffect(notifications) {
        notifications
            .filter { !it.read }
            .forEach { n ->
                val key = "notif_${n.id}"
                if (ArenaNotificationHelper.markNotified(context, key)) {
                    val channel = when (n.category.uppercase()) {
                        "WALLET" -> ArenaNotificationHelper.CHANNEL_DIAMONDS
                        "TOURNAMENT" -> ArenaNotificationHelper.CHANNEL_MATCHES
                        else -> ArenaNotificationHelper.CHANNEL_GENERAL
                    }
                    when (n.category.uppercase()) {
                        "WINNER" -> SoundEffectsManager.playVictoryFanfare()
                        "WALLET" -> SoundEffectsManager.playCoinChime()
                        "TOURNAMENT" -> SoundEffectsManager.playTournamentAlert()
                        else -> SoundEffectsManager.playSuccess()
                    }
                    ArenaNotificationHelper.showSystemNotification(
                        context = context,
                        channelId = channel,
                        uniqueKey = key,
                        title = n.title,
                        body = n.body
                    )
                }
            }
    }

    LaunchedEffect(activeFeedback?.id) {
        if (activeFeedback != null) {
            if (activeFeedback.isError) {
                SoundEffectsManager.playError()
            } else {
                SoundEffectsManager.playSuccess()
            }
            delay(3600L)
            mainViewModel.clearFeedback()
            adminViewModel?.clearFeedback()
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var selectedTournament by remember { mutableStateOf<Tournament?>(null) }
    var showNotifications by remember { mutableStateOf(false) }
    var showRecentActivities by remember { mutableStateOf(false) }
    var showAdminPanel by remember { mutableStateOf(false) }

    BackHandler(enabled = showAdminPanel || selectedTournament != null || showNotifications || showRecentActivities) {
        SoundEffectsManager.playClick()
        when {
            showNotifications -> showNotifications = false
            showAdminPanel -> showAdminPanel = false
            selectedTournament != null -> selectedTournament = null
            showRecentActivities -> showRecentActivities = false
        }
    }

    val performLogout: () -> Unit = {
        AuthHelper.signOut(credentialManager, scope)
    }

    CyberSpaceBackground(lowMotionMode = localPrefs.lowMotionMode) {
        if (appSettings.maintenanceMode && !isAdminUser) {
            MaintenanceBlockedScreen(
                supportEmail = appSettings.supportEmail,
                onLogout = performLogout
            )
        } else if (user != null && user.accountStatus != "active" && !isAdminUser) {
            SuspendedAccountScreen(
                user = user,
                supportEmail = appSettings.supportEmail,
                onLogout = performLogout
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (!useNavRail && !showAdminPanel && selectedTournament == null && !showRecentActivities) {
                            NavigationBar(
                                containerColor = MidnightNavy.copy(alpha = 0.96f),
                                contentColor = SoftWhite
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            SoundEffectsManager.playClick()
                                            currentTab = tab
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = ElectricCyan,
                                            selectedTextColor = ElectricCyan,
                                            unselectedIconColor = MutedSlate,
                                            unselectedTextColor = MutedSlate,
                                            indicatorColor = ElectricCyan.copy(alpha = 0.16f)
                                        ),
                                        modifier = Modifier.testTag(tab.tag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail && !showAdminPanel && selectedTournament == null && !showRecentActivities) {
                            NavigationRail(
                                containerColor = MidnightNavy.copy(alpha = 0.94f),
                                contentColor = SoftWhite
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            SoundEffectsManager.playClick()
                                            currentTab = tab
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = ElectricCyan,
                                            selectedTextColor = ElectricCyan,
                                            unselectedIconColor = MutedSlate,
                                            unselectedTextColor = MutedSlate,
                                            indicatorColor = ElectricCyan.copy(alpha = 0.16f)
                                        ),
                                        modifier = Modifier.testTag("${tab.tag}_rail")
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            when {
                                showAdminPanel && isAdminUser && adminViewModel != null -> {
                                    AdminCommandCenterScreen(
                                        mainViewModel = mainViewModel,
                                        adminViewModel = adminViewModel,
                                        onBack = { showAdminPanel = false }
                                    )
                                }
                                selectedTournament != null -> {
                                    val liveTour = tournaments.firstOrNull { it.id == selectedTournament!!.id }
                                        ?: selectedTournament!!
                                    val participation by remember(liveTour.id) {
                                        mainViewModel.observeParticipation(liveTour.id)
                                    }.collectAsStateWithLifecycle(initialValue = null)
                                    val roomSecret by remember(liveTour.id, participation?.status) {
                                        mainViewModel.observeRoomCredentials(liveTour.id)
                                    }.collectAsStateWithLifecycle(initialValue = null)

                                    TournamentDetailScreen(
                                        tournament = liveTour,
                                        user = user,
                                        participation = participation,
                                        roomSecret = roomSecret,
                                        isBusy = mainBusy,
                                        onBack = { selectedTournament = null },
                                        onJoin = { ffUid, ffIgn, teamName, teammates ->
                                            mainViewModel.joinTournament(
                                                tournamentId = liveTour.id,
                                                freeFireUid = ffUid,
                                                freeFireIgn = ffIgn,
                                                teamName = teamName,
                                                teammates = teammates,
                                                onSuccess = {}
                                            )
                                        }
                                    )
                                }
                                showRecentActivities -> {
                                    RecentActivitiesScreen(
                                        transactions = transactions,
                                        coinLedger = coinLedger,
                                        isBusy = mainBusy,
                                        onClearAllActivities = mainViewModel::clearAllWalletHistory,
                                        onBack = { showRecentActivities = false }
                                    )
                                }
                                else -> {
                                    when (currentTab) {
                                        MainTab.HOME -> HomeScreen(
                                            user = user,
                                            appSettings = appSettings,
                                            tournaments = tournaments,
                                            notifications = notifications,
                                            lowMotionMode = localPrefs.lowMotionMode,
                                            isAdminUser = isAdminUser,
                                            isBusy = mainBusy,
                                            onOpenNotifications = { showNotifications = true },
                                            onOpenTournaments = { currentTab = MainTab.TOURNAMENTS },
                                            onOpenWallet = { currentTab = MainTab.WALLET },
                                            onOpenProfile = { currentTab = MainTab.PROFILE },
                                            onSelectTournament = { selectedTournament = it },
                                            onSaveQuickSetup = { username, fullName, phone, ffUid, ffIgn ->
                                                mainViewModel.updateProfile(
                                                    username = username,
                                                    fullName = fullName,
                                                    phone = phone,
                                                    freeFireUid = ffUid,
                                                    freeFireIgn = ffIgn,
                                                    avatarUri = user?.avatarUri ?: ""
                                                )
                                            },
                                            onOpenAdminPanel = { if (isAdminUser) showAdminPanel = true }
                                        )
                                        MainTab.TOURNAMENTS -> TournamentsScreen(
                                            tournaments = tournaments,
                                            onSelectTournament = { selectedTournament = it }
                                        )
                                        MainTab.WALLET -> WalletScreen(
                                            user = user,
                                            paymentSettings = paymentSettings,
                                            deposits = deposits,
                                            withdrawals = withdrawals,
                                            transactions = transactions,
                                            coinLedger = coinLedger,
                                            couponRedemptions = couponRedemptions,
                                            lowMotionMode = localPrefs.lowMotionMode,
                                            isBusy = mainBusy,
                                            onSubmitDeposit = { amountFCoins, tid, note, proofUri, onDone ->
                                                mainViewModel.submitDeposit(
                                                    username = user?.username ?: "Player",
                                                    amountFCoins = amountFCoins,
                                                    transactionRef = tid,
                                                    proofNote = note,
                                                    proofImageUri = proofUri,
                                                    onSuccess = onDone
                                                )
                                            },
                                            onDeleteDeposit = mainViewModel::deleteDepositRequest,
                                            onClearAllDeposits = mainViewModel::clearAllDeposits,
                                            onRequestWithdrawal = { amount, method, holder, accNum, details ->
                                                mainViewModel.requestWithdrawal(
                                                    amount = amount,
                                                    method = method,
                                                    holderName = holder,
                                                    accountNumber = accNum,
                                                    details = details,
                                                    onSuccess = {}
                                                )
                                            },
                                            onClearAllWithdrawals = mainViewModel::clearAllWithdrawals,
                                            onClearAllWalletHistory = mainViewModel::clearAllWalletHistory,
                                            onRedeemCoupon = { code -> mainViewModel.redeemCoupon(code) }
                                        )
                                        MainTab.LEADERBOARD -> LeaderboardScreen(
                                            leaderboard = leaderboard,
                                            lowMotionMode = localPrefs.lowMotionMode
                                        )
                                        MainTab.PROFILE -> ProfileAndSettingsScreen(
                                            user = user,
                                            appSettings = appSettings,
                                            supportTickets = supportTickets,
                                            localPrefs = localPrefs,
                                            isAdminUser = isAdminUser,
                                            isBusy = mainBusy,
                                            observeTicketMessages = mainViewModel::observeTicketMessages,
                                            onUpdateProfile = mainViewModel::updateProfile,
                                            onSubmitSupportTicket = { cat, title, desc, uri, tourId, txId, onDone ->
                                                if (user != null) {
                                                    mainViewModel.submitSupportTicket(
                                                        user, cat, title, desc, uri, tourId, txId, onDone
                                                    )
                                                }
                                            },
                                            onReplySupportTicket = mainViewModel::replySupportTicket,
                                            onSetSoundEffects = mainViewModel::setSoundEffects,
                                            onSetHaptics = mainViewModel::setHaptics,
                                            onSetMatchReminders = mainViewModel::setMatchReminders,
                                            onSetPromoAlerts = mainViewModel::setPromoAlerts,
                                            onSetLowMotionMode = mainViewModel::setLowMotionMode,
                                            onOpenRecentActivities = { showRecentActivities = true },
                                            onOpenAdminPanel = { if (isAdminUser) showAdminPanel = true },
                                            onLogout = performLogout
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top Floating Feedback Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentAlignment = Alignment.TopCenter
        ) {
            FeedbackBannerOverlay(
                banner = activeFeedback?.let { FeedbackBannerState(it.message, it.isError) },
                onDismiss = {
                    mainViewModel.clearFeedback()
                    adminViewModel?.clearFeedback()
                }
            )
        }

        if (showNotifications) {
            NotificationsModalDialog(
                notifications = notifications,
                isBusy = mainBusy,
                onMarkRead = mainViewModel::markNotificationRead,
                onClearAll = mainViewModel::clearAllNotifications,
                onDismiss = { showNotifications = false }
            )
        }

        CoinRewardRevealOverlay(
            amount = coinCelebration,
            onDismiss = mainViewModel::dismissCoinCelebration
        )
    }
}

@Composable
private fun MaintenanceBlockedScreen(
    supportEmail: String,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        HoloGlassCard(accentColor = PremiumGold, secondaryAccent = ErrorRed) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Filled.Build, contentDescription = null, tint = PremiumGold, modifier = Modifier.size(48.dp))
                Text("ARENA MAINTENANCE", style = MaterialTheme.typography.headlineSmall, color = SoftWhite)
                Text(
                    "SK Tournaments is undergoing scheduled server upgrades. Please check back shortly or contact $supportEmail.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate,
                    textAlign = TextAlign.Center
                )
                CyberOutlinedButton(text = "SIGN OUT", onClick = onLogout, accentColor = ElectricCyan)
            }
        }
    }
}

@Composable
private fun SuspendedAccountScreen(
    user: UserProfile,
    supportEmail: String,
    onLogout: () -> Unit
) {
    val isTempBan = user.accountStatus == "suspended"
    val expiryText = remember(user.banExpiresAtMillis) {
        if (user.banExpiresAtMillis > 0L) {
            java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault())
                .format(java.util.Date(user.banExpiresAtMillis))
        } else ""
    }
    val hasExpired = isTempBan && user.banExpiresAtMillis > 0L && System.currentTimeMillis() >= user.banExpiresAtMillis

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        HoloGlassCard(accentColor = ErrorRed, secondaryAccent = NeonViolet) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Filled.GppBad, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(48.dp))
                Text(
                    text = if (isTempBan) "TEMPORARILY BANNED" else "PERMANENTLY BANNED",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ErrorRed
                )
                if (user.banReason.isNotBlank()) {
                    Text(
                        text = "Reason: ${user.banReason}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftWhite,
                        textAlign = TextAlign.Center
                    )
                }
                if (isTempBan && expiryText.isNotBlank()) {
                    Text(
                        text = if (hasExpired) {
                            "Ban timer ended on $expiryText. Please ask Admin ($supportEmail) to restore access."
                        } else {
                            "Ban Expires: $expiryText"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = PremiumGold,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = "Your account access is restricted (${user.accountStatus}). Contact $supportEmail for review.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate,
                        textAlign = TextAlign.Center
                    )
                }
                CyberOutlinedButton(text = "SIGN OUT", onClick = onLogout, accentColor = ErrorRed)
            }
        }
    }
}
