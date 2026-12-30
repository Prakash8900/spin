package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.GameAudioManager
import com.example.data.WithdrawalStatus
import com.example.data.firebase.FirestoreCloudRepository
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.signOutGoogle
import com.example.ui.AdminTab
import com.example.ui.AppMode
import com.example.ui.FeedbackBanner
import com.example.ui.SpinEarnViewModel
import com.example.ui.UserTab
import com.example.ui.components.ConfettiBurstOverlay
import com.example.ui.components.FeedbackToastOverlay
import com.example.ui.formatPoints
import com.example.ui.games.CasinoGameActions
import com.example.ui.games.LocalConfettiTrigger
import com.example.ui.games.LocalGameAudio
import com.example.ui.screens.AdminAuthScreen
import com.example.ui.screens.AdminGamesScreen
import com.example.ui.screens.AdminOverviewScreen
import com.example.ui.screens.AdminPayoutsScreen
import com.example.ui.screens.AdminTicketsScreen
import com.example.ui.screens.AdminUsersScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RedeemScreen
import com.example.ui.screens.UserHomeScreen
import com.example.ui.theme.SpinEarnTheme
import com.example.ui.theme.SpinEarnTokens
import com.example.util.ReferralLinks
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var incomingDeepLinkRef = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incomingDeepLinkRef.value = intent?.data?.getQueryParameter("ref")
        setContent {
            SpinEarnTheme {
                SpinEarnAuthGate(initialReferralCode = incomingDeepLinkRef.value)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingDeepLinkRef.value = intent.data?.getQueryParameter("ref")
    }
}

