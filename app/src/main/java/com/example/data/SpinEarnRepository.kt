package com.example.data

import androidx.room.withTransaction
import com.example.util.ReferralLinks
import com.example.util.UpiUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WheelSegment(
    val prize: Long,
    val label: String,
    val colorHex: Long
)

object GameRules {
    const val DEFAULT_SPINS = 5
    const val DEFAULT_TOKENS = 10
    const val DEFAULT_SCRATCH_CARDS = 3
    const val DAILY_BONUS_POINTS = 25L
    const val REFERRAL_BONUS_POINTS = 50L
    const val MIN_WITHDRAWAL_POINTS = 500L
    const val POINTS_TO_INR_RATE = 0.25 / 100.0 // 100 points = ₹0.25 (simulated)

    // Matches api_spin.php order and prizes identically
    val wheelSegments: List<WheelSegment> = listOf(
        WheelSegment(10, "10", 0xFF3DB7E4),
        WheelSegment(50, "50", 0xFFE53935),
        WheelSegment(10, "10", 0xFFFF851B),
        WheelSegment(10, "10", 0xFF16A34A),
        WheelSegment(100, "100", 0xFF7C3AED),
        WheelSegment(75, "75", 0xFF1E5EFF),
        WheelSegment(20, "20", 0xFFF5A623),
        WheelSegment(25, "25", 0xFFFF6B35),
        WheelSegment(5, "5", 0xFF9333EA)
    )

    val slotSymbols: List<String> = listOf("🍒", "🍋", "🍊", "🍉", "⭐", "🔔", "７")

    val threeOfAKindMultipliers: Map<String, Long> = mapOf(
        "🍒" to 5L,
        "🍋" to 10L,
        "🍊" to 15L,
        "🍉" to 25L,
        "⭐" to 50L,
        "🔔" to 75L,
        "７" to 100L
    )

    val scratchPrizes: List<Long> = listOf(0L, 10L, 20L, 50L, 100L)

    val withdrawalMethods: List<String> = listOf(
        "UPI (Simulated)",
        "PayPal (Simulated)",
        "Bank Transfer (Simulated)",
        "Amazon Pay (Simulated)"
    )

    fun pointsToInr(points: Long): Double = points * POINTS_TO_INR_RATE

    fun todayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }
}

data class SpinOutcome(
    val winningIndex: Int,
    val prizeWon: Long,
    val newPoints: Long,
    val spinsLeft: Int,
    val message: String
)

data class SlotOutcome(
    val reels: List<String>,
    val winPoints: Long,
    val newTokens: Int,
    val newPoints: Long,
    val message: String
)

data class ScratchOutcome(
    val prizeWon: Long,
    val newPoints: Long,
    val cardsLeft: Int,
    val message: String
)

sealed interface RepoResult<out T> {
    data class Success<T>(val data: T, val message: String = "") : RepoResult<T>
    data class Error(val message: String) : RepoResult<Nothing>
}

class SpinEarnRepository(private val db: SpinEarnDatabase) {
    private val dao = db.dao()
    private val random = SecureRandom()

    companion object {
        private const val KEY_SESSION_USER_ID = "session_user_id"
        private const val KEY_ADMIN_USERNAME = "admin_username"
        private const val KEY_ADMIN_PASSWORD_HASH = "admin_password_hash"
        private const val KEY_ADMIN_LOGGED_IN = "admin_logged_in"
    }

    // --- Session & Admin Config Observers ---
    fun observeSessionUserId(): Flow<Long?> =
        dao.observeConfig(KEY_SESSION_USER_ID).map { it?.toLongOrNull() }

    fun observeAdminLoggedIn(): Flow<Boolean> =
        dao.observeConfig(KEY_ADMIN_LOGGED_IN).map { it == "true" }

    fun observeAdminConfigured(): Flow<Boolean> =
        dao.observeConfig(KEY_ADMIN_PASSWORD_HASH).map { !it.isNullOrBlank() }

    fun observeAdminUsername(): Flow<String?> =
        dao.observeConfig(KEY_ADMIN_USERNAME)

    fun observeUser(userId: Long): Flow<UserEntity?> = dao.observeUserById(userId)

    fun observeUserActivities(userId: Long): Flow<List<ActivityLogEntity>> =
        dao.observeUserActivities(userId)

    fun observeRecentActivities(userId: Long, limit: Int = 5): Flow<List<ActivityLogEntity>> =
        dao.observeRecentUserActivities(userId, limit)

    fun observeUserWithdrawals(userId: Long): Flow<List<WithdrawalEntity>> =
        dao.observeUserWithdrawals(userId)

    fun observeUserTickets(userId: Long): Flow<List<SupportTicketEntity>> =
        dao.observeUserTickets(userId)

    // --- Admin Observers ---
    fun observeAllUsers(): Flow<List<UserEntity>> = dao.observeAllUsers()
    fun observeUserCount(): Flow<Int> = dao.observeUserCount()
    fun observeTotalPoints(): Flow<Long> = dao.observeTotalPoints()
    fun observePendingWithdrawalCount(): Flow<Int> = dao.observePendingWithdrawalCount()
    fun observeAllWithdrawals(): Flow<List<WithdrawalWithUser>> = dao.observeAllWithdrawalsWithUsers()
    fun observeOpenTicketCount(): Flow<Int> = dao.observeOpenTicketCount()
    fun observeAllTickets(): Flow<List<SupportTicketWithUser>> = dao.observeAllTicketsWithUsers()

