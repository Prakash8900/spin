package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityLogEntity
import com.example.data.EconomySettingsEntity
import com.example.data.GameConfigEntity
import com.example.data.GameRules
import com.example.data.RepoResult
import com.example.data.ScratchOutcome
import com.example.data.SlotOutcome
import com.example.data.SpinEarnDatabase
import com.example.data.SpinEarnRepository
import com.example.data.SpinOutcome
import com.example.data.SupportTicketEntity
import com.example.data.SupportTicketWithUser
import com.example.data.TopUpRequestEntity
import com.example.data.TopUpWithUser
import com.example.data.UserEntity
import com.example.data.WithdrawalEntity
import com.example.data.WithdrawalWithUser
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppMode {
    USER_APP,
    ADMIN_PORTAL
}

enum class UserTab(val label: String) {
    HOME("Home"),
    GAMES("Games"),
    REDEEM("Redeem"),
    HISTORY("History"),
    PROFILE("Profile")
}

enum class GameMode(val label: String) {
    SPIN("Spin Wheel"),
    SLOTS("Slots"),
    SCRATCH("Scratch")
}

enum class AdminTab(val label: String) {
    OVERVIEW("Overview"),
    GAMES("Games"),
    PAYOUTS("Payouts"),
    USERS("Users"),
    TICKETS("Tickets")
}

data class FeedbackBanner(
    val message: String,
    val isError: Boolean,
    val id: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalCoroutinesApi::class)
class SpinEarnViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = SpinEarnRepository(SpinEarnDatabase.getInstance(application))

    private val _appMode = MutableStateFlow(AppMode.USER_APP)
    val appMode: StateFlow<AppMode> = _appMode.asStateFlow()

    private val _selectedUserTab = MutableStateFlow(UserTab.HOME)
    val selectedUserTab: StateFlow<UserTab> = _selectedUserTab.asStateFlow()

    private val _selectedGameMode = MutableStateFlow(GameMode.SPIN)
    val selectedGameMode: StateFlow<GameMode> = _selectedGameMode.asStateFlow()

    private val _selectedGameId = MutableStateFlow<GameId?>(null)
    val selectedGameId: StateFlow<GameId?> = _selectedGameId.asStateFlow()

    private val _selectedAdminTab = MutableStateFlow(AdminTab.OVERVIEW)
    val selectedAdminTab: StateFlow<AdminTab> = _selectedAdminTab.asStateFlow()

    private val _feedback = MutableStateFlow<FeedbackBanner?>(null)
    val feedback: StateFlow<FeedbackBanner?> = _feedback.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // --- Session & Auth Flows ---
    val sessionUserId: StateFlow<Long?> = repo.observeSessionUserId()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentUser: StateFlow<UserEntity?> = sessionUserId
        .flatMapLatest { id -> if (id != null) repo.observeUser(id) else flowOf(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val userActivities: StateFlow<List<ActivityLogEntity>> = sessionUserId
        .flatMapLatest { id -> if (id != null) repo.observeUserActivities(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userWithdrawals: StateFlow<List<WithdrawalEntity>> = sessionUserId
        .flatMapLatest { id -> if (id != null) repo.observeUserWithdrawals(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userTickets: StateFlow<List<SupportTicketEntity>> = sessionUserId
        .flatMapLatest { id -> if (id != null) repo.observeUserTickets(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Admin Flows ---
    val adminConfigured: StateFlow<Boolean?> = repo.observeAdminConfigured()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val adminLoggedIn: StateFlow<Boolean> = repo.observeAdminLoggedIn()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val adminUsername: StateFlow<String?> = repo.observeAdminUsername()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allUsers: StateFlow<List<UserEntity>> = repo.observeAllUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalUsers: StateFlow<Int> = repo.observeUserCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalPointsInSystem: StateFlow<Long> = repo.observeTotalPoints()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val pendingWithdrawalCount: StateFlow<Int> = repo.observePendingWithdrawalCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val allWithdrawals: StateFlow<List<WithdrawalWithUser>> = repo.observeAllWithdrawals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val openTicketCount: StateFlow<Int> = repo.observeOpenTicketCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val allTickets: StateFlow<List<SupportTicketWithUser>> = repo.observeAllTickets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _inspectedUserId = MutableStateFlow<Long?>(null)
    val inspectedUserActivities: StateFlow<List<ActivityLogEntity>> = _inspectedUserId
        .flatMapLatest { id -> if (id != null) repo.observeUserActivities(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Game Configs, Economy, Referrals, Ads & Top-Ups ---
    val gameConfigsList: StateFlow<List<GameConfigEntity>> = repo.observeAllGameConfigs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gameConfigsMap: StateFlow<Map<String, GameConfigEntity>> = gameConfigsList
        .map { list -> list.associateBy { it.gameId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val economySettings: StateFlow<EconomySettingsEntity> = repo.observeEconomySettings()
        .map { it ?: EconomySettingsEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EconomySettingsEntity())

    val referredUsers: StateFlow<List<UserEntity>> = currentUser
        .flatMapLatest { user ->
            if (user != null) repo.observeReferredUsers(user.username) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val referralBonusEarned: StateFlow<Long> = sessionUserId
        .flatMapLatest { id -> if (id != null) repo.observeReferralBonusEarned(id) else flowOf(0L) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val adViewsToday: StateFlow<Int> = sessionUserId
        .flatMapLatest { id -> if (id != null) repo.observeAdViewsToday(id) else flowOf(0) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val userTopUps: StateFlow<List<TopUpRequestEntity>> = sessionUserId
        .flatMapLatest { id -> if (id != null) repo.observeUserTopUps(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTopUps: StateFlow<List<TopUpWithUser>> = repo.observeAllTopUps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingTopUpCount: StateFlow<Int> = repo.observePendingTopUpCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        viewModelScope.launch {
            repo.ensureDefaultsSeeded(GameId.entries.map { it.name to it.title })
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private fun postMessage(msg: String, isError: Boolean) {
        _feedback.value = FeedbackBanner(msg, isError)
    }

    // --- Navigation Helpers ---
    fun openAdminPortal() {
        _feedback.value = null
        _appMode.value = AppMode.ADMIN_PORTAL
    }

    fun openUserApp() {
        _feedback.value = null
        _appMode.value = AppMode.USER_APP
    }

    fun selectUserTab(tab: UserTab) {
        _selectedUserTab.value = tab
    }

    fun openGame(mode: GameMode) {
        _selectedGameMode.value = mode
        _selectedGameId.value = when (mode) {
            GameMode.SPIN -> GameId.SPIN_WHEEL
            GameMode.SLOTS -> GameId.SLOT_MACHINE
            GameMode.SCRATCH -> GameId.SCRATCH_CARD
        }
        _selectedUserTab.value = UserTab.GAMES
    }

    fun openGameById(gameId: GameId?) {
        _selectedGameId.value = gameId
        if (gameId != null) {
            _selectedUserTab.value = UserTab.GAMES
        }
    }

    fun selectAdminTab(tab: AdminTab) {
        _selectedAdminTab.value = tab
    }

    fun inspectUser(userId: Long?) {
        _inspectedUserId.value = userId
    }

    fun canClaimDailyBonus(user: UserEntity?): Boolean {
        if (user == null) return false
        val today = GameRules.todayKey()
        return user.lastDailyBonusClaimed == null || user.lastDailyBonusClaimed < today
    }

    // --- User Auth ---
    fun loginUser(username: String, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.loginUser(username, password)) {
                is RepoResult.Success -> {
                    _selectedUserTab.value = UserTab.HOME
                    postMessage(res.message, false)
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun registerUser(
        username: String,
        password: String,
        confirmPassword: String,
        referralCode: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.registerUser(username, password, confirmPassword, referralCode)) {
                is RepoResult.Success -> {
                    _selectedUserTab.value = UserTab.HOME
                    postMessage(res.message, false)
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun logoutUser() {
        viewModelScope.launch {
            repo.logoutUser()
            _selectedUserTab.value = UserTab.HOME
            postMessage("Logged out successfully.", false)
        }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onSuccess: () -> Unit
    ) {
        val userId = sessionUserId.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.changeUserPassword(userId, currentPassword, newPassword, confirmPassword)) {
                is RepoResult.Success -> {
                    postMessage(res.message, false)
                    onSuccess()
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    // --- Mini-Games ---
    fun spinWheel(onResult: (RepoResult<SpinOutcome>) -> Unit) {
        val userId = sessionUserId.value ?: return
        viewModelScope.launch {
            val res = repo.spinWheel(userId)
            onResult(res)
            if (res is RepoResult.Error) postMessage(res.message, true)
        }
    }

    fun playSlots(onResult: (RepoResult<SlotOutcome>) -> Unit) {
        val userId = sessionUserId.value ?: return
        viewModelScope.launch {
            val res = repo.playSlots(userId)
            onResult(res)
            if (res is RepoResult.Error) postMessage(res.message, true)
        }
    }

    fun scratchCard(onResult: (RepoResult<ScratchOutcome>) -> Unit) {
        val userId = sessionUserId.value ?: return
        viewModelScope.launch {
            val res = repo.scratchCard(userId)
            onResult(res)
            if (res is RepoResult.Error) postMessage(res.message, true)
        }
    }

    fun startWager(gameTitle: String, betPoints: Long, onResult: (RepoResult<Long>) -> Unit) {
        val userId = sessionUserId.value ?: return
        viewModelScope.launch {
            val res = repo.startWager(userId, gameTitle, betPoints)
            onResult(res)
            if (res is RepoResult.Error) postMessage(res.message, true)
        }
    }

    fun creditGameWin(
        gameTitle: String,
        winPoints: Long,
        detail: String,
        onResult: (RepoResult<Long>) -> Unit = {}
    ) {
        val userId = sessionUserId.value ?: return
        viewModelScope.launch {
            val res = repo.creditGameWin(userId, gameTitle, winPoints, detail)
            onResult(res)
            if (res is RepoResult.Error) postMessage(res.message, true)
        }
    }

    fun settleInstantGame(
        gameTitle: String,
        betPoints: Long,
        payoutPoints: Long,
        detail: String,
        onResult: (RepoResult<Long>) -> Unit
    ) {
        val userId = sessionUserId.value ?: return
        viewModelScope.launch {
            val res = repo.settleInstantGame(userId, gameTitle, betPoints, payoutPoints, detail)
            onResult(res)
            if (res is RepoResult.Error) postMessage(res.message, true)
        }
    }

    fun claimDailyBonus() {
        val userId = sessionUserId.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.claimDailyBonus(userId)) {
                is RepoResult.Success -> postMessage(res.message, false)
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    // --- Withdrawals & Support ---
    fun requestWithdrawal(amountRaw: String, method: String, details: String, onSuccess: () -> Unit) {
        val userId = sessionUserId.value ?: return
        val amount = amountRaw.trim().toLongOrNull()
        if (amount == null || amount <= 0) {
            postMessage("Enter a valid point amount.", true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.requestWithdrawal(userId, amount, method, details)) {
                is RepoResult.Success -> {
                    postMessage(res.message, false)
                    onSuccess()
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun submitSupportTicket(subject: String, message: String, onSuccess: () -> Unit) {
        val userId = sessionUserId.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.submitSupportTicket(userId, subject, message)) {
                is RepoResult.Success -> {
                    postMessage(res.message, false)
                    onSuccess()
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    // --- Admin Actions ---
    fun setupAdminAccount(username: String, password: String, confirmPassword: String) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.setupAdminAccount(username, password, confirmPassword)) {
                is RepoResult.Success -> {
                    _selectedAdminTab.value = AdminTab.OVERVIEW
                    postMessage(res.message, false)
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun loginAdmin(username: String, password: String) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.loginAdmin(username, password)) {
                is RepoResult.Success -> {
                    _selectedAdminTab.value = AdminTab.OVERVIEW
                    postMessage(res.message, false)
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun logoutAdmin() {
        viewModelScope.launch {
            repo.logoutAdmin()
            postMessage("Admin signed out.", false)
        }
    }

    fun processWithdrawal(withdrawalId: Long, approve: Boolean, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.processWithdrawal(withdrawalId, approve, reason)) {
                is RepoResult.Success -> postMessage(res.message, false)
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun adjustUserAccount(
        userId: Long,
        pointsDeltaRaw: String,
        spinsRaw: String,
        tokensRaw: String,
        scratchRaw: String,
        onSuccess: () -> Unit
    ) {
        val delta = if (pointsDeltaRaw.isBlank()) 0L else pointsDeltaRaw.trim().toLongOrNull()
        val spins = spinsRaw.trim().toIntOrNull()
        val tokens = tokensRaw.trim().toIntOrNull()
        val scratch = scratchRaw.trim().toIntOrNull()
        if (delta == null || spins == null || tokens == null || scratch == null) {
            postMessage("Please enter valid whole numbers.", true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.adminAdjustUser(userId, delta, spins, tokens, scratch)) {
                is RepoResult.Success -> {
                    postMessage(res.message, false)
                    onSuccess()
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun replyTicket(ticketId: Long, reply: String, markResolved: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.replyAndResolveTicket(ticketId, reply, markResolved)) {
                is RepoResult.Success -> {
                    postMessage(res.message, false)
                    onSuccess()
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    // --- Referral, Rewarded Ad & Top-Up Actions ---
    fun applyLateReferralCode(code: String, onSuccess: () -> Unit = {}) {
        val userId = sessionUserId.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.applyLateReferralCode(userId, code)) {
                is RepoResult.Success -> {
                    postMessage(res.message, false)
                    onSuccess()
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun claimRewardedAd() {
        val userId = sessionUserId.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.claimRewardedAd(userId)) {
                is RepoResult.Success -> postMessage(res.message, false)
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun requestPointTopUp(
        packName: String,
        pointsAmount: Long,
        priceInr: Double,
        referenceId: String,
        onSuccess: () -> Unit = {}
    ) {
        val userId = sessionUserId.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.requestPointTopUp(userId, packName, pointsAmount, priceInr, referenceId)) {
                is RepoResult.Success -> {
                    postMessage(res.message, false)
                    onSuccess()
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun processTopUpRequest(topUpId: Long, approve: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.processTopUpRequest(topUpId, approve)) {
                is RepoResult.Success -> postMessage(res.message, false)
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun updateGameConfig(config: GameConfigEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.updateGameConfig(config)) {
                is RepoResult.Success -> {
                    postMessage(res.message, false)
                    onSuccess()
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun updateEconomySettings(settings: EconomySettingsEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = repo.updateEconomySettings(settings)) {
                is RepoResult.Success -> {
                    postMessage(res.message, false)
                    onSuccess()
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }
}