@Composable
private fun SpinEarnAuthGate(initialReferralCode: String? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var firebaseUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingRefCode by rememberSaveable { mutableStateOf<String?>(null) }
    var openOwnerPortalOnAuth by rememberSaveable { mutableStateOf(false) }
    var authErrorBanner by remember { mutableStateOf<FeedbackBanner?>(null) }

    LaunchedEffect(initialReferralCode) {
        if (!initialReferralCode.isNullOrBlank()) {
            pendingRefCode = ReferralLinks.extractCode(initialReferralCode)
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            firebaseUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (firebaseUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { firebaseUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    LaunchedEffect(authErrorBanner?.id) {
        if (authErrorBanner != null) {
            delay(3500)
            authErrorBanner = null
        }
    }

    val currentFbUser = firebaseUser
    if (currentFbUser == null) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (openOwnerPortalOnAuth) {
                AdminAuthScreen(
                    currentEmail = null,
                    onAuthSuccess = {
                        firebaseUser = Firebase.auth.currentUser
                    },
                    onAuthError = { msg -> authErrorBanner = FeedbackBanner(msg, true) },
                    onBackToUserApp = { openOwnerPortalOnAuth = false }
                )
            } else {
                AuthScreen(
                    incomingReferralCode = pendingRefCode,
                    onConsumeIncomingReferral = {},
                    onReferralCodeReady = { code -> if (code.length >= 3) pendingRefCode = code },
                    onAuthSuccess = { firebaseUser = Firebase.auth.currentUser },
                    onAuthError = { msg -> authErrorBanner = FeedbackBanner(msg, true) },
                    onOpenAdminPortal = { openOwnerPortalOnAuth = true }
                )
            }
            FeedbackToastOverlay(
                banner = authErrorBanner,
                onDismiss = { authErrorBanner = null },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
            )
        }
    } else {
        val uid = currentFbUser.uid
        val email = currentFbUser.email
        val startInAdmin = openOwnerPortalOnAuth
        key(uid) {
            val cloudRepo = remember(uid) { FirestoreCloudRepository(context.applicationContext) }
            val vm: SpinEarnViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        SpinEarnViewModel(
                            uid = uid,
                            cloud = cloudRepo,
                            pendingReferralCode = pendingRefCode
                        )
                    }
                }
            )
            LaunchedEffect(startInAdmin) {
                if (startInAdmin) {
                    vm.openAdminPortal()
                    openOwnerPortalOnAuth = false
                }
            }
            SpinEarnRootApp(
                vm = vm,
                currentUserEmail = email,
                onSignOut = {
                    signOutGoogle(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = {
                            openOwnerPortalOnAuth = false
                            firebaseUser = null
                        }
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpinEarnRootApp(
    vm: SpinEarnViewModel,
    currentUserEmail: String?,
    onSignOut: () -> Unit
) {
    val appMode by vm.appMode.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val selectedUserTab by vm.selectedUserTab.collectAsStateWithLifecycle()
    val selectedGameId by vm.selectedGameId.collectAsStateWithLifecycle()
    val userActivities by vm.userActivities.collectAsStateWithLifecycle()
    val userWithdrawals by vm.userWithdrawals.collectAsStateWithLifecycle()
    val userTickets by vm.userTickets.collectAsStateWithLifecycle()

    val adminVerified by vm.adminVerified.collectAsStateWithLifecycle()
    val selectedAdminTab by vm.selectedAdminTab.collectAsStateWithLifecycle()
    val allUsers by vm.allUsers.collectAsStateWithLifecycle()
    val totalUsers by vm.totalUsers.collectAsStateWithLifecycle()
    val totalPoints by vm.totalPointsInSystem.collectAsStateWithLifecycle()
    val pendingWithdrawalCount by vm.pendingWithdrawalCount.collectAsStateWithLifecycle()
    val allWithdrawals by vm.allWithdrawals.collectAsStateWithLifecycle()
    val openTicketCount by vm.openTicketCount.collectAsStateWithLifecycle()
    val allTickets by vm.allTickets.collectAsStateWithLifecycle()
    val inspectedActivities by vm.inspectedUserActivities.collectAsStateWithLifecycle()

    val gameConfigsList by vm.gameConfigsList.collectAsStateWithLifecycle()
    val gameConfigsMap by vm.gameConfigsMap.collectAsStateWithLifecycle()
    val economySettings by vm.economySettings.collectAsStateWithLifecycle()
    val allCustomAds by vm.allCustomAds.collectAsStateWithLifecycle()
    val activeCustomAds by vm.activeCustomAds.collectAsStateWithLifecycle()
    val referredUsers by vm.referredUsers.collectAsStateWithLifecycle()
    val referralBonusEarned by vm.referralBonusEarned.collectAsStateWithLifecycle()
    val adViewsToday by vm.adViewsToday.collectAsStateWithLifecycle()
    val userTopUps by vm.userTopUps.collectAsStateWithLifecycle()
    val allTopUps by vm.allTopUps.collectAsStateWithLifecycle()
    val pendingTopUpCount by vm.pendingTopUpCount.collectAsStateWithLifecycle()

    val feedback by vm.feedback.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val audio = remember(context) { GameAudioManager.getInstance(context) }
    val sfxEnabled by audio.sfxEnabled.collectAsStateWithLifecycle()
    val musicEnabled by audio.musicEnabled.collectAsStateWithLifecycle()
    var confettiKey by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner, audio) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> audio.onForeground()
                Lifecycle.Event.ON_PAUSE -> audio.onBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audio.onBackground()
        }
    }

    LaunchedEffect(feedback?.id) {
        if (feedback != null) {
            delay(3200)
            vm.clearFeedback()
        }
    }

    BackHandler(enabled = appMode == AppMode.ADMIN_PORTAL && selectedAdminTab != AdminTab.OVERVIEW) {
        vm.selectAdminTab(AdminTab.OVERVIEW)
    }
    BackHandler(enabled = appMode == AppMode.ADMIN_PORTAL && selectedAdminTab == AdminTab.OVERVIEW) {
        vm.openUserApp()
    }
    BackHandler(enabled = appMode == AppMode.USER_APP && currentUser != null && selectedUserTab == UserTab.GAMES && selectedGameId != null) {
        vm.openGameById(null)
    }
    BackHandler(enabled = appMode == AppMode.USER_APP && currentUser != null && selectedUserTab != UserTab.HOME && !(selectedUserTab == UserTab.GAMES && selectedGameId != null)) {
        vm.selectUserTab(UserTab.HOME)
    }

    val casinoActions = remember(vm) {
        CasinoGameActions(
            startWager = vm::startWager,
            creditWin = vm::creditGameWin,
            settleInstant = vm::settleInstantGame
        )
    }

    CompositionLocalProvider(
        LocalGameAudio provides audio,
        LocalConfettiTrigger provides { confettiKey++ }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (appMode) {
                AppMode.ADMIN_PORTAL -> {
                    if (!adminVerified) {
                        AdminAuthScreen(
                            currentEmail = currentUserEmail,
                            onAuthSuccess = vm::refreshAdminStatus,
                            onAuthError = { msg -> vm.postMessage(msg, true) },
                            onBackToUserApp = vm::openUserApp
                        )
                    } else {
                        val extras = SpinEarnTokens.extras
                        Scaffold(
                            topBar = {
                                TopAppBar(
                                    title = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.AdminPanelSettings,
                                                contentDescription = null,
                                                tint = extras.plum,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "Admin • Cloud",
                                                style = MaterialTheme.typography.titleLarge
                                            )
                                        }
                                    },
                                    actions = {
                                        IconButton(
                                            onClick = vm::openUserApp,
                                            modifier = Modifier.testTag("switch_to_user_app_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SwitchAccount,
                                                contentDescription = "Switch to User App"
                                            )
                                        }
                                        IconButton(
                                            onClick = onSignOut,
                                            modifier = Modifier.testTag("admin_logout_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                                contentDescription = "Sign Out"
                                            )
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                )
                            },
                            bottomBar = {
                                NavigationBar(windowInsets = WindowInsets.navigationBars) {
                                    AdminTab.entries.forEach { tab ->
                                        val selected = selectedAdminTab == tab
                                        val icon = when (tab) {
                                            AdminTab.OVERVIEW -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
                                            AdminTab.GAMES -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
                                            AdminTab.PAYOUTS -> if (selected) Icons.Rounded.Payments else Icons.Outlined.Payments
                                            AdminTab.USERS -> if (selected) Icons.Rounded.Group else Icons.Outlined.Group
                                            AdminTab.TICKETS -> if (selected) Icons.Rounded.SupportAgent else Icons.Outlined.SupportAgent
                                        }
                                        val badgeCount = when (tab) {
                                            AdminTab.PAYOUTS -> pendingWithdrawalCount + pendingTopUpCount
                                            AdminTab.TICKETS -> openTicketCount
                                            else -> 0
                                        }
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { vm.selectAdminTab(tab) },
                                            icon = {
                                                if (badgeCount > 0) {
                                                    BadgedBox(badge = { Badge { Text("$badgeCount") } }) {
                                                        Icon(icon, contentDescription = tab.label)
                                                    }
                                                } else {
                                                    Icon(icon, contentDescription = tab.label)
                                                }
                                            },
                                            label = { Text(tab.label, maxLines = 1) },
                                            modifier = Modifier.testTag("admin_nav_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            when (selectedAdminTab) {
                                AdminTab.OVERVIEW -> AdminOverviewScreen(
                                    totalUsers = totalUsers,
                                    pendingWithdrawals = pendingWithdrawalCount,
                                    pendingTopUps = pendingTopUpCount,
                                    totalPoints = totalPoints,
                                    openTickets = openTicketCount,
                                    economy = economySettings,
                                    recentPending = allWithdrawals.filter { it.status == WithdrawalStatus.PENDING },
                                    onGoToTab = vm::selectAdminTab,
                                    onProcessWithdrawal = vm::processWithdrawal,
                                    modifier = Modifier.padding(innerPadding)
                                )
                                AdminTab.GAMES -> AdminGamesScreen(
                                    gameConfigs = gameConfigsList,
                                    customAds = allCustomAds,
                                    economy = economySettings,
                                    totalUserPoints = totalPoints,
                                    isBusy = isBusy,
                                    onUpdateGameConfig = vm::updateGameConfig,
                                    onUpdateEconomySettings = vm::updateEconomySettings,
                                    onSaveCustomAd = vm::saveCustomAd,
                                    onToggleCustomAd = vm::toggleCustomAd,
                                    onDeleteCustomAd = vm::deleteCustomAd,
                                    modifier = Modifier.padding(innerPadding)
                                )
                                AdminTab.PAYOUTS -> AdminPayoutsScreen(
                                    withdrawals = allWithdrawals,
                                    topUps = allTopUps,
                                    economy = economySettings,
                                    isBusy = isBusy,
                                    onProcessWithdrawal = vm::processWithdrawal,
                                    onProcessTopUp = vm::processTopUpRequest,
                                    onSavePaymentSettings = { upiId, payeeName, qrPath, note ->
                                        vm.updatePaymentSettings(upiId, payeeName, qrPath, note)
                                    },
                                    modifier = Modifier.padding(innerPadding)
                                )
                                AdminTab.USERS -> AdminUsersScreen(
                                    users = allUsers,
                                    inspectedActivities = inspectedActivities,
                                    isBusy = isBusy,
                                    onInspectUser = vm::inspectUser,
                                    onAdjustUser = vm::adjustUserAccount,
                                    modifier = Modifier.padding(innerPadding)
                                )
                                AdminTab.TICKETS -> AdminTicketsScreen(
                                    tickets = allTickets,
                                    isBusy = isBusy,
                                    onReplyTicket = vm::replyTicket,
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                        }
                    }
                }

                AppMode.USER_APP -> {
                    val user = currentUser
                    if (user == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        val extras = SpinEarnTokens.extras
                        Scaffold(
                            topBar = {
                                TopAppBar(
                                    title = {
                                        Text(
                                            text = when (selectedUserTab) {
                                                UserTab.HOME -> stringResource(R.string.app_name)
                                                UserTab.GAMES -> "Games Hub"
                                                UserTab.REDEEM -> "Redeem Points"
                                                UserTab.HISTORY -> "History"
                                                UserTab.PROFILE -> "Profile & Support"
                                            },
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                    },
                                    actions = {
                                        IconButton(
                                            onClick = audio::toggleSfx,
                                            modifier = Modifier.testTag("topbar_sfx_toggle")
                                        ) {
                                            Icon(
                                                imageVector = if (sfxEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                                contentDescription = if (sfxEnabled) "Mute sound effects" else "Enable sound effects",
                                                tint = if (sfxEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = audio::toggleMusic,
                                            modifier = Modifier.testTag("topbar_music_toggle")
                                        ) {
                                            Icon(
                                                imageVector = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                                                contentDescription = if (musicEnabled) "Stop background music" else "Play background music",
                                                tint = if (musicEnabled) extras.plum else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = extras.goldContainer,
                                            onClick = { vm.selectUserTab(UserTab.REDEEM) },
                                            modifier = Modifier
                                                .padding(end = 10.dp)
                                                .testTag("topbar_balance_chip")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.MonetizationOn,
                                                    contentDescription = null,
                                                    tint = extras.gold,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = formatPoints(user.points),
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = extras.onGoldContainer
                                                )
                                            }
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                )
                            },
                            bottomBar = {
                                NavigationBar(windowInsets = WindowInsets.navigationBars) {
                                    UserTab.entries.forEach { tab ->
                                        val selected = selectedUserTab == tab
                                        val icon = when (tab) {
                                            UserTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                                            UserTab.GAMES -> if (selected) Icons.Rounded.Casino else Icons.Outlined.Casino
                                            UserTab.REDEEM -> if (selected) Icons.Rounded.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
                                            UserTab.HISTORY -> if (selected) Icons.Rounded.History else Icons.Outlined.History
                                            UserTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
                                        }
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { vm.selectUserTab(tab) },
                                            icon = { Icon(icon, contentDescription = tab.label) },
                                            label = { Text(tab.label, maxLines = 1) },
                                            modifier = Modifier.testTag("user_nav_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            when (selectedUserTab) {
                                UserTab.HOME -> UserHomeScreen(
                                    user = user,
                                    recentActivities = userActivities,
                                    economy = economySettings,
                                    activeAdsCount = activeCustomAds.size,
                                    canClaimBonus = vm.canClaimDailyBonus(user),
                                    isBusy = isBusy,
                                    onClaimDailyBonus = vm::claimDailyBonus,
                                    onOpenGame = vm::openGame,
                                    onOpenGameById = vm::openGameById,
                                    onOpenAllGames = {
                                        vm.openGameById(null)
                                        vm.selectUserTab(UserTab.GAMES)
                                    },
                                    onOpenWatchAds = { vm.selectUserTab(UserTab.PROFILE) },
                                    onOpenRefer = { vm.selectUserTab(UserTab.PROFILE) },
                                    onViewAllHistory = { vm.selectUserTab(UserTab.HISTORY) },
                                    modifier = Modifier.padding(innerPadding)
                                )
                                UserTab.GAMES -> GamesScreen(
                                    user = user,
                                    selectedGameId = selectedGameId,
                                    gameConfigs = gameConfigsMap,
                                    onSelectGameId = vm::openGameById,
                                    onSpinWheel = vm::spinWheel,
                                    onPlaySlots = vm::playSlots,
                                    onScratchCard = vm::scratchCard,
                                    casinoActions = casinoActions,
                                    modifier = Modifier.padding(innerPadding)
                                )
                                UserTab.REDEEM -> RedeemScreen(
                                    user = user,
                                    withdrawals = userWithdrawals,
                                    isBusy = isBusy,
                                    onSubmitWithdrawal = vm::requestWithdrawal,
                                    modifier = Modifier.padding(innerPadding)
                                )
                                UserTab.HISTORY -> HistoryScreen(
                                    activities = userActivities,
                                    modifier = Modifier.padding(innerPadding)
                                )
                                UserTab.PROFILE -> ProfileScreen(
                                    user = user,
                                    tickets = userTickets,
                                    economy = economySettings,
                                    activeAds = activeCustomAds,
                                    referredUsers = referredUsers,
                                    referralBonusEarned = referralBonusEarned,
                                    adViewsToday = adViewsToday,
                                    topUps = userTopUps,
                                    sfxEnabled = sfxEnabled,
                                    musicEnabled = musicEnabled,
                                    isBusy = isBusy,
                                    onToggleSfx = audio::toggleSfx,
                                    onToggleMusic = audio::toggleMusic,
                                    onApplyReferralCode = vm::applyLateReferralCode,
                                    onClaimCustomAd = vm::claimCustomAdReward,
                                    onClaimRewardedAd = vm::claimRewardedAd,
                                    onRequestTopUp = vm::requestPointTopUp,
                                    onChangePassword = { _, _, _, onDone -> onDone() },
                                    onSubmitTicket = vm::submitSupportTicket,
                                    onOpenAdminPortal = vm::openAdminPortal,
                                    onLogout = onSignOut,
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                        }
                    }
                }
            }

            ConfettiBurstOverlay(
                burstKey = confettiKey,
                modifier = Modifier.fillMaxSize()
            )

            FeedbackToastOverlay(
                banner = feedback,
                onDismiss = vm::clearFeedback,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
            )
        }
    }
}