    // --- User Authentication ---
    suspend fun registerUser(
        rawUsername: String,
        password: String,
        confirmPassword: String,
        rawReferralCode: String
    ): RepoResult<UserEntity> {
        val username = rawUsername.trim()
        val referralCode = ReferralLinks.extractCode(rawReferralCode)

        if (username.length !in 3..50) {
            return RepoResult.Error("Username must be between 3 and 50 characters.")
        }
        if (!Regex("^[a-zA-Z0-9_]+$").matches(username)) {
            return RepoResult.Error("Username can only contain letters, numbers, and underscores.")
        }
        if (password.length < 6) {
            return RepoResult.Error("Password must be at least 6 characters long.")
        }
        if (password != confirmPassword) {
            return RepoResult.Error("Passwords do not match.")
        }

        return try {
            db.withTransaction {
                if (dao.findUserByUsername(username) != null) {
                    return@withTransaction RepoResult.Error("Username already taken. Please choose another.")
                }

                val newRefCode = generateUniqueReferralCode(username)
                val passwordHash = PasswordHasher.hash(password)
                val now = System.currentTimeMillis()

                val econ = dao.getEconomySettings() ?: EconomySettingsEntity()
                val refBonus = econ.referralBonusPts

                var initialPoints = 0L
                val referrer = if (referralCode.isNotEmpty()) {
                    dao.findUserByReferralCode(referralCode)
                } else null

                if (referrer != null) {
                    initialPoints = refBonus
                }

                val userId = dao.insertUser(
                    UserEntity(
                        username = username,
                        passwordHash = passwordHash,
                        referralCode = newRefCode,
                        referredBy = referrer?.username,
                        points = initialPoints,
                        spinsTotal = GameRules.DEFAULT_SPINS,
                        spinsLeft = GameRules.DEFAULT_SPINS,
                        slotsTokens = GameRules.DEFAULT_TOKENS,
                        scratchCardsLeft = GameRules.DEFAULT_SCRATCH_CARDS,
                        createdAt = now,
                        updatedAt = now
                    )
                )

                if (referrer != null) {
                    dao.updateUser(
                        referrer.copy(
                            points = referrer.points + refBonus,
                            updatedAt = now
                        )
                    )
                    dao.insertActivity(
                        ActivityLogEntity(
                            userId = referrer.userId,
                            activityType = ActivityType.REFERRAL,
                            description = "Referral bonus for new user: $username",
                            pointsChange = refBonus,
                            timestamp = now
                        )
                    )
                    dao.insertActivity(
                        ActivityLogEntity(
                            userId = userId,
                            activityType = ActivityType.REFERRAL,
                            description = "Bonus for using referral code from ${referrer.username}",
                            pointsChange = refBonus,
                            timestamp = now
                        )
                    )
                }

                dao.putConfig(AppConfigEntity(KEY_SESSION_USER_ID, userId.toString()))
                val created = dao.getUserById(userId)!!
                val msg = if (referrer != null) {
                    "Welcome $username! You earned $refBonus referral bonus points."
                } else {
                    "Account created! Welcome to SpinEarn."
                }
                RepoResult.Success(created, msg)
            }
        } catch (e: Exception) {
            RepoResult.Error("Could not create account. Please try again.")
        }
    }

    suspend fun loginUser(rawUsername: String, password: String): RepoResult<UserEntity> {
        val username = rawUsername.trim()
        if (username.isEmpty() || password.isEmpty()) {
            return RepoResult.Error("Username and password are required.")
        }
        val user = dao.findUserByUsername(username)
            ?: return RepoResult.Error("Invalid username or password.")
        if (!PasswordHasher.verify(password, user.passwordHash)) {
            return RepoResult.Error("Invalid username or password.")
        }
        dao.putConfig(AppConfigEntity(KEY_SESSION_USER_ID, user.userId.toString()))
        return RepoResult.Success(user, "Welcome back, ${user.username}!")
    }

    suspend fun logoutUser() {
        dao.deleteConfig(KEY_SESSION_USER_ID)
    }

    suspend fun changeUserPassword(
        userId: Long,
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): RepoResult<Unit> {
        if (currentPassword.isEmpty() || newPassword.isEmpty()) {
            return RepoResult.Error("All password fields are required.")
        }
        if (newPassword.length < 6) {
            return RepoResult.Error("New password must be at least 6 characters.")
        }
        if (newPassword != confirmPassword) {
            return RepoResult.Error("New passwords do not match.")
        }
        return db.withTransaction {
            val user = dao.getUserById(userId)
                ?: return@withTransaction RepoResult.Error("User not found.")
            if (!PasswordHasher.verify(currentPassword, user.passwordHash)) {
                return@withTransaction RepoResult.Error("Current password is incorrect.")
            }
            dao.updateUser(
                user.copy(
                    passwordHash = PasswordHasher.hash(newPassword),
                    updatedAt = System.currentTimeMillis()
                )
            )
            RepoResult.Success(Unit, "Password updated successfully.")
        }
    }

    // --- Admin Authentication (First-Run Setup, No Hardcoded Password) ---
    suspend fun setupAdminAccount(rawUsername: String, password: String, confirmPassword: String): RepoResult<Unit> {
        val username = rawUsername.trim()
        if (username.length !in 3..32 || !Regex("^[a-zA-Z0-9_]+$").matches(username)) {
            return RepoResult.Error("Admin username must be 3-32 letters, numbers, or underscores.")
        }
        if (password.length < 6) {
            return RepoResult.Error("Admin password must be at least 6 characters.")
        }
        if (password != confirmPassword) {
            return RepoResult.Error("Passwords do not match.")
        }
        return db.withTransaction {
            if (!dao.getConfig(KEY_ADMIN_PASSWORD_HASH).isNullOrBlank()) {
                return@withTransaction RepoResult.Error("Admin account is already set up.")
            }
            dao.putConfig(AppConfigEntity(KEY_ADMIN_USERNAME, username))
            dao.putConfig(AppConfigEntity(KEY_ADMIN_PASSWORD_HASH, PasswordHasher.hash(password)))
            dao.putConfig(AppConfigEntity(KEY_ADMIN_LOGGED_IN, "true"))
            RepoResult.Success(Unit, "Admin panel unlocked!")
        }
    }

    suspend fun loginAdmin(rawUsername: String, password: String): RepoResult<Unit> {
        val username = rawUsername.trim()
        val storedUser = dao.getConfig(KEY_ADMIN_USERNAME)
        val storedHash = dao.getConfig(KEY_ADMIN_PASSWORD_HASH)
        if (storedUser.isNullOrBlank() || storedHash.isNullOrBlank()) {
            return RepoResult.Error("Admin account is not set up yet.")
        }
        if (!username.equals(storedUser, ignoreCase = true) || !PasswordHasher.verify(password, storedHash)) {
            return RepoResult.Error("Invalid admin credentials.")
        }
        dao.putConfig(AppConfigEntity(KEY_ADMIN_LOGGED_IN, "true"))
        return RepoResult.Success(Unit, "Admin login successful.")
    }

