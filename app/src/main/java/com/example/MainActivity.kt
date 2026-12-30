package com.example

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
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.WithdrawalStatus
import com.example.ui.AdminTab
import com.example.ui.AppMode
import com.example.ui.SpinEarnViewModel
import com.example.ui.UserTab
import com.example.ui.components.FeedbackToastOverlay
import com.example.ui.formatPoints
import com.example.ui.games.CasinoGameActions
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
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SpinEarnTheme {
                SpinEarnRootApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpinEarnRootApp(vm: SpinEarnViewModel = viewModel()) {
    val appMode by vm.appMode.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val selectedUserTab by vm.selectedUserTab.collectAsStateWithLifecycle()
    val selectedGameId by vm.selectedGameId.collectAsStateWithLifecycle()
    val userActivities by vm.userActivities.collectAsStateWithLifecycle()
    val userWithdrawals by vm.userWithdrawals.collectAsStateWithLifecycle()
    val userTickets by vm.userTickets.collectAsStateWithLifecycle()

    val adminConfigured by vm.adminConfigured.collectAsStateWithLifecycle()
    val adminLoggedIn by vm.adminLoggedIn.collectAsStateWithLifecycle()
    val adminUsername by vm.adminUsername.collectAsStateWithLifecycle()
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
    val referredUsers by vm.referredUsers.collectAsStateWithLifecycle()
    val referralBonusEarned by vm.referralBonusEarned.collectAsStateWithLifecycle()
    val adViewsToday by vm.adViewsToday.collectAsStateWithLifecycle()
    val userTopUps by vm.userTopUps.collectAsStateWithLifecycle()
    val allTopUps by vm.allTopUps.collectAsStateWithLifecycle()
    val pendingTopUpCount by vm.pendingTopUpCount.collectAsStateWithLifecycle()

    val feedback by vm.feedback.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    // Auto-dismiss transient feedback toast after 3.2 seconds
    LaunchedEffect(feedback?.id) {
        if (feedback != null) {
            delay(3200)
            vm.clearFeedback()
        }
    }

    // Native Back Navigation across modes and tabs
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

    Box(modifier = Modifier.fillMaxSize()) {
        when (appMode) {
            AppMode.ADMIN_PORTAL -> {
                if (adminConfigured == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (!adminLoggedIn) {
                    AdminAuthScreen(
                        isConfigured = adminConfigured == true,
                        isBusy = isBusy,
                        onSetupAdmin = vm::setupAdminAccount,
                        onLoginAdmin = vm::loginAdmin,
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
                                            text = "Admin • ${adminUsername ?: "Panel"}",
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
                                        onClick = vm::logoutAdmin,
                                        modifier = Modifier.testTag("admin_logout_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                                            contentDescription = "Admin Logout"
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
                                economy = economySettings,
                                totalUserPoints = totalPoints,
                                isBusy = isBusy,
                                onUpdateGameConfig = vm::updateGameConfig,
                                onUpdateEconomySettings = vm::updateEconomySettings,
                                modifier = Modifier.padding(innerPadding)
                            )
                            AdminTab.PAYOUTS -> AdminPayoutsScreen(
                                withdrawals = allWithdrawals,
                                topUps = allTopUps,
                                onProcessWithdrawal = vm::processWithdrawal,
                                onProcessTopUp = vm::processTopUpRequest,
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
                    AuthScreen(
                        isBusy = isBusy,
                        onLogin = vm::loginUser,
                        onRegister = vm::registerUser,
                        onOpenAdminPortal = vm::openAdminPortal
                    )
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
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = extras.goldContainer,
                                        onClick = { vm.selectUserTab(UserTab.REDEEM) },
                                        modifier = Modifier
                                            .padding(end = 12.dp)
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
                                canClaimBonus = vm.canClaimDailyBonus(user),
                                isBusy = isBusy,
                                onClaimDailyBonus = vm::claimDailyBonus,
                                onOpenGame = vm::openGame,
                                onOpenGameById = vm::openGameById,
                                onOpenAllGames = {
                                    vm.openGameById(null)
                                    vm.selectUserTab(UserTab.GAMES)
                                },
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
                                referredUsers = referredUsers,
                                referralBonusEarned = referralBonusEarned,
                                adViewsToday = adViewsToday,
                                topUps = userTopUps,
                                isBusy = isBusy,
                                onApplyReferralCode = vm::applyLateReferralCode,
                                onClaimRewardedAd = vm::claimRewardedAd,
                                onRequestTopUp = vm::requestPointTopUp,
                                onChangePassword = vm::changePassword,
                                onSubmitTicket = vm::submitSupportTicket,
                                onOpenAdminPortal = vm::openAdminPortal,
                                onLogout = vm::logoutUser,
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                    }
                }
            }
        }

        // Top floating feedback banner
        FeedbackToastOverlay(
            banner = feedback,
            onDismiss = vm::clearFeedback,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        )
    }
}
