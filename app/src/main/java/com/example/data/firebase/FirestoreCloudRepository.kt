package com.example.data.firebase

import android.content.Context
import com.example.R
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
import com.example.data.TopUpRequestEntity
import com.example.data.TopUpStatus
import com.example.data.UserEntity
import com.example.data.WithdrawalEntity
import com.example.data.WithdrawalStatus
import com.example.ui.GameId
import com.example.util.ReferralLinks
import com.example.util.UpiUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor

class FirestoreCloudRepository(
    val db: FirebaseFirestore,
    private val appContext: Context
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        context.applicationContext
    )

    private val auth = Firebase.auth
    private val random = SecureRandom()
    private val localQrPrefs by lazy {
        appContext.getSharedPreferences("spinearn_local_qr", Context.MODE_PRIVATE)
    }

    // Reverse lookup tables mapping stable Long UI IDs back to exact Firestore string doc IDs
    val userDocIds = ConcurrentHashMap<Long, String>()
    val adDocIds = ConcurrentHashMap<Long, String>()
    val withdrawalDocIds = ConcurrentHashMap<Long, String>()
    val topUpDocIds = ConcurrentHashMap<Long, String>()
    val ticketDocIds = ConcurrentHashMap<Long, String>()

    fun localQrPath(): String? = localQrPrefs.getString("admin_qr_path", null)
    fun saveLocalQrPath(path: String?) {
        localQrPrefs.edit().putString("admin_qr_path", path).apply()
    }

    fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")
    }

    fun registerUserId(uid: String): Long {
        val local = FirestoreIdCodec.toStableLong(uid)
        userDocIds[local] = uid
        return local
    }

    private fun <T> Flow<T>.handleStreamError(uid: String, path: String, op: OperationType): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Real-time User Observers ---
    fun observeCurrentUser(uid: String): Flow<UserEntity?> = flow {
        val path = "users/$uid"
        val localId = registerUserId(uid)
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    snap.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.toUiEntity(localId)
                }
                .handleStreamError(uid, path, OperationType.GET)
        )
    }

    fun observeUserActivities(uid: String): Flow<List<ActivityLogEntity>> = flow {
        val path = "users/$uid/activities"
        val userLocalId = registerUserId(uid)
        emitAll(
            db.collection("users").document(uid).collection("activities")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val item = doc.toObject(
                            FsActivity::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        item.toUiEntity(userLocalId, FirestoreIdCodec.toStableLong(doc.id))
                    }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeUserWithdrawals(uid: String): Flow<List<WithdrawalEntity>> = flow {
        val path = "withdrawals"
        val userLocalId = registerUserId(uid)
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val item = doc.toObject(
                            FsWithdrawal::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val localId = FirestoreIdCodec.toStableLong(doc.id)
                        withdrawalDocIds[localId] = doc.id
                        item.toUiEntity(localId, userLocalId)
                    }.sortedByDescending { it.requestTimestamp }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeUserTopUps(uid: String): Flow<List<TopUpRequestEntity>> = flow {
        val path = "topup_requests"
        val userLocalId = registerUserId(uid)
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val item = doc.toObject(
                            FsTopUpRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val localId = FirestoreIdCodec.toStableLong(doc.id)
                        topUpDocIds[localId] = doc.id
                        item.toUiEntity(localId, userLocalId)
                    }.sortedByDescending { it.createdAt }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeUserTickets(uid: String): Flow<List<SupportTicketEntity>> = flow {
        val path = "support_tickets"
        val userLocalId = registerUserId(uid)
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val item = doc.toObject(
                            FsSupportTicket::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val localId = FirestoreIdCodec.toStableLong(doc.id)
                        ticketDocIds[localId] = doc.id
                        item.toUiEntity(localId, userLocalId)
                    }.sortedByDescending { it.createdAt }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeEconomySettings(uid: String): Flow<EconomySettingsEntity> = flow {
        val path = "app_config/economy"
        emitAll(
            db.collection("app_config").document("economy")
                .snapshots()
                .map { snap ->
                    snap.toObject(FsEconomySettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.toUiEntity(localQrPath())
                        ?: EconomySettingsEntity(adminQrPath = localQrPath())
                }
                .handleStreamError(uid, path, OperationType.GET)
        )
    }

    fun observeAllGameConfigs(uid: String): Flow<List<GameConfigEntity>> = flow {
        val path = "game_configs"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    val fromCloud = snap.documents.mapNotNull { doc ->
                        doc.toObject(FsGameConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                            ?.toUiEntity()
                    }.associateBy { it.gameId }
                    GameId.entries.map { g ->
                        fromCloud[g.name] ?: GameConfigEntity(
                            gameId = g.name,
                            title = g.title,
                            enabled = true,
                            minBet = 10L,
                            maxBet = 500L,
                            houseEdgePct = 12.0
                        )
                    }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeActiveCustomAds(uid: String): Flow<List<CustomAdEntity>> = flow {
        val path = "custom_ads"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val item = doc.toObject(
                            FsCustomAd::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val localId = FirestoreIdCodec.toStableLong(doc.id)
                        adDocIds[localId] = doc.id
                        item.toUiEntity(localId)
                    }.filter { it.isActive }.sortedByDescending { it.createdAt }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    fun observeReferredUsers(uid: String): Flow<List<UserEntity>> = flow {
        val path = "referral_claims"
        emitAll(
            db.collection(path)
                .whereEqualTo("referrerUid", uid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val claim = doc.toObject(
                            FsReferralClaim::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        UserEntity(
                            userId = FirestoreIdCodec.toStableLong(claim.refereeUid),
                            username = claim.refereeName,
                            passwordHash = "",
                            referralCode = "",
                            createdAt = claim.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }.sortedByDescending { it.createdAt }
                }
                .handleStreamError(uid, path, OperationType.LIST)
        )
    }

    // --- Profile Bootstrap & Auto-Claim Pending Referrals ---
    suspend fun ensureUserProfileExists(pendingReferralCode: String? = null): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val docPath = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val baseName = (user.displayName?.trim().takeUnless { it.isNullOrBlank() }
                    ?: user.email?.substringBefore("@")
                    ?: "Player").take(60)
                val refCode = generateUniqueReferralCode(baseName)
                val profileMap = mutableMapOf<String, Any?>(
                    "displayName" to baseName,
                    "email" to (user.email ?: ""),
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "referralCode" to refCode,
                    "points" to 0L,
                    "spinsTotal" to GameRules.DEFAULT_SPINS,
                    "spinsLeft" to GameRules.DEFAULT_SPINS,
                    "slotsTokens" to GameRules.DEFAULT_TOKENS,
                    "scratchCardsLeft" to GameRules.DEFAULT_SCRATCH_CARDS,
                    "adViewsDate" to GameRules.todayKey(),
                    "adViewsToday" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                userRef.set(profileMap).await()
                val codeRef = db.collection("referral_codes").document(refCode)
                try {
                    codeRef.set(
                        mapOf(
                            "ownerUid" to uid,
                            "ownerName" to baseName,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.CREATE, codeRef.path)
                }
            }
            if (!pendingReferralCode.isNullOrBlank()) {
                applyLateReferralCode(pendingReferralCode)
            }
            claimPendingReferralsForSelf(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimPendingReferralsForSelf(uid: String) {
        val path = "referral_claims"
        try {
            val pending = db.collection(path)
                .whereEqualTo("referrerUid", uid)
                .get()
                .await()
                .documents
                .filter { it.getString("status") == "pending" }

            for (doc in pending) {
                val bonus = (doc.getLong("bonusPts") ?: 0L).coerceIn(0L, 500L)
                val refereeName = doc.getString("refereeName") ?: "a friend"
                db.runTransaction { tx ->
                    val claimSnap = tx.get(doc.reference)
                    if (claimSnap.getString("status") != "pending") return@runTransaction
                    val userRef = db.collection("users").document(uid)
                    val userSnap = tx.get(userRef)
                    if (!userSnap.exists()) return@runTransaction
                    val curPts = userSnap.getLong("points") ?: 0L
                    tx.update(
                        doc.reference,
                        mapOf("status" to "credited", "updatedAt" to FieldValue.serverTimestamp())
                    )
                    tx.update(
                        userRef,
                        mapOf("points" to (curPts + bonus), "updatedAt" to FieldValue.serverTimestamp())
                    )
                    val actRef = userRef.collection("activities").document()
                    tx.set(
                        actRef,
                        mapOf(
                            "activityType" to ActivityType.REFERRAL,
                            "description" to "Referral bonus for inviting $refereeName",
                            "pointsChange" to bonus,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun applyLateReferralCode(rawCode: String): RepoResult<Long> {
        val code = ReferralLinks.extractCode(rawCode)
        if (code.length !in 3..20 || !Regex("^[A-Z0-9]+$").matches(code)) {
            return RepoResult.Error("Enter a valid referral code or invite link.")
        }
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return RepoResult.Error(e.message ?: "Sign in required.")
        }
        return try {
            val codeSnap = db.collection("referral_codes").document(code).get().await()
            if (!codeSnap.exists()) return RepoResult.Error("Referral code not found.")
            val referrerUid = codeSnap.getString("ownerUid") ?: return RepoResult.Error("Invalid referral code.")
            val referrerName = codeSnap.getString("ownerName") ?: "Friend"
            if (referrerUid == uid) return RepoResult.Error("You cannot use your own referral code.")

            val econ = fetchEconomyOrDefault()
            val bonus = econ.referralBonusPts.coerceIn(0L, 500L)
            val userRef = db.collection("users").document(uid)
            val claimRef = db.collection("referral_claims").document(uid)

            val result = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val existingClaim = tx.get(claimRef)
                if (!userSnap.exists()) return@runTransaction "User profile not found."
                if (!userSnap.getString("referredBy").isNullOrBlank() || existingClaim.exists()) {
                    return@runTransaction "You already used a referral code."
                }
                val refereeName = (userSnap.getString("displayName") ?: "Player").take(60)
                val curPts = userSnap.getLong("points") ?: 0L
                tx.update(
                    userRef,
                    mapOf(
                        "referredBy" to referrerName,
                        "points" to (curPts + bonus),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    claimRef,
                    mapOf(
                        "referrerUid" to referrerUid,
                        "referrerName" to referrerName.take(60),
                        "refereeUid" to uid,
                        "refereeName" to refereeName,
                        "bonusPts" to bonus,
                        "status" to "pending",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    userRef.collection("activities").document(),
                    mapOf(
                        "activityType" to ActivityType.REFERRAL,
                        "description" to "Applied referral code from $referrerName",
                        "pointsChange" to bonus,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            if (result != null) RepoResult.Error(result)
            else RepoResult.Success(bonus, "Referral applied! +$bonus pts added & your friend earns +$bonus pts!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "referral_claims/$uid")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not apply referral code."))
        }
    }

    // --- Mini-Games & Daily Bonus ---
    suspend fun spinWheel(): RepoResult<SpinOutcome> {
        val uid = try { requireUserId() } catch (e: Exception) { return RepoResult.Error(e.message ?: "Sign in required.") }
        val config = fetchGameConfigOrDefault(GameId.SPIN_WHEEL.name)
        if (!config.enabled) return RepoResult.Error("Spin Wheel is currently under maintenance.")
        return try {
            val userRef = db.collection("users").document(uid)
            val outcome = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val spinsLeft = (snap.getLong("spinsLeft") ?: 0L).toInt()
                if (spinsLeft <= 0) throw IllegalStateException("No spins left right now! Please check back later.")
                val curPts = snap.getLong("points") ?: 0L
                val winningIndex = random.nextInt(GameRules.wheelSegments.size)
                val rawPrize = GameRules.wheelSegments[winningIndex].prize
                val scaledPrize = if (rawPrize > 0L) floor(rawPrize * config.payoutMultiplierScale).toLong().coerceAtLeast(1L) else 0L
                val newSpins = spinsLeft - 1
                val newPoints = curPts + scaledPrize
                val nowMs = System.currentTimeMillis()
                tx.update(
                    userRef,
                    mapOf(
                        "points" to newPoints,
                        "spinsLeft" to newSpins,
                        "lastSpinTime" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    userRef.collection("activities").document(),
                    mapOf(
                        "activityType" to ActivityType.SPIN_WIN,
                        "description" to "Won $scaledPrize points from Spin Wheel",
                        "pointsChange" to scaledPrize,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                SpinOutcome(winningIndex, scaledPrize, newPoints, newSpins, "You won $scaledPrize points!")
            }.await()
            RepoResult.Success(outcome)
        } catch (e: IllegalStateException) {
            RepoResult.Error(e.message ?: "Cannot spin right now.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not save spin result."))
        }
    }

    suspend fun playSlots(): RepoResult<SlotOutcome> {
        val uid = try { requireUserId() } catch (e: Exception) { return RepoResult.Error(e.message ?: "Sign in required.") }
        val config = fetchGameConfigOrDefault(GameId.SLOT_MACHINE.name)
        if (!config.enabled) return RepoResult.Error("Slot Machine is currently under maintenance.")
        return try {
            val userRef = db.collection("users").document(uid)
            val outcome = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val tokens = (snap.getLong("slotsTokens") ?: 0L).toInt()
                if (tokens < 1) throw IllegalStateException("Not enough slot tokens!")
                val curPts = snap.getLong("points") ?: 0L
                val reels = List(3) { GameRules.slotSymbols[random.nextInt(GameRules.slotSymbols.size)] }
                val allSame = reels[0] == reels[1] && reels[1] == reels[2]
                val cherryCount = reels.count { it == "🍒" }
                val mult = when {
                    allSame -> GameRules.threeOfAKindMultipliers[reels[0]] ?: 0L
                    cherryCount == 2 -> 2L
                    else -> 0L
                }
                val rawWin = mult * 5L
                val winPts = if (rawWin > 0L) floor(rawWin * config.payoutMultiplierScale).toLong().coerceAtLeast(1L) else 0L
                val newTokens = tokens - 1
                val newPoints = curPts + winPts
                tx.update(
                    userRef,
                    mapOf(
                        "points" to newPoints,
                        "slotsTokens" to newTokens,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    userRef.collection("activities").document(),
                    mapOf(
                        "activityType" to if (winPts > 0) ActivityType.SLOT_WIN else ActivityType.SLOT_LOSS,
                        "description" to if (winPts > 0) "Slot win: ${reels.joinToString(" ")} (+$winPts pts)" else "Slot result: ${reels.joinToString(" ")}",
                        "pointsChange" to winPts,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                SlotOutcome(reels, winPts, newTokens, newPoints, if (winPts > 0) "Jackpot! You won $winPts points!" else "No match this time. Try again!")
            }.await()
            RepoResult.Success(outcome)
        } catch (e: IllegalStateException) {
            RepoResult.Error(e.message ?: "Not enough tokens.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not save slot result."))
        }
    }

    suspend fun scratchCard(): RepoResult<ScratchOutcome> {
        val uid = try { requireUserId() } catch (e: Exception) { return RepoResult.Error(e.message ?: "Sign in required.") }
        val config = fetchGameConfigOrDefault(GameId.SCRATCH_CARD.name)
        if (!config.enabled) return RepoResult.Error("Scratch Card is currently under maintenance.")
        return try {
            val userRef = db.collection("users").document(uid)
            val outcome = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val cardsLeft = (snap.getLong("scratchCardsLeft") ?: 0L).toInt()
                if (cardsLeft <= 0) throw IllegalStateException("No scratch cards left today!")
                val curPts = snap.getLong("points") ?: 0L
                val rawPrize = GameRules.scratchPrizes[random.nextInt(GameRules.scratchPrizes.size)]
                val prize = if (rawPrize > 0L) floor(rawPrize * config.payoutMultiplierScale).toLong().coerceAtLeast(1L) else 0L
                val newCards = cardsLeft - 1
                val newPoints = curPts + prize
                tx.update(
                    userRef,
                    mapOf(
                        "points" to newPoints,
                        "scratchCardsLeft" to newCards,
                        "lastScratchTime" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    userRef.collection("activities").document(),
                    mapOf(
                        "activityType" to if (prize > 0) ActivityType.SCRATCH_WIN else ActivityType.SCRATCH_LOSS,
                        "description" to if (prize > 0) "Won $prize points from Scratch Card" else "Scratch Card: No win",
                        "pointsChange" to prize,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                ScratchOutcome(prize, newPoints, newCards, if (prize > 0) "You won $prize points!" else "Better luck next time!")
            }.await()
            RepoResult.Success(outcome)
        } catch (e: IllegalStateException) {
            RepoResult.Error(e.message ?: "No scratch cards left.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not save scratch result."))
        }
    }

    suspend fun claimDailyBonus(): RepoResult<Long> {
        val uid = try { requireUserId() } catch (e: Exception) { return RepoResult.Error(e.message ?: "Sign in required.") }
        val today = GameRules.todayKey()
        val econ = fetchEconomyOrDefault()
        return try {
            val userRef = db.collection("users").document(uid)
            val newPts = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val lastClaim = snap.getString("lastDailyBonusClaimed")
                if (lastClaim != null && lastClaim >= today) {
                    throw IllegalStateException("Daily bonus already claimed today!")
                }
                val bonus = econ.dailyBonusPts
                val updated = (snap.getLong("points") ?: 0L) + bonus
                tx.update(
                    userRef,
                    mapOf(
                        "points" to updated,
                        "lastDailyBonusClaimed" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    userRef.collection("activities").document(),
                    mapOf(
                        "activityType" to ActivityType.BONUS_CLAIM,
                        "description" to "Claimed Daily Bonus ($bonus pts)",
                        "pointsChange" to bonus,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                updated
            }.await()
            RepoResult.Success(newPts, "Daily bonus of ${econ.dailyBonusPts} points claimed!")
        } catch (e: IllegalStateException) {
            RepoResult.Error(e.message ?: "Already claimed today.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not claim daily bonus."))
        }
    }

    suspend fun startWager(gameTitle: String, betPoints: Long): RepoResult<Long> {
        if (betPoints <= 0L) return RepoResult.Error("Bet must be greater than 0 points.")
        val uid = try { requireUserId() } catch (e: Exception) { return RepoResult.Error(e.message ?: "Sign in required.") }
        val config = findConfigByTitle(gameTitle)
        if (!config.enabled) return RepoResult.Error("$gameTitle is currently under maintenance.")
        if (betPoints < config.minBet || betPoints > config.maxBet) {
            return RepoResult.Error("Bet must be between ${config.minBet} and ${config.maxBet} pts.")
        }
        return try {
            val userRef = db.collection("users").document(uid)
            val newPoints = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val curPts = snap.getLong("points") ?: 0L
                if (curPts < betPoints) {
                    throw IllegalStateException("Insufficient points! Need $betPoints pts (have $curPts).")
                }
                val updated = curPts - betPoints
                tx.update(userRef, mapOf("points" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                tx.set(
                    userRef.collection("activities").document(),
                    mapOf(
                        "activityType" to ActivityType.CASINO_LOSS,
                        "description" to "$gameTitle wager placed",
                        "pointsChange" to -betPoints,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                updated
            }.await()
            RepoResult.Success(newPoints, "Wager placed")
        } catch (e: IllegalStateException) {
            RepoResult.Error(e.message ?: "Insufficient points.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not place wager."))
        }
    }

    suspend fun creditGameWin(gameTitle: String, winPoints: Long, detail: String): RepoResult<Long> {
        if (winPoints < 0L) return RepoResult.Error("Invalid payout.")
        val uid = try { requireUserId() } catch (e: Exception) { return RepoResult.Error(e.message ?: "Sign in required.") }
        val config = findConfigByTitle(gameTitle)
        val scaledWin = if (winPoints > 0L) floor(winPoints * config.payoutMultiplierScale).toLong().coerceAtLeast(1L) else 0L
        return try {
            val userRef = db.collection("users").document(uid)
            val newPoints = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val curPts = snap.getLong("points") ?: 0L
                val updated = curPts + scaledWin
                if (scaledWin > 0L) {
                    tx.update(userRef, mapOf("points" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                }
                tx.set(
                    userRef.collection("activities").document(),
                    mapOf(
                        "activityType" to if (scaledWin > 0L) ActivityType.CASINO_WIN else ActivityType.CASINO_LOSS,
                        "description" to "$gameTitle: $detail".take(280),
                        "pointsChange" to scaledWin,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                updated
            }.await()
            RepoResult.Success(newPoints, detail)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not save game win."))
        }
    }

    suspend fun settleInstantGame(
        gameTitle: String,
        betPoints: Long,
        payoutPoints: Long,
        detail: String
    ): RepoResult<Long> {
        if (betPoints <= 0L) return RepoResult.Error("Bet must be greater than 0 points.")
        val uid = try { requireUserId() } catch (e: Exception) { return RepoResult.Error(e.message ?: "Sign in required.") }
        val config = findConfigByTitle(gameTitle)
        if (!config.enabled) return RepoResult.Error("$gameTitle is currently under maintenance.")
        if (betPoints < config.minBet || betPoints > config.maxBet) {
            return RepoResult.Error("Bet must be between ${config.minBet} and ${config.maxBet} pts.")
        }
        val rawPayout = payoutPoints.coerceAtLeast(0L)
        val safePayout = if (rawPayout > 0L) floor(rawPayout * config.payoutMultiplierScale).toLong().coerceAtLeast(1L) else 0L
        return try {
            val userRef = db.collection("users").document(uid)
            val newPoints = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val curPts = snap.getLong("points") ?: 0L
                if (curPts < betPoints) {
                    throw IllegalStateException("Insufficient points! Need $betPoints pts (have $curPts).")
                }
                val netDelta = safePayout - betPoints
                val updated = (curPts + netDelta).coerceAtLeast(0L)
                tx.update(userRef, mapOf("points" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                tx.set(
                    userRef.collection("activities").document(),
                    mapOf(
                        "activityType" to if (safePayout > betPoints) ActivityType.CASINO_WIN else ActivityType.CASINO_LOSS,
                        "description" to "$gameTitle: $detail".take(280),
                        "pointsChange" to netDelta,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                updated
            }.await()
            RepoResult.Success(newPoints, detail)
        } catch (e: IllegalStateException) {
            RepoResult.Error(e.message ?: "Insufficient points.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not settle round."))
        }
    }

    // --- Ads, UPI Top-Ups, Withdrawals & Support Tickets ---
    suspend fun claimCustomAdReward(localAdId: Long): RepoResult<Long> {
        val adDocId = adDocIds[localAdId] ?: return RepoResult.Error("Ad is no longer available.")
        return try {
            val adSnap = db.collection("custom_ads").document(adDocId).get().await()
            val ad = adSnap.toObject(FsCustomAd::class.java) ?: return RepoResult.Error("Ad not found.")
            if (!ad.active) return RepoResult.Error("This ad is currently paused.")
            creditAdPoints(ad.rewardPts, "Watched ad: ${ad.title} (+${ad.rewardPts} pts)", ad.sponsorName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "custom_ads/$adDocId")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not claim ad reward."))
        }
    }

    suspend fun claimRewardedAd(): RepoResult<Long> {
        val econ = fetchEconomyOrDefault()
        return creditAdPoints(econ.adRewardPts, "Watched Rewarded Ad (+${econ.adRewardPts} pts)", "Rewarded Ad")
    }

    private suspend fun creditAdPoints(reward: Long, description: String, sponsor: String): RepoResult<Long> {
        val uid = try { requireUserId() } catch (e: Exception) { return RepoResult.Error(e.message ?: "Sign in required.") }
        val econ = fetchEconomyOrDefault()
        val today = GameRules.todayKey()
        return try {
            val userRef = db.collection("users").document(uid)
            val newPts = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val viewsDate = snap.getString("adViewsDate")
                val viewsToday = if (viewsDate == today) (snap.getLong("adViewsToday") ?: 0L).toInt() else 0
                if (viewsToday >= econ.dailyAdLimit) {
                    throw IllegalStateException("Daily ad limit reached (${econ.dailyAdLimit}/day). Come back tomorrow!")
                }
                val updated = (snap.getLong("points") ?: 0L) + reward
                tx.update(
                    userRef,
                    mapOf(
                        "points" to updated,
                        "adViewsDate" to today,
                        "adViewsToday" to (viewsToday + 1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    userRef.collection("activities").document(),
                    mapOf(
                        "activityType" to ActivityType.AD_REWARD,
                        "description" to description.take(280),
                        "pointsChange" to reward,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                updated
            }.await()
            RepoResult.Success(newPts, "Earned +$reward pts from $sponsor!")
        } catch (e: IllegalStateException) {
            RepoResult.Error(e.message ?: "Daily limit reached.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not credit ad reward."))
        }
    }

    suspend fun requestPointTopUp(
        packName: String,
        pointsAmount: Long,
        priceInr: Double,
        rawRef: String
    ): RepoResult<Unit> {
        val utr = rawRef.trim().uppercase(Locale.US)
        if (!UpiUtils.isValidUtr(utr)) {
            return RepoResult.Error("Enter a valid 12-digit UTR / Transaction Ref ID (8–22 letters/numbers).")
        }
        val uid = try { requireUserId() } catch (e: Exception) { return RepoResult.Error(e.message ?: "Sign in required.") }
        val username = (auth.currentUser?.displayName ?: auth.currentUser?.email?.substringBefore("@") ?: "Player").take(60)
        val docPath = "topup_requests/$utr"
        return try {
            db.collection("topup_requests").document(utr).set(
                mapOf(
                    "userId" to uid,
                    "username" to username,
                    "packName" to packName.take(80),
                    "pointsAmount" to pointsAmount,
                    "priceInr" to priceInr,
                    "paymentRef" to utr,
                    "status" to TopUpStatus.PENDING,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            RepoResult.Success(Unit, "Payment request submitted! Points will be added after UTR verification.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            val fsCode = generateSequence<Throwable>(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()?.code
            if (fsCode == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                RepoResult.Error("This UTR number ($utr) has already been submitted or cannot be reused.")
            } else {
                RepoResult.Error(friendlyFirestoreMessage(e, "Could not submit payment request."))
            }
        }
    }

    suspend fun requestWithdrawal(amountPoints: Long, method: String, rawDetails: String): RepoResult<Long> {
        val details = rawDetails.trim()
        if (amountPoints < GameRules.MIN_WITHDRAWAL_POINTS) {
            return RepoResult.Error("Minimum withdrawal is ${GameRules.MIN_WITHDRAWAL_POINTS} points.")
        }
        if (method.isBlank() || details.length < 3) {
            return RepoResult.Error("Please select a method and enter valid details.")
        }
        val uid = try { requireUserId() } catch (e: Exception) { return RepoResult.Error(e.message ?: "Sign in required.") }
        val username = (auth.currentUser?.displayName ?: auth.currentUser?.email?.substringBefore("@") ?: "Player").take(60)
        return try {
            val userRef = db.collection("users").document(uid)
            val wRef = db.collection("withdrawals").document()
            val newPts = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val curPts = snap.getLong("points") ?: 0L
                if (curPts < amountPoints) {
                    throw IllegalStateException("Insufficient points for this withdrawal.")
                }
                val updated = curPts - amountPoints
                tx.update(userRef, mapOf("points" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                tx.set(
                    wRef,
                    mapOf(
                        "userId" to uid,
                        "username" to username,
                        "amountPoints" to amountPoints,
                        "method" to method.take(80),
                        "details" to details.take(200),
                        "status" to WithdrawalStatus.PENDING,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    userRef.collection("activities").document(),
                    mapOf(
                        "activityType" to ActivityType.WITHDRAWAL_REQUEST,
                        "description" to "Withdrawal requested: $amountPoints pts via $method (on hold)",
                        "pointsChange" to -amountPoints,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                updated
            }.await()
            RepoResult.Success(newPts, "Withdrawal request for $amountPoints pts submitted for review.")
        } catch (e: IllegalStateException) {
            RepoResult.Error(e.message ?: "Insufficient points.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "withdrawals")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not submit withdrawal request."))
        }
    }

    suspend fun submitSupportTicket(rawSubject: String, rawMessage: String): RepoResult<Unit> {
        val subject = rawSubject.trim()
        val message = rawMessage.trim()
        if (subject.length < 3) return RepoResult.Error("Subject must be at least 3 characters.")
        if (message.length < 6) return RepoResult.Error("Please describe your issue in a bit more detail.")
        val uid = try { requireUserId() } catch (e: Exception) { return RepoResult.Error(e.message ?: "Sign in required.") }
        val username = (auth.currentUser?.displayName ?: auth.currentUser?.email?.substringBefore("@") ?: "Player").take(60)
        return try {
            db.collection("support_tickets").document().set(
                mapOf(
                    "userId" to uid,
                    "username" to username,
                    "subject" to subject.take(120),
                    "message" to message.take(1000),
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            RepoResult.Success(Unit, "Support ticket sent! Our team will review it shortly.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "support_tickets")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not send support ticket."))
        }
    }

    // --- Helpers ---
    private suspend fun fetchEconomyOrDefault(): EconomySettingsEntity {
        return try {
            db.collection("app_config").document("economy").get().await()
                .toObject(FsEconomySettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toUiEntity(localQrPath())
                ?: EconomySettingsEntity(adminQrPath = localQrPath())
        } catch (_: Exception) {
            EconomySettingsEntity(adminQrPath = localQrPath())
        }
    }

    private suspend fun fetchGameConfigOrDefault(gameId: String): GameConfigEntity {
        return try {
            db.collection("game_configs").document(gameId).get().await()
                .toObject(FsGameConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.copy(id = gameId)
                ?.toUiEntity()
                ?: GameConfigEntity(gameId = gameId, title = gameId)
        } catch (_: Exception) {
            GameConfigEntity(gameId = gameId, title = gameId)
        }
    }

    private suspend fun findConfigByTitle(title: String): GameConfigEntity {
        val game = GameId.entries.firstOrNull { it.title.equals(title, ignoreCase = true) }
            ?: return GameConfigEntity(gameId = title, title = title)
        return fetchGameConfigOrDefault(game.name).copy(title = game.title)
    }

    private suspend fun generateUniqueReferralCode(displayName: String): String {
        val clean = displayName.uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "").ifEmpty { "SPIN" }.take(6)
        repeat(8) {
            val candidate = "$clean${100 + random.nextInt(900)}"
            val exists = try {
                db.collection("referral_codes").document(candidate).get().await().exists()
            } catch (_: Exception) {
                false
            }
            if (!exists) return candidate
        }
        return "$clean${(System.currentTimeMillis() % 10000).toString().padStart(4, '0')}"
    }
}