    suspend fun logoutAdmin() {
        dao.putConfig(AppConfigEntity(KEY_ADMIN_LOGGED_IN, "false"))
    }

    // --- Mini-Games & Daily Bonus ---
    suspend fun spinWheel(userId: Long): RepoResult<SpinOutcome> {
        return db.withTransaction {
            val config = dao.getGameConfig(com.example.ui.GameId.SPIN_WHEEL.name)
            if (config != null && !config.enabled) {
                return@withTransaction RepoResult.Error("Spin Wheel is currently under maintenance.")
            }
            val user = dao.getUserById(userId)
                ?: return@withTransaction RepoResult.Error("User not found.")
            if (user.spinsLeft <= 0) {
                return@withTransaction RepoResult.Error("No spins left right now! Please check back later.")
            }
            val segments = GameRules.wheelSegments
            val winningIndex = random.nextInt(segments.size)
            val segment = segments[winningIndex]
            val scaledPrize = if (config != null && segment.prize > 0L) {
                kotlin.math.floor(segment.prize * config.payoutMultiplierScale).toLong().coerceAtLeast(1L)
            } else segment.prize
            val newSpins = user.spinsLeft - 1
            val newPoints = (user.points + scaledPrize).coerceAtLeast(0L)
            val now = System.currentTimeMillis()

            dao.updateUser(
                user.copy(
                    points = newPoints,
                    spinsLeft = newSpins,
                    lastSpinTime = now,
                    updatedAt = now
                )
            )
            dao.insertEconomySettingsIgnore(EconomySettingsEntity())
            dao.addEconomyPayout(scaledPrize)
            if (config != null) {
                dao.recordGameWagerStat(config.gameId, 0L)
                dao.recordGamePayoutStat(config.gameId, scaledPrize)
            }
            dao.insertActivity(
                ActivityLogEntity(
                    userId = userId,
                    activityType = ActivityType.SPIN_WIN,
                    description = "Won $scaledPrize points from Spin Wheel",
                    pointsChange = scaledPrize,
                    timestamp = now
                )
            )
            RepoResult.Success(
                SpinOutcome(
                    winningIndex = winningIndex,
                    prizeWon = scaledPrize,
                    newPoints = newPoints,
                    spinsLeft = newSpins,
                    message = "You won $scaledPrize points!"
                )
            )
        }
    }

    suspend fun playSlots(userId: Long): RepoResult<SlotOutcome> {
        return db.withTransaction {
            val config = dao.getGameConfig(com.example.ui.GameId.SLOT_MACHINE.name)
            if (config != null && !config.enabled) {
                return@withTransaction RepoResult.Error("Slot Machine is currently under maintenance.")
            }
            val user = dao.getUserById(userId)
                ?: return@withTransaction RepoResult.Error("User not found.")
            if (user.slotsTokens < 1) {
                return@withTransaction RepoResult.Error("Not enough slot tokens!")
            }

            val reels = List(3) {
                GameRules.slotSymbols[random.nextInt(GameRules.slotSymbols.size)]
            }

            // BUG FIX from old api_slots.php:
            // Count cherries anywhere on the 3 reels (not only when reel[0] is cherry!)
            val allSame = reels[0] == reels[1] && reels[1] == reels[2]
            val cherryCount = reels.count { it == "🍒" }
            val multiplier = when {
                allSame -> GameRules.threeOfAKindMultipliers[reels[0]] ?: 0L
                cherryCount == 2 -> 2L
                else -> 0L
            }
            val rawWin = multiplier * 5L
            val winPoints = if (config != null && rawWin > 0L) {
                kotlin.math.floor(rawWin * config.payoutMultiplierScale).toLong().coerceAtLeast(1L)
            } else rawWin
            val newTokens = user.slotsTokens - 1
            val newPoints = user.points + winPoints
            val now = System.currentTimeMillis()

            dao.updateUser(
                user.copy(
                    points = newPoints,
                    slotsTokens = newTokens,
                    updatedAt = now
                )
            )
            dao.insertEconomySettingsIgnore(EconomySettingsEntity())
            if (winPoints > 0L) {
                dao.addEconomyPayout(winPoints)
            }
            if (config != null) {
                dao.recordGameWagerStat(config.gameId, 0L)
                if (winPoints > 0L) dao.recordGamePayoutStat(config.gameId, winPoints)
            }
            val description = if (winPoints > 0) {
                "Slot win: ${reels.joinToString(" ")} (+$winPoints pts)"
            } else {
                "Slot result: ${reels.joinToString(" ")}"
            }
            dao.insertActivity(
                ActivityLogEntity(
                    userId = userId,
                    activityType = if (winPoints > 0) ActivityType.SLOT_WIN else ActivityType.SLOT_LOSS,
                    description = description,
                    pointsChange = winPoints,
                    timestamp = now
                )
            )

            val msg = if (winPoints > 0) {
                "Jackpot! You won $winPoints points!"
            } else {
                "No match this time. Try again!"
            }
            RepoResult.Success(
                SlotOutcome(
                    reels = reels,
                    winPoints = winPoints,
                    newTokens = newTokens,
                    newPoints = newPoints,
                    message = msg
                )
            )
        }
    }

