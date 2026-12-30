package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityLogEntity
import com.example.data.ActivityType
import com.example.data.CustomAdEntity
import com.example.data.EconomySettingsEntity
import com.example.data.GameConfigEntity
import com.example.data.GameRules
import com.example.data.RepoResult
import com.example.data.ScratchOutcome
import com.example.data.SlotOutcome
import com.example.data.SpinOutcome
import com.example.data.SupportTicketEntity
import com.example.data.SupportTicketWithUser
import com.example.data.TicketStatus
import com.example.data.TopUpRequestEntity
import com.example.data.TopUpStatus
import com.example.data.TopUpWithUser
import com.example.data.UserEntity
import com.example.data.WithdrawalEntity
import com.example.data.WithdrawalStatus
import com.example.data.WithdrawalWithUser
import com.example.data.firebase.FirestoreAdminRepository
import com.example.data.firebase.FirestoreCloudRepository
import com.example.data.firebase.isAuthorizedAdminUser
import com.example.util.ReferralLinks
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
class SpinEarnViewModel(
    private val uid: String,
    private val cloud: FirestoreCloudRepository,
    pendingReferralCode: String? = null
) : ViewModel() {

    private val adminRepo = FirestoreAdminRepository(cloud)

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

    private val _adminVerified = MutableStateFlow(isAuthorizedAdminUser())
    val adminVerified: StateFlow<Boolean> = _adminVerified.asStateFlow()

    private fun <T> Flow<T>.safeState(defaultValue: T): StateFlow<T> =
        this.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(defaultValue)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), defaultValue)

    // --- User Cloud Streams (Scoped strictly to authenticated Google UID) ---
    val currentUser: StateFlow<UserEntity?> = cloud.observeCurrentUser(uid).safeState(null)

    val userActivities: StateFlow<List<ActivityLogEntity>> =
        cloud.observeUserActivities(uid).safeState(emptyList())

    val userWithdrawals: StateFlow<List<WithdrawalEntity>> =
        cloud.observeUserWithdrawals(uid).safeState(emptyList())

    val userTickets: StateFlow<List<SupportTicketEntity>> =
        cloud.observeUserTickets(uid).safeState(emptyList())

    val userTopUps: StateFlow<List<TopUpRequestEntity>> =
        cloud.observeUserTopUps(uid).safeState(emptyList())

    val economySettings: StateFlow<EconomySettingsEntity> =
        cloud.observeEconomySettings(uid).safeState(EconomySettingsEntity(adminQrPath = cloud.localQrPath()))

    val gameConfigsList: StateFlow<List<GameConfigEntity>> =
        cloud.observeAllGameConfigs(uid).safeState(
            GameId.entries.map { GameConfigEntity(gameId = it.name, title = it.title) }
        )

    val gameConfigsMap: StateFlow<Map<String, GameConfigEntity>> = gameConfigsList
        .map { list -> list.associateBy { it.gameId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val activeCustomAds: StateFlow<List<CustomAdEntity>> =
        cloud.observeActiveCustomAds(uid).safeState(emptyList())

    val referredUsers: StateFlow<List<UserEntity>> =
        cloud.observeReferredUsers(uid).safeState(emptyList())

    val referralBonusEarned: StateFlow<Long> = userActivities
        .map { list -> list.filter { it.activityType == ActivityType.REFERRAL }.sumOf { it.pointsChange } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val adViewsToday: StateFlow<Int> = userActivities
        .map { list ->
            val cal = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            list.count { it.activityType == ActivityType.AD_REWARD && it.timestamp >= cal.timeInMillis }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // --- Admin Cloud Streams (Only active when signed in as verified owner email) ---
    val allUsers: StateFlow<List<UserEntity>> = _adminVerified
        .flatMapLatest { ok -> if (ok) adminRepo.observeAllUsers() else flowOf(emptyList()) }
        .safeState(emptyList())

    val totalUsers: StateFlow<Int> = allUsers
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalPointsInSystem: StateFlow<Long> = allUsers
        .map { list -> list.sumOf { it.points } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val allWithdrawals: StateFlow<List<WithdrawalWithUser>> = _adminVerified
        .flatMapLatest { ok -> if (ok) adminRepo.observeAllWithdrawals() else flowOf(emptyList()) }
        .safeState(emptyList())

    val pendingWithdrawalCount: StateFlow<Int> = allWithdrawals
        .map { list -> list.count { it.status == WithdrawalStatus.PENDING } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val allTopUps: StateFlow<List<TopUpWithUser>> = _adminVerified
        .flatMapLatest { ok -> if (ok) adminRepo.observeAllTopUps() else flowOf(emptyList()) }
        .safeState(emptyList())

    val pendingTopUpCount: StateFlow<Int> = allTopUps
        .map { list -> list.count { it.status == TopUpStatus.PENDING } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val allTickets: StateFlow<List<SupportTicketWithUser>> = _adminVerified
        .flatMapLatest { ok -> if (ok) adminRepo.observeAllTickets() else flowOf(emptyList()) }
        .safeState(emptyList())

    val openTicketCount: StateFlow<Int> = allTickets
        .map { list -> list.count { it.status == TicketStatus.OPEN } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val allCustomAds: StateFlow<List<CustomAdEntity>> = _adminVerified
        .flatMapLatest { ok -> if (ok) adminRepo.observeAllCustomAds() else flowOf(emptyList()) }
        .safeState(emptyList())

    private val _inspectedUserId = MutableStateFlow<Long?>(null)
    val inspectedUserActivities: StateFlow<List<ActivityLogEntity>> = _inspectedUserId
        .flatMapLatest { id -> if (id != null && _adminVerified.value) adminRepo.observeInspectedUserActivities(id) else flowOf(emptyList()) }
        .safeState(emptyList())

    init {
        viewModelScope.launch {
            cloud.ensureUserProfileExists(pendingReferralCode)
            if (isAuthorizedAdminUser()) {
                _adminVerified.value = true
                adminRepo.ensureAdminDefaultsSeeded()
            }
        }
    }

    fun refreshAdminStatus() {
        val ok = isAuthorizedAdminUser()
        _adminVerified.value = ok
        if (ok) {
            viewModelScope.launch { adminRepo.ensureAdminDefaultsSeeded() }
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun postMessage(msg: String, isError: Boolean) {
        _feedback.value = FeedbackBanner(msg, isError)
    }

    // --- Navigation Helpers ---
    fun openAdminPortal() {
        refreshAdminStatus()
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

    // --- Mini-Games ---
    fun spinWheel(onResult: (RepoResult<SpinOutcome>) -> Unit) {
        viewModelScope.launch {
            val res = cloud.spinWheel()
            onResult(res)
            if (res is RepoResult.Error) postMessage(res.message, true)
        }
    }

    fun playSlots(onResult: (RepoResult<SlotOutcome>) -> Unit) {
        viewModelScope.launch {
            val res = cloud.playSlots()
            onResult(res)
            if (res is RepoResult.Error) postMessage(res.message, true)
        }
    }

    fun scratchCard(onResult: (RepoResult<ScratchOutcome>) -> Unit) {
        viewModelScope.launch {
            val res = cloud.scratchCard()
            onResult(res)
            if (res is RepoResult.Error) postMessage(res.message, true)
        }
    }

    fun startWager(gameTitle: String, betPoints: Long, onResult: (RepoResult<Long>) -> Unit) {
        viewModelScope.launch {
            val res = cloud.startWager(gameTitle, betPoints)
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
        viewModelScope.launch {
            val res = cloud.creditGameWin(gameTitle, winPoints, detail)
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
        viewModelScope.launch {
            val res = cloud.settleInstantGame(gameTitle, betPoints, payoutPoints, detail)
            onResult(res)
            if (res is RepoResult.Error) postMessage(res.message, true)
        }
    }

    fun claimDailyBonus() {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = cloud.claimDailyBonus()) {
                is RepoResult.Success -> postMessage(res.message, false)
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    // --- Withdrawals, Support, Referral, Ads & Top-Ups ---
    fun requestWithdrawal(amountRaw: String, method: String, details: String, onSuccess: () -> Unit) {
        val amount = amountRaw.trim().toLongOrNull()
        if (amount == null || amount <= 0) {
            postMessage("Enter a valid point amount.", true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = cloud.requestWithdrawal(amount, method, details)) {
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
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = cloud.submitSupportTicket(subject, message)) {
                is RepoResult.Success -> {
                    postMessage(res.message, false)
                    onSuccess()
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun applyLateReferralCode(rawCode: String, onSuccess: () -> Unit = {}) {
        val code = ReferralLinks.extractCode(rawCode)
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = cloud.applyLateReferralCode(code)) {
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
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = cloud.claimRewardedAd()) {
                is RepoResult.Success -> postMessage(res.message, false)
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun claimCustomAdReward(adId: Long, onEarned: (Long) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = cloud.claimCustomAdReward(adId)) {
                is RepoResult.Success -> {
                    postMessage(res.message, false)
                    onEarned(res.data)
                }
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
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = cloud.requestPointTopUp(packName, pointsAmount, priceInr, referenceId)) {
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
    fun processWithdrawal(withdrawalId: Long, approve: Boolean, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = adminRepo.processWithdrawal(withdrawalId, approve, reason)) {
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
            when (val res = adminRepo.adjustUserAccount(userId, delta, spins, tokens, scratch)) {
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
            when (val res = adminRepo.replyTicket(ticketId, reply, markResolved)) {
                is RepoResult.Success -> {
                    postMessage(res.message, false)
                    onSuccess()
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun processTopUpRequest(topUpId: Long, approve: Boolean, adminNote: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = adminRepo.processTopUpRequest(topUpId, approve, adminNote)) {
                is RepoResult.Success -> postMessage(res.message, false)
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun updatePaymentSettings(
        upiId: String,
        payeeName: String,
        qrPath: String?,
        paymentNote: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = adminRepo.updatePaymentSettings(upiId, payeeName, qrPath, paymentNote)) {
                is RepoResult.Success -> {
                    postMessage(res.message, false)
                    onSuccess()
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun updateGameConfig(config: GameConfigEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = adminRepo.updateGameConfig(config)) {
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
            when (val res = adminRepo.updateEconomySettings(settings)) {
                is RepoResult.Success -> {
                    postMessage(res.message, false)
                    onSuccess()
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun saveCustomAd(
        adId: Long,
        title: String,
        description: String,
        sponsorName: String,
        rewardPtsRaw: String,
        durationSecRaw: String,
        ownerRevenueRaw: String,
        isActive: Boolean,
        onSuccess: () -> Unit
    ) {
        val rewardPts = rewardPtsRaw.trim().toLongOrNull()
        val durationSec = durationSecRaw.trim().toIntOrNull()
        val ownerRev = ownerRevenueRaw.trim().toDoubleOrNull()
        if (rewardPts == null || durationSec == null || ownerRev == null) {
            postMessage("Enter valid numbers for reward, duration, and revenue.", true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            when (val res = adminRepo.saveCustomAd(adId, title, description, sponsorName, rewardPts, durationSec, ownerRev, isActive)) {
                is RepoResult.Success -> {
                    postMessage(res.message, false)
                    onSuccess()
                }
                is RepoResult.Error -> postMessage(res.message, true)
            }
            _isBusy.value = false
        }
    }

    fun toggleCustomAd(ad: CustomAdEntity, active: Boolean) {
        viewModelScope.launch {
            when (val res = adminRepo.toggleCustomAd(ad, active)) {
                is RepoResult.Success -> postMessage(res.message, false)
                is RepoResult.Error -> postMessage(res.message, true)
            }
        }
    }

    fun deleteCustomAd(adId: Long) {
        viewModelScope.launch {
            when (val res = adminRepo.deleteCustomAd(adId)) {
                is RepoResult.Success -> postMessage(res.message, false)
                is RepoResult.Error -> postMessage(res.message, true)
            }
        }
    }
}