    suspend fun scratchCard(userId: Long): RepoResult<ScratchOutcome> {
        return db.withTransaction {
            val config = dao.getGameConfig(com.example.ui.GameId.SCRATCH_CARD.name)
            if (config != null && !config.enabled) {
                return@withTransaction RepoResult.Error("Scratch Card is currently under maintenance.")
            }
            val user = dao.getUserById(userId)
                ?: return@withTransaction RepoResult.Error("User not found.")
            if (user.scratchCardsLeft <= 0) {
                return@withTransaction RepoResult.Error("No scratch cards left today!")
            }

            val rawPrize = GameRules.scratchPrizes[random.nextInt(GameRules.scratchPrizes.size)]
            val prize = if (config != null && rawPrize > 0L) {
                kotlin.math.floor(rawPrize * config.payoutMultiplierScale).toLong().coerceAtLeast(1L)
            } else rawPrize
            val newCardsLeft = user.scratchCardsLeft - 1
            val newPoints = user.points + prize
            val now = System.currentTimeMillis()

            dao.updateUser(
                user.copy(
                    points = newPoints,
                    scratchCardsLeft = newCardsLeft,
                    lastScratchTime = now,
                    updatedAt = now
                )
            )
            dao.insertEconomySettingsIgnore(EconomySettingsEntity())
            if (prize > 0L) {
                dao.addEconomyPayout(prize)
            }
            if (config != null) {
                dao.recordGameWagerStat(config.gameId, 0L)
                if (prize > 0L) dao.recordGamePayoutStat(config.gameId, prize)
            }
            dao.insertActivity(
                ActivityLogEntity(
                    userId = userId,
                    activityType = if (prize > 0) ActivityType.SCRATCH_WIN else ActivityType.SCRATCH_LOSS,
                    description = if (prize > 0) "Won $prize points from Scratch Card" else "Scratch Card: No win",
                    pointsChange = prize,
                    timestamp = now
                )
            )

            RepoResult.Success(
                ScratchOutcome(
                    prizeWon = prize,
                    newPoints = newPoints,
                    cardsLeft = newCardsLeft,
                    message = if (prize > 0) "You won $prize points!" else "Better luck next time!"
                )
            )
        }
    }

    suspend fun claimDailyBonus(userId: Long): RepoResult<Long> {
        val today = GameRules.todayKey()
        return db.withTransaction {
            val user = dao.getUserById(userId)
                ?: return@withTransaction RepoResult.Error("User not found.")
            if (user.lastDailyBonusClaimed != null && user.lastDailyBonusClaimed >= today) {
                return@withTransaction RepoResult.Error("Daily bonus already claimed today!")
            }
            val econ = dao.getEconomySettings() ?: EconomySettingsEntity()
            val bonusPts = econ.dailyBonusPts
            val newPoints = user.points + bonusPts
            val now = System.currentTimeMillis()
            dao.updateUser(
                user.copy(
                    points = newPoints,
                    lastDailyBonusClaimed = today,
                    updatedAt = now
                )
            )
            dao.insertActivity(
                ActivityLogEntity(
                    userId = userId,
                    activityType = ActivityType.BONUS_CLAIM,
                    description = "Claimed Daily Bonus ($bonusPts pts)",
                    pointsChange = bonusPts,
                    timestamp = now
                )
            )
            RepoResult.Success(newPoints, "Daily bonus of $bonusPts points claimed!")
        }
    }

    // --- Withdrawals (BUG FIX: consistent 500 pts min + atomic deduction) ---
    suspend fun requestWithdrawal(
        userId: Long,
        amountPoints: Long,
        method: String,
        rawDetails: String
    ): RepoResult<Long> {
        val details = rawDetails.trim()
        if (amountPoints < GameRules.MIN_WITHDRAWAL_POINTS) {
            return RepoResult.Error("Minimum withdrawal is ${GameRules.MIN_WITHDRAWAL_POINTS} points.")
        }
        if (method.isBlank() || details.length < 3) {
            return RepoResult.Error("Please select a method and enter valid details.")
        }
        return db.withTransaction {
            val user = dao.getUserById(userId)
                ?: return@withTransaction RepoResult.Error("User not found.")
            if (user.points < amountPoints) {
                return@withTransaction RepoResult.Error("Insufficient points for this withdrawal.")
            }
            val now = System.currentTimeMillis()
            val newPoints = user.points - amountPoints
            dao.updateUser(user.copy(points = newPoints, updatedAt = now))
            dao.insertWithdrawal(
                WithdrawalEntity(
                    userId = userId,
                    amountPoints = amountPoints,
                    method = method,
                    details = details,
                    status = WithdrawalStatus.PENDING,
                    requestTimestamp = now
                )
            )
            dao.insertActivity(
                ActivityLogEntity(
                    userId = userId,
                    activityType = ActivityType.WITHDRAWAL_REQUEST,
                    description = "Withdrawal requested: $amountPoints pts via $method (on hold)",
                    pointsChange = -amountPoints,
                    timestamp = now
                )
            )
            RepoResult.Success(
                newPoints,
                "Withdrawal request for $amountPoints pts submitted for review."
            )
        }
    }

    // --- Support Tickets (BUG FIX: no plaintext password/Telegram token) ---
    suspend fun submitSupportTicket(
        userId: Long,
        rawSubject: String,
        rawMessage: String
    ): RepoResult<Unit> {
        val subject = rawSubject.trim()
        val message = rawMessage.trim()
        if (subject.length < 3) {
            return RepoResult.Error("Subject must be at least 3 characters.")
        }
        if (message.length < 6) {
            return RepoResult.Error("Please describe your issue in a bit more detail.")
        }
        val now = System.currentTimeMillis()
        dao.insertTicket(
            SupportTicketEntity(
                userId = userId,
                subject = subject,
                message = message,
                status = TicketStatus.OPEN,
                createdAt = now,
                updatedAt = now
            )
        )
        return RepoResult.Success(Unit, "Support ticket sent! Our team will review it shortly.")
    }

    // --- Admin Actions ---
    suspend fun processWithdrawal(
        withdrawalId: Long,
        approve: Boolean,
        rawReason: String
    ): RepoResult<Unit> {
        val reason = rawReason.trim()
        if (!approve && reason.isEmpty()) {
            return RepoResult.Error("Rejection reason is required.")
        }
        val status = if (approve) WithdrawalStatus.APPROVED else WithdrawalStatus.REJECTED
        val finalNote = if (approve) {
            reason.ifEmpty { "Approved and processed." }
        } else reason

        return db.withTransaction {
            val req = dao.getWithdrawalById(withdrawalId)
                ?: return@withTransaction RepoResult.Error("Withdrawal request not found.")
            if (req.status != WithdrawalStatus.PENDING) {
                return@withTransaction RepoResult.Error("This request was already processed.")
            }

            val now = System.currentTimeMillis()
            val updated = dao.updateWithdrawalStatusIfPending(withdrawalId, status, now, finalNote)
            if (updated == 0) {
                return@withTransaction RepoResult.Error("Could not update request status.")
            }

            if (!approve) {
                val user = dao.getUserById(req.userId)
                if (user != null) {
                    dao.updateUser(
                        user.copy(
                            points = user.points + req.amountPoints,
                            updatedAt = now
                        )
                    )
                }
                // BUG FIX: record positive points_change on refund
                dao.insertActivity(
                    ActivityLogEntity(
                        userId = req.userId,
                        activityType = ActivityType.WITHDRAWAL_REJECTED,
                        description = "Withdrawal of ${req.amountPoints} pts rejected & refunded. Reason: $finalNote",
                        pointsChange = req.amountPoints,
                        timestamp = now
                    )
                )
            } else {
                dao.insertActivity(
                    ActivityLogEntity(
                        userId = req.userId,
                        activityType = ActivityType.WITHDRAWAL_APPROVED,
                        description = "Withdrawal of ${req.amountPoints} pts approved via ${req.method}.",
                        pointsChange = 0L,
                        timestamp = now
                    )
                )
            }

            RepoResult.Success(Unit, "Request #$withdrawalId marked as $status.")
        }
    }

    suspend fun adminAdjustUser(
        userId: Long,
        pointsDelta: Long,
        newSpinsLeft: Int,
        newSlotTokens: Int,
        newScratchCards: Int
    ): RepoResult<UserEntity> {
        return db.withTransaction {
            val user = dao.getUserById(userId)
                ?: return@withTransaction RepoResult.Error("User not found.")
            // BUG FIX: prevent negative balance on admin deduction
            val targetPoints = user.points + pointsDelta
            if (targetPoints < 0L) {
                return@withTransaction RepoResult.Error(
                    "Cannot deduct ${-pointsDelta} pts; user only has ${user.points} pts."
                )
            }
            val safeSpins = newSpinsLeft.coerceIn(0, 999)
            val safeTokens = newSlotTokens.coerceIn(0, 999)
            val safeScratch = newScratchCards.coerceIn(0, 999)
            val now = System.currentTimeMillis()

            dao.adminUpdateUserBalances(
                userId = userId,
                newPoints = targetPoints,
                spinsLeft = safeSpins,
                tokens = safeTokens,
                scratchCards = safeScratch,
                updatedAt = now
            )

            if (pointsDelta != 0L) {
                val desc = if (pointsDelta > 0) {
                    "Admin credited $pointsDelta points."
                } else {
                    "Admin deducted ${-pointsDelta} points."
                }
                dao.insertActivity(
                    ActivityLogEntity(
                        userId = userId,
                        activityType = ActivityType.ADMIN_UPDATE,
                        description = desc,
                        pointsChange = pointsDelta,
                        timestamp = now
                    )
                )
            }
            val updated = dao.getUserById(userId)!!
            RepoResult.Success(updated, "Updated ${updated.username}'s account.")
        }
    }

    suspend fun replyAndResolveTicket(ticketId: Long, rawReply: String, markResolved: Boolean): RepoResult<Unit> {
        val reply = rawReply.trim()
        if (reply.isEmpty()) {
            return RepoResult.Error("Please enter a reply note.")
        }
        val status = if (markResolved) TicketStatus.RESOLVED else TicketStatus.OPEN
        dao.updateTicketReply(ticketId, status, reply, System.currentTimeMillis())
        return RepoResult.Success(
            Unit,
            if (markResolved) "Ticket #$ticketId resolved." else "Reply saved to ticket #$ticketId."
        )
    }

    // --- Seed Defaults for All 18 Games, Economy Settings & Starter Ads ---
    suspend fun ensureDefaultsSeeded(allGames: List<Pair<String, String>>) {
        dao.insertEconomySettingsIgnore(EconomySettingsEntity())
        allGames.forEach { (id, title) ->
            dao.insertGameConfigIgnore(
                GameConfigEntity(
                    gameId = id,
                    title = title,
                    enabled = true,
                    minBet = 10L,
                    maxBet = 500L,
                    houseEdgePct = 12.0
                )
            )
        }
        if (dao.countCustomAds() == 0) {
            dao.insertCustomAd(
                CustomAdEntity(
                    title = "Boost Gaming Gear Deal",
                    description = "Preview this short sponsor spotlight to unlock bonus arcade points instantly.",
                    sponsorName = "Demo Sponsor • GearHub",
                    rewardPts = 20L,
                    durationSec = 5,
                    ownerRevenueInr = 0.60,
                    isActive = true
                )
            )
            dao.insertCustomAd(
                CustomAdEntity(
                    title = "Weekend Arcade Special",
                    description = "Watch this brief showcase clip and claim free reward points for all 18 games.",
                    sponsorName = "Demo Sponsor • ArcadeMax",
                    rewardPts = 15L,
                    durationSec = 4,
                    ownerRevenueInr = 0.45,
                    isActive = true
                )
            )
        }
    }

    // --- Extra Observers ---
    fun observeAllGameConfigs(): Flow<List<GameConfigEntity>> = dao.observeAllGameConfigs()
    fun observeEconomySettings(): Flow<EconomySettingsEntity?> = dao.observeEconomySettings()
    fun observeReferredUsers(username: String): Flow<List<UserEntity>> = dao.observeReferredUsers(username)
    fun observeReferralBonusEarned(userId: Long): Flow<Long> = dao.observeReferralBonusEarned(userId)
    fun observeUserTopUps(userId: Long): Flow<List<TopUpRequestEntity>> = dao.observeUserTopUps(userId)
    fun observeAllTopUps(): Flow<List<TopUpWithUser>> = dao.observeAllTopUpsWithUsers()
    fun observePendingTopUpCount(): Flow<Int> = dao.observePendingTopUpCount()
    fun observeAllCustomAds(): Flow<List<CustomAdEntity>> = dao.observeAllCustomAds()
    fun observeActiveCustomAds(): Flow<List<CustomAdEntity>> = dao.observeActiveCustomAds()

    // --- Admin Custom Ads Management ---
    suspend fun saveCustomAd(
        adId: Long,
        rawTitle: String,
        rawDescription: String,
        rawSponsor: String,
        rewardPts: Long,
        durationSec: Int,
        ownerRevenueInr: Double,
        isActive: Boolean
    ): RepoResult<Unit> {
        val title = rawTitle.trim()
        val description = rawDescription.trim()
        val sponsor = rawSponsor.trim()
        if (title.length < 3) return RepoResult.Error("Ad title must be at least 3 characters.")
        if (sponsor.length < 2) return RepoResult.Error("Enter a sponsor name.")
        if (rewardPts < 1L) return RepoResult.Error("Reward points must be at least 1.")
        if (durationSec !in 2..60) return RepoResult.Error("Duration must be between 2 and 60 seconds.")
        if (ownerRevenueInr < 0.0) return RepoResult.Error("Owner revenue cannot be negative.")

        return if (adId == 0L) {
            dao.insertCustomAd(
                CustomAdEntity(
                    title = title,
                    description = description.ifEmpty { "Watch this sponsor clip to earn bonus points." },
                    sponsorName = sponsor,
                    rewardPts = rewardPts,
                    durationSec = durationSec,
                    ownerRevenueInr = ownerRevenueInr,
                    isActive = isActive
                )
            )
            RepoResult.Success(Unit, "New ad \"$title\" published!")
        } else {
            val existing = dao.getCustomAdById(adId) ?: return RepoResult.Error("Ad not found.")
            dao.updateCustomAd(
                existing.copy(
                    title = title,
                    description = description.ifEmpty { existing.description },
                    sponsorName = sponsor,
                    rewardPts = rewardPts,
                    durationSec = durationSec,
                    ownerRevenueInr = ownerRevenueInr,
                    isActive = isActive
                )
            )
            RepoResult.Success(Unit, "Updated ad \"$title\".")
        }
    }

    suspend fun toggleCustomAd(ad: CustomAdEntity, active: Boolean): RepoResult<Unit> {
        dao.updateCustomAd(ad.copy(isActive = active))
        return RepoResult.Success(Unit, if (active) "\"${ad.title}\" enabled." else "\"${ad.title}\" paused.")
    }

    suspend fun deleteCustomAd(adId: Long): RepoResult<Unit> {
        dao.deleteCustomAdById(adId)
        return RepoResult.Success(Unit, "Ad deleted.")
    }

    suspend fun claimCustomAdReward(userId: Long, adId: Long): RepoResult<Long> {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return db.withTransaction {
            val econ = dao.getEconomySettings() ?: EconomySettingsEntity().also {
                dao.insertEconomySettingsIgnore(it)
            }
            val viewsToday = dao.countAdRewardsSince(userId, cal.timeInMillis)
            if (viewsToday >= econ.dailyAdLimit) {
                return@withTransaction RepoResult.Error("Daily ad limit reached (${econ.dailyAdLimit}/day). Come back tomorrow!")
            }
            val ad = dao.getCustomAdById(adId)
                ?: return@withTransaction RepoResult.Error("This ad is no longer available.")
            if (!ad.isActive) {
                return@withTransaction RepoResult.Error("This ad is currently paused.")
            }
            val user = dao.getUserById(userId)
                ?: return@withTransaction RepoResult.Error("User not found.")
            val reward = ad.rewardPts
            val newPoints = user.points + reward
            val now = System.currentTimeMillis()
            dao.updateUser(user.copy(points = newPoints, updatedAt = now))
            dao.incrementCustomAdViews(adId)
            dao.addEconomyAdView(ad.ownerRevenueInr)
            dao.insertActivity(
                ActivityLogEntity(
                    userId = userId,
                    activityType = ActivityType.AD_REWARD,
                    description = "Watched ad: ${ad.title} (+$reward pts)",
                    pointsChange = reward,
                    timestamp = now
                )
            )
            RepoResult.Success(newPoints, "Earned +$reward pts from ${ad.sponsorName}!")
        }
    }

    fun observeAdViewsToday(userId: Long): Flow<Int> {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return dao.observeAdRewardsSince(userId, cal.timeInMillis)
    }

    // --- One-time Late Referral Code Application ---
    suspend fun applyLateReferralCode(userId: Long, rawCode: String): RepoResult<Long> {
        val code = ReferralLinks.extractCode(rawCode)
        if (code.length < 3) return RepoResult.Error("Enter a valid referral code or invite link.")
        return db.withTransaction {
            val user = dao.getUserById(userId)
                ?: return@withTransaction RepoResult.Error("User not found.")
            if (!user.referredBy.isNullOrBlank()) {
                return@withTransaction RepoResult.Error("You already used a referral code (${user.referredBy}).")
            }
            val referrer = dao.findUserByReferralCode(code)
                ?: return@withTransaction RepoResult.Error("Referral code not found.")
            if (referrer.userId == userId) {
                return@withTransaction RepoResult.Error("You cannot use your own referral code.")
            }
            val econ = dao.getEconomySettings() ?: EconomySettingsEntity()
            val bonus = econ.referralBonusPts
            val now = System.currentTimeMillis()
            dao.updateUser(
                user.copy(
                    referredBy = referrer.username,
                    points = user.points + bonus,
                    updatedAt = now
                )
            )
            dao.updateUser(
                referrer.copy(
                    points = referrer.points + bonus,
                    updatedAt = now
                )
            )
            dao.insertActivity(
                ActivityLogEntity(
                    userId = userId,
                    activityType = ActivityType.REFERRAL,
                    description = "Applied referral code from ${referrer.username}",
                    pointsChange = bonus,
                    timestamp = now
                )
            )
            dao.insertActivity(
                ActivityLogEntity(
                    userId = referrer.userId,
                    activityType = ActivityType.REFERRAL,
                    description = "Referral bonus for inviting ${user.username}",
                    pointsChange = bonus,
                    timestamp = now
                )
            )
            RepoResult.Success(bonus, "Referral applied! Both you and ${referrer.username} earned $bonus pts.")
        }
    }

    // --- Rewarded Ad (Demo / Simulated Ad Revenue for Owner) ---
    suspend fun claimRewardedAd(userId: Long): RepoResult<Long> {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return db.withTransaction {
            val econ = dao.getEconomySettings() ?: EconomySettingsEntity().also {
                dao.insertEconomySettingsIgnore(it)
            }
            val viewsToday = dao.countAdRewardsSince(userId, cal.timeInMillis)
            if (viewsToday >= econ.dailyAdLimit) {
                return@withTransaction RepoResult.Error("Daily ad limit reached (${econ.dailyAdLimit}/day). Come back tomorrow!")
            }
            val user = dao.getUserById(userId)
                ?: return@withTransaction RepoResult.Error("User not found.")
            val reward = econ.adRewardPts
            val newPoints = user.points + reward
            val now = System.currentTimeMillis()
            dao.updateUser(user.copy(points = newPoints, updatedAt = now))
            dao.addEconomyAdView(econ.adOwnerRevenueInr)
            dao.insertActivity(
                ActivityLogEntity(
                    userId = userId,
                    activityType = ActivityType.AD_REWARD,
                    description = "Watched Rewarded Ad (+$reward pts)",
                    pointsChange = reward,
                    timestamp = now
                )
            )
            RepoResult.Success(newPoints, "Earned +$reward pts from rewarded ad!")
        }
    }

    // --- UPI Point Top-Up Packs (UTR Verification & Owner Revenue on Admin Approval) ---
    suspend fun requestPointTopUp(
        userId: Long,
        packName: String,
        pointsAmount: Long,
        priceInr: Double,
        rawRef: String
    ): RepoResult<Unit> {
        val ref = rawRef.trim().uppercase(Locale.US)
        if (!UpiUtils.isValidUtr(ref)) {
            return RepoResult.Error("Enter a valid 12-digit UTR / Transaction Ref ID (8–22 letters/numbers).")
        }
        return db.withTransaction {
            val existing = dao.findTopUpByRef(ref)
            if (existing != null) {
                return@withTransaction RepoResult.Error("This UTR number ($ref) has already been submitted.")
            }
            dao.insertTopUpRequest(
                TopUpRequestEntity(
                    userId = userId,
                    packName = packName,
                    pointsAmount = pointsAmount,
                    priceInr = priceInr,
                    paymentRef = ref,
                    status = TopUpStatus.PENDING
                )
            )
            RepoResult.Success(
                Unit,
                "Payment request submitted! Points will be added after UTR verification."
            )
        }
    }

    suspend fun processTopUpRequest(
        topUpId: Long,
        approve: Boolean,
        rawAdminNote: String = ""
    ): RepoResult<Unit> {
        val noteInput = rawAdminNote.trim()
        if (!approve && noteInput.isEmpty()) {
            return RepoResult.Error("Please enter a rejection reason for the user.")
        }
        return db.withTransaction {
            val req = dao.getTopUpById(topUpId)
                ?: return@withTransaction RepoResult.Error("Top-up request not found.")
            if (req.status != TopUpStatus.PENDING) {
                return@withTransaction RepoResult.Error("Request already processed.")
            }
            val now = System.currentTimeMillis()
            val status = if (approve) TopUpStatus.APPROVED else TopUpStatus.REJECTED
            val finalNote = if (approve) {
                noteInput.ifEmpty { "Payment verified & points credited." }
            } else noteInput

            dao.updateTopUpStatusIfPending(topUpId, status, finalNote, now)
            if (approve) {
                val user = dao.getUserById(req.userId)
                if (user != null) {
                    dao.updateUser(user.copy(points = user.points + req.pointsAmount, updatedAt = now))
                    dao.addEconomyTopUpRevenue(req.priceInr)
                    dao.insertActivity(
                        ActivityLogEntity(
                            userId = req.userId,
                            activityType = ActivityType.TOPUP_CREDIT,
                            description = "Top-Up '${req.packName}' verified (UTR ${req.paymentRef}) +${req.pointsAmount} pts",
                            pointsChange = req.pointsAmount,
                            timestamp = now
                        )
                    )
                }
            }
            val msg = if (approve) {
                "Verified! +${req.pointsAmount} pts added to user wallet."
            } else {
                "Top-up #$topUpId rejected."
            }
            RepoResult.Success(Unit, msg)
        }
    }

    // --- Admin Game & Economy Management ---
    suspend fun updateGameConfig(config: GameConfigEntity): RepoResult<Unit> {
        if (config.minBet < 1L || config.maxBet < config.minBet) {
            return RepoResult.Error("Max bet must be greater than or equal to Min bet.")
        }
        val clamped = config.copy(houseEdgePct = config.houseEdgePct.coerceIn(0.0, 30.0))
        dao.updateGameConfig(clamped)
        return RepoResult.Success(Unit, "Saved settings for ${clamped.title}.")
    }

    suspend fun updateEconomySettings(settings: EconomySettingsEntity): RepoResult<Unit> {
        if (settings.referralBonusPts < 0L || settings.adRewardPts < 0L || settings.dailyAdLimit < 1) {
            return RepoResult.Error("Enter valid positive economy settings.")
        }
        dao.insertEconomySettingsIgnore(EconomySettingsEntity())
        dao.updateEconomySettings(settings)
        return RepoResult.Success(Unit, "Economy & referral settings updated.")
    }

    suspend fun updatePaymentSettings(
        rawUpiId: String,
        rawPayeeName: String,
        qrPath: String?,
        rawPaymentNote: String
    ): RepoResult<Unit> {
        val upiId = rawUpiId.trim()
        val payeeName = rawPayeeName.trim()
        val note = rawPaymentNote.trim()
        if (!UpiUtils.isValidUpiId(upiId)) {
            return RepoResult.Error("Enter a valid UPI ID (e.g., name@ybl or merchant@okaxis).")
        }
        if (payeeName.length < 2) {
            return RepoResult.Error("Enter a valid merchant/payee name.")
        }
        return db.withTransaction {
            val current = dao.getEconomySettings() ?: EconomySettingsEntity().also {
                dao.insertEconomySettingsIgnore(it)
            }
            dao.updateEconomySettings(
                current.copy(
                    adminUpiId = upiId,
                    adminUpiName = payeeName,
                    adminQrPath = qrPath,
                    paymentNote = note.ifEmpty {
                        "Pay exact amount via any UPI app and submit the 12-digit UTR number."
                    }
                )
            )
            RepoResult.Success(Unit, "Admin UPI ID & QR payment settings saved!")
        }
    }

    // --- Casino Mini-Games Atomic Betting Engine (Enforces Admin Game Configs & House Edge) ---
    suspend fun startWager(
        userId: Long,
        gameTitle: String,
        betPoints: Long
    ): RepoResult<Long> {
        if (betPoints <= 0L) return RepoResult.Error("Bet must be greater than 0 points.")
        return db.withTransaction {
            val config = findConfigByTitle(gameTitle)
            if (config != null) {
                if (!config.enabled) {
                    return@withTransaction RepoResult.Error("$gameTitle is currently under maintenance.")
                }
                if (betPoints < config.minBet || betPoints > config.maxBet) {
                    return@withTransaction RepoResult.Error("Bet must be between ${config.minBet} and ${config.maxBet} pts.")
                }
            }
            val user = dao.getUserById(userId)
                ?: return@withTransaction RepoResult.Error("User not found.")
            if (user.points < betPoints) {
                return@withTransaction RepoResult.Error(
                    "Insufficient points! Need $betPoints pts (have ${user.points})."
                )
            }
            val newPoints = user.points - betPoints
            val now = System.currentTimeMillis()
            dao.updateUser(user.copy(points = newPoints, updatedAt = now))
            dao.insertEconomySettingsIgnore(EconomySettingsEntity())
            dao.addEconomyWager(betPoints)
            if (config != null) {
                dao.recordGameWagerStat(config.gameId, betPoints)
            }
            dao.insertActivity(
                ActivityLogEntity(
                    userId = userId,
                    activityType = ActivityType.CASINO_LOSS,
                    description = "$gameTitle wager placed",
                    pointsChange = -betPoints,
                    timestamp = now
                )
            )
            RepoResult.Success(newPoints, "Wager placed")
        }
    }

    suspend fun creditGameWin(
        userId: Long,
        gameTitle: String,
        winPoints: Long,
        detail: String
    ): RepoResult<Long> {
        if (winPoints < 0L) return RepoResult.Error("Invalid payout.")
        return db.withTransaction {
            val config = findConfigByTitle(gameTitle)
            val scaledWin = if (config != null && winPoints > 0L) {
                kotlin.math.floor(winPoints * config.payoutMultiplierScale).toLong().coerceAtLeast(1L)
            } else winPoints

            val user = dao.getUserById(userId)
                ?: return@withTransaction RepoResult.Error("User not found.")
            val newPoints = user.points + scaledWin
            val now = System.currentTimeMillis()
            if (scaledWin > 0L) {
                dao.updateUser(user.copy(points = newPoints, updatedAt = now))
                dao.insertEconomySettingsIgnore(EconomySettingsEntity())
                dao.addEconomyPayout(scaledWin)
                if (config != null) {
                    dao.recordGamePayoutStat(config.gameId, scaledWin)
                }
            }
            dao.insertActivity(
                ActivityLogEntity(
                    userId = userId,
                    activityType = if (scaledWin > 0L) ActivityType.CASINO_WIN else ActivityType.CASINO_LOSS,
                    description = "$gameTitle: $detail",
                    pointsChange = scaledWin,
                    timestamp = now
                )
            )
            RepoResult.Success(newPoints, detail)
        }
    }

    suspend fun settleInstantGame(
        userId: Long,
        gameTitle: String,
        betPoints: Long,
        payoutPoints: Long,
        detail: String
    ): RepoResult<Long> {
        if (betPoints <= 0L) return RepoResult.Error("Bet must be greater than 0 points.")
        val rawPayout = payoutPoints.coerceAtLeast(0L)
        return db.withTransaction {
            val config = findConfigByTitle(gameTitle)
            if (config != null) {
                if (!config.enabled) {
                    return@withTransaction RepoResult.Error("$gameTitle is currently under maintenance.")
                }
                if (betPoints < config.minBet || betPoints > config.maxBet) {
                    return@withTransaction RepoResult.Error("Bet must be between ${config.minBet} and ${config.maxBet} pts.")
                }
            }
            val safePayout = if (config != null && rawPayout > 0L) {
                kotlin.math.floor(rawPayout * config.payoutMultiplierScale).toLong().coerceAtLeast(1L)
            } else rawPayout

            val user = dao.getUserById(userId)
                ?: return@withTransaction RepoResult.Error("User not found.")
            if (user.points < betPoints) {
                return@withTransaction RepoResult.Error(
                    "Insufficient points! Need $betPoints pts (have ${user.points})."
                )
            }
            val netDelta = safePayout - betPoints
            val newPoints = (user.points + netDelta).coerceAtLeast(0L)
            val now = System.currentTimeMillis()
            dao.updateUser(user.copy(points = newPoints, updatedAt = now))
            dao.insertEconomySettingsIgnore(EconomySettingsEntity())
            dao.addEconomyWager(betPoints)
            if (safePayout > 0L) {
                dao.addEconomyPayout(safePayout)
            }
            if (config != null) {
                dao.recordGameWagerStat(config.gameId, betPoints)
                if (safePayout > 0L) dao.recordGamePayoutStat(config.gameId, safePayout)
            }
            dao.insertActivity(
                ActivityLogEntity(
                    userId = userId,
                    activityType = if (safePayout > betPoints) ActivityType.CASINO_WIN else ActivityType.CASINO_LOSS,
                    description = "$gameTitle: $detail",
                    pointsChange = netDelta,
                    timestamp = now
                )
            )
            RepoResult.Success(newPoints, detail)
        }
    }

    private suspend fun findConfigByTitle(title: String): GameConfigEntity? {
        val id = com.example.ui.GameId.entries.firstOrNull {
            it.title.equals(title, ignoreCase = true)
        }?.name ?: return null
        return dao.getGameConfig(id)
    }

    private suspend fun generateUniqueReferralCode(username: String): String {
        val prefix = username.uppercase(Locale.US).take(6)
        repeat(15) {
            val code = "$prefix${100 + random.nextInt(900)}"
            if (dao.findUserByReferralCode(code) == null) return code
        }
        return "$prefix${System.currentTimeMillis() % 10000}"
    }
}

