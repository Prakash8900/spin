package com.example.data.firebase

import com.example.data.ActivityLogEntity
import com.example.data.ActivityType
import com.example.data.CustomAdEntity
import com.example.data.EconomySettingsEntity
import com.example.data.GameConfigEntity
import com.example.data.RepoResult
import com.example.data.SupportTicketWithUser
import com.example.data.TicketStatus
import com.example.data.TopUpStatus
import com.example.data.TopUpWithUser
import com.example.data.UserEntity
import com.example.data.WithdrawalStatus
import com.example.data.WithdrawalWithUser
import com.example.ui.GameId
import com.example.util.UpiUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreAdminRepository(private val cloud: FirestoreCloudRepository) {
    private val db get() = cloud.db

    // --- Real-time Admin Observers (Only subscribed when signed in as verified Admin) ---
    fun observeAllUsers(): Flow<List<UserEntity>> = flow {
        if (!isAuthorizedAdminUser()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("users").snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val localId = cloud.registerUserId(doc.id)
                        doc.toObject(FsUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.toUiEntity(localId)
                    }.sortedByDescending { it.points }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "users")
                    emit(emptyList())
                }
        )
    }

    fun observeAllWithdrawals(): Flow<List<WithdrawalWithUser>> = flow {
        if (!isAuthorizedAdminUser()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("withdrawals").snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val item = doc.toObject(FsWithdrawal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: return@mapNotNull null
                        val localId = FirestoreIdCodec.toStableLong(doc.id)
                        cloud.withdrawalDocIds[localId] = doc.id
                        item.toAdminUiEntity(localId, cloud.registerUserId(item.userId))
                    }.sortedByDescending { it.requestTimestamp }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "withdrawals")
                    emit(emptyList())
                }
        )
    }

    fun observeAllTopUps(): Flow<List<TopUpWithUser>> = flow {
        if (!isAuthorizedAdminUser()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("topup_requests").snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val item = doc.toObject(FsTopUpRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: return@mapNotNull null
                        val localId = FirestoreIdCodec.toStableLong(doc.id)
                        cloud.topUpDocIds[localId] = doc.id
                        item.toAdminUiEntity(localId, cloud.registerUserId(item.userId))
                    }.sortedByDescending { it.createdAt }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "topup_requests")
                    emit(emptyList())
                }
        )
    }

    fun observeAllTickets(): Flow<List<SupportTicketWithUser>> = flow {
        if (!isAuthorizedAdminUser()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("support_tickets").snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val item = doc.toObject(FsSupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: return@mapNotNull null
                        val localId = FirestoreIdCodec.toStableLong(doc.id)
                        cloud.ticketDocIds[localId] = doc.id
                        item.toAdminUiEntity(localId, cloud.registerUserId(item.userId))
                    }.sortedByDescending { it.createdAt }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "support_tickets")
                    emit(emptyList())
                }
        )
    }

    fun observeAllCustomAds(): Flow<List<CustomAdEntity>> = flow {
        if (!isAuthorizedAdminUser()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("custom_ads").snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val item = doc.toObject(FsCustomAd::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: return@mapNotNull null
                        val localId = FirestoreIdCodec.toStableLong(doc.id)
                        cloud.adDocIds[localId] = doc.id
                        item.toUiEntity(localId)
                    }.sortedByDescending { it.createdAt }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "custom_ads")
                    emit(emptyList())
                }
        )
    }

    fun observeInspectedUserActivities(localUserId: Long): Flow<List<ActivityLogEntity>> {
        val uid = cloud.userDocIds[localUserId] ?: return flow { emit(emptyList()) }
        return cloud.observeUserActivities(uid)
    }

    // --- Seed Cloud Defaults on First Admin Access ---
    suspend fun ensureAdminDefaultsSeeded() {
        if (!isAuthorizedAdminUser()) return
        try {
            val econRef = db.collection("app_config").document("economy")
            if (!econRef.get().await().exists()) {
                val defaults = EconomySettingsEntity()
                econRef.set(
                    mapOf(
                        "referralBonusPts" to defaults.referralBonusPts,
                        "dailyBonusPts" to defaults.dailyBonusPts,
                        "adRewardPts" to defaults.adRewardPts,
                        "adOwnerRevenueInr" to defaults.adOwnerRevenueInr,
                        "dailyAdLimit" to defaults.dailyAdLimit,
                        "totalAdViews" to 0L,
                        "totalAdRevenueInr" to 0.0,
                        "totalTopUpRevenueInr" to 0.0,
                        "totalGameWageredPts" to 0L,
                        "totalGamePaidPts" to 0L,
                        "adminUpiId" to defaults.adminUpiId,
                        "adminUpiName" to defaults.adminUpiName,
                        "paymentNote" to defaults.paymentNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val existingGames = db.collection("game_configs").get().await().documents.map { it.id }.toSet()
            GameId.entries.forEach { game ->
                if (game.name !in existingGames) {
                    db.collection("game_configs").document(game.name).set(
                        mapOf(
                            "title" to game.title,
                            "enabled" to true,
                            "minBet" to 10L,
                            "maxBet" to 500L,
                            "houseEdgePct" to 12.0,
                            "totalBetsCount" to 0L,
                            "totalWagered" to 0L,
                            "totalPaidOut" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            if (db.collection("custom_ads").get().await().isEmpty) {
                db.collection("custom_ads").document().set(
                    mapOf(
                        "title" to "Boost Gaming Gear Deal",
                        "description" to "Preview this short sponsor spotlight to unlock bonus arcade points instantly.",
                        "sponsorName" to "Demo Sponsor • GearHub",
                        "rewardPts" to 20L,
                        "durationSec" to 5,
                        "ownerRevenueInr" to 0.60,
                        "active" to true,
                        "totalViews" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/economy")
        }
    }

    // --- Admin Actions ---
    suspend fun processWithdrawal(localId: Long, approve: Boolean, rawReason: String): RepoResult<Unit> {
        val reason = rawReason.trim()
        if (!approve && reason.isEmpty()) return RepoResult.Error("Rejection reason is required.")
        val docId = cloud.withdrawalDocIds[localId] ?: return RepoResult.Error("Withdrawal not found.")
        val status = if (approve) WithdrawalStatus.APPROVED else WithdrawalStatus.REJECTED
        val finalNote = if (approve) reason.ifEmpty { "Approved and processed." } else reason
        return try {
            val wRef = db.collection("withdrawals").document(docId)
            db.runTransaction { tx ->
                val snap = tx.get(wRef)
                if (snap.getString("status") != WithdrawalStatus.PENDING) {
                    throw IllegalStateException("This request was already processed.")
                }
                val uid = snap.getString("userId") ?: throw IllegalStateException("Missing user ID.")
                val amount = snap.getLong("amountPoints") ?: 0L
                val method = snap.getString("method") ?: ""
                val userRef = db.collection("users").document(uid)
                tx.update(
                    wRef,
                    mapOf(
                        "status" to status,
                        "adminNotes" to finalNote.take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (!approve) {
                    val userSnap = tx.get(userRef)
                    if (userSnap.exists()) {
                        val cur = userSnap.getLong("points") ?: 0L
                        tx.update(userRef, mapOf("points" to (cur + amount), "updatedAt" to FieldValue.serverTimestamp()))
                    }
                    tx.set(
                        userRef.collection("activities").document(),
                        mapOf(
                            "activityType" to ActivityType.WITHDRAWAL_REJECTED,
                            "description" to "Withdrawal of $amount pts rejected & refunded. Reason: $finalNote".take(280),
                            "pointsChange" to amount,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        userRef.collection("activities").document(),
                        mapOf(
                            "activityType" to ActivityType.WITHDRAWAL_APPROVED,
                            "description" to "Withdrawal of $amount pts approved via $method.".take(280),
                            "pointsChange" to 0L,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            RepoResult.Success(Unit, "Withdrawal marked as $status.")
        } catch (e: IllegalStateException) {
            RepoResult.Error(e.message ?: "Already processed.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "withdrawals/$docId")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not update withdrawal."))
        }
    }

    suspend fun processTopUpRequest(localId: Long, approve: Boolean, rawNote: String): RepoResult<Unit> {
        val noteInput = rawNote.trim()
        if (!approve && noteInput.isEmpty()) return RepoResult.Error("Please enter a rejection reason.")
        val docId = cloud.topUpDocIds[localId] ?: return RepoResult.Error("Top-up request not found.")
        val status = if (approve) TopUpStatus.APPROVED else TopUpStatus.REJECTED
        val finalNote = if (approve) noteInput.ifEmpty { "Payment verified & points credited." } else noteInput
        return try {
            val reqRef = db.collection("topup_requests").document(docId)
            val econRef = db.collection("app_config").document("economy")
            val ptsAdded = db.runTransaction { tx ->
                val snap = tx.get(reqRef)
                if (snap.getString("status") != TopUpStatus.PENDING) {
                    throw IllegalStateException("Request already processed.")
                }
                val uid = snap.getString("userId") ?: throw IllegalStateException("Missing user ID.")
                val pts = snap.getLong("pointsAmount") ?: 0L
                val price = (snap.get("priceInr") as? Number)?.toDouble() ?: 0.0
                val packName = snap.getString("packName") ?: "Point Pack"
                val ref = snap.getString("paymentRef") ?: docId
                val userRef = db.collection("users").document(uid)
                val userSnap = if (approve) tx.get(userRef) else null
                val econSnap = if (approve) tx.get(econRef) else null

                tx.update(
                    reqRef,
                    mapOf(
                        "status" to status,
                        "adminNote" to finalNote.take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (approve && userSnap != null && userSnap.exists()) {
                    val curPts = userSnap.getLong("points") ?: 0L
                    tx.update(userRef, mapOf("points" to (curPts + pts), "updatedAt" to FieldValue.serverTimestamp()))
                    tx.set(
                        userRef.collection("activities").document(),
                        mapOf(
                            "activityType" to ActivityType.TOPUP_CREDIT,
                            "description" to "Top-Up '$packName' verified (UTR $ref) +$pts pts".take(280),
                            "pointsChange" to pts,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (econSnap != null && econSnap.exists()) {
                        val curRev = (econSnap.get("totalTopUpRevenueInr") as? Number)?.toDouble() ?: 0.0
                        tx.update(
                            econRef,
                            mapOf(
                                "totalTopUpRevenueInr" to (curRev + price),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                pts
            }.await()
            RepoResult.Success(Unit, if (approve) "Verified! +$ptsAdded pts added to user wallet." else "Top-up rejected.")
        } catch (e: IllegalStateException) {
            RepoResult.Error(e.message ?: "Already processed.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "topup_requests/$docId")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not process top-up."))
        }
    }

    suspend fun adjustUserAccount(
        localUserId: Long,
        pointsDelta: Long,
        spins: Int,
        tokens: Int,
        scratch: Int
    ): RepoResult<Unit> {
        val uid = cloud.userDocIds[localUserId] ?: return RepoResult.Error("User not found.")
        return try {
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) throw IllegalStateException("User not found.")
                val curPts = snap.getLong("points") ?: 0L
                val targetPts = curPts + pointsDelta
                if (targetPts < 0L) {
                    throw IllegalStateException("Cannot deduct ${-pointsDelta} pts; user only has $curPts pts.")
                }
                tx.update(
                    userRef,
                    mapOf(
                        "points" to targetPts,
                        "spinsLeft" to spins.coerceIn(0, 999),
                        "slotsTokens" to tokens.coerceIn(0, 999),
                        "scratchCardsLeft" to scratch.coerceIn(0, 999),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (pointsDelta != 0L) {
                    tx.set(
                        userRef.collection("activities").document(),
                        mapOf(
                            "activityType" to ActivityType.ADMIN_UPDATE,
                            "description" to if (pointsDelta > 0) "Admin credited $pointsDelta points." else "Admin deducted ${-pointsDelta} points.",
                            "pointsChange" to pointsDelta,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            RepoResult.Success(Unit, "User account updated in cloud!")
        } catch (e: IllegalStateException) {
            RepoResult.Error(e.message ?: "Invalid balance update.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not update user."))
        }
    }

    suspend fun replyTicket(localId: Long, rawReply: String, markResolved: Boolean): RepoResult<Unit> {
        val reply = rawReply.trim()
        if (reply.isEmpty()) return RepoResult.Error("Please enter a reply note.")
        val docId = cloud.ticketDocIds[localId] ?: return RepoResult.Error("Ticket not found.")
        val status = if (markResolved) TicketStatus.RESOLVED else TicketStatus.OPEN
        return try {
            db.collection("support_tickets").document(docId).update(
                mapOf(
                    "status" to status,
                    "adminReply" to reply.take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            RepoResult.Success(Unit, if (markResolved) "Ticket resolved." else "Reply saved.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "support_tickets/$docId")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not update ticket."))
        }
    }

    suspend fun updateGameConfig(config: GameConfigEntity): RepoResult<Unit> {
        if (config.minBet < 1L || config.maxBet < config.minBet) {
            return RepoResult.Error("Max bet must be >= Min bet.")
        }
        val clampedEdge = config.houseEdgePct.coerceIn(0.0, 30.0)
        return try {
            db.collection("game_configs").document(config.gameId).set(
                mapOf(
                    "title" to config.title.take(80),
                    "enabled" to config.enabled,
                    "minBet" to config.minBet,
                    "maxBet" to config.maxBet,
                    "houseEdgePct" to clampedEdge,
                    "totalBetsCount" to config.totalBetsCount,
                    "totalWagered" to config.totalWagered,
                    "totalPaidOut" to config.totalPaidOut,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            RepoResult.Success(Unit, "Saved cloud settings for ${config.title}.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "game_configs/${config.gameId}")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not save game config."))
        }
    }

    suspend fun updateEconomySettings(settings: EconomySettingsEntity): RepoResult<Unit> {
        if (settings.referralBonusPts < 0L || settings.adRewardPts < 0L || settings.dailyAdLimit < 1) {
            return RepoResult.Error("Enter valid positive economy settings.")
        }
        return try {
            db.collection("app_config").document("economy").set(
                mapOf(
                    "referralBonusPts" to settings.referralBonusPts.coerceIn(0L, 10000L),
                    "dailyBonusPts" to settings.dailyBonusPts.coerceIn(0L, 10000L),
                    "adRewardPts" to settings.adRewardPts.coerceIn(0L, 1000L),
                    "adOwnerRevenueInr" to settings.adOwnerRevenueInr.coerceAtLeast(0.0),
                    "dailyAdLimit" to settings.dailyAdLimit.coerceIn(1, 100),
                    "totalAdViews" to settings.totalAdViews,
                    "totalAdRevenueInr" to settings.totalAdRevenueInr,
                    "totalTopUpRevenueInr" to settings.totalTopUpRevenueInr,
                    "totalGameWageredPts" to settings.totalGameWageredPts,
                    "totalGamePaidPts" to settings.totalGamePaidPts,
                    "adminUpiId" to settings.adminUpiId.take(100),
                    "adminUpiName" to settings.adminUpiName.take(80),
                    "paymentNote" to settings.paymentNote.take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            RepoResult.Success(Unit, "Economy & referral settings synced to cloud.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/economy")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not update economy settings."))
        }
    }

    suspend fun updatePaymentSettings(
        rawUpiId: String,
        rawPayeeName: String,
        qrPath: String?,
        rawNote: String
    ): RepoResult<Unit> {
        val upiId = rawUpiId.trim()
        val payeeName = rawPayeeName.trim()
        val note = rawNote.trim().ifEmpty {
            "Pay exact amount via any UPI app and submit the 12-digit UTR number."
        }
        if (!UpiUtils.isValidUpiId(upiId)) {
            return RepoResult.Error("Enter a valid UPI ID (e.g., name@ybl or merchant@okaxis).")
        }
        if (payeeName.length < 2) {
            return RepoResult.Error("Enter a valid merchant/payee name.")
        }
        cloud.saveLocalQrPath(qrPath)
        return try {
            val econRef = db.collection("app_config").document("economy")
            if (econRef.get().await().exists()) {
                econRef.update(
                    mapOf(
                        "adminUpiId" to upiId.take(100),
                        "adminUpiName" to payeeName.take(80),
                        "paymentNote" to note.take(400),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val defaults = EconomySettingsEntity()
                econRef.set(
                    mapOf(
                        "referralBonusPts" to defaults.referralBonusPts,
                        "dailyBonusPts" to defaults.dailyBonusPts,
                        "adRewardPts" to defaults.adRewardPts,
                        "adOwnerRevenueInr" to defaults.adOwnerRevenueInr,
                        "dailyAdLimit" to defaults.dailyAdLimit,
                        "totalAdViews" to 0L,
                        "totalAdRevenueInr" to 0.0,
                        "totalTopUpRevenueInr" to 0.0,
                        "totalGameWageredPts" to 0L,
                        "totalGamePaidPts" to 0L,
                        "adminUpiId" to upiId.take(100),
                        "adminUpiName" to payeeName.take(80),
                        "paymentNote" to note.take(400),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            RepoResult.Success(Unit, "Admin UPI ID synced to all devices! (Custom QR image stays local)")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/economy")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not save UPI settings."))
        }
    }

    suspend fun saveCustomAd(
        localAdId: Long,
        rawTitle: String,
        rawDescription: String,
        rawSponsor: String,
        rewardPts: Long,
        durationSec: Int,
        ownerRevenueInr: Double,
        active: Boolean
    ): RepoResult<Unit> {
        val title = rawTitle.trim()
        val description = rawDescription.trim().ifEmpty { "Watch this sponsor clip to earn bonus points." }
        val sponsor = rawSponsor.trim()
        if (title.length < 3) return RepoResult.Error("Ad title must be at least 3 characters.")
        if (sponsor.length < 2) return RepoResult.Error("Enter a sponsor name.")
        if (rewardPts !in 1L..1000L) return RepoResult.Error("Reward points must be 1–1000.")
        if (durationSec !in 2..60) return RepoResult.Error("Duration must be 2–60 seconds.")
        if (ownerRevenueInr < 0.0) return RepoResult.Error("Owner revenue cannot be negative.")
        return try {
            val docId = if (localAdId == 0L) null else cloud.adDocIds[localAdId]
            if (docId == null) {
                db.collection("custom_ads").document().set(
                    mapOf(
                        "title" to title.take(100),
                        "description" to description.take(400),
                        "sponsorName" to sponsor.take(80),
                        "rewardPts" to rewardPts,
                        "durationSec" to durationSec,
                        "ownerRevenueInr" to ownerRevenueInr,
                        "active" to active,
                        "totalViews" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                RepoResult.Success(Unit, "New ad \"$title\" published to cloud!")
            } else {
                db.collection("custom_ads").document(docId).update(
                    mapOf(
                        "title" to title.take(100),
                        "description" to description.take(400),
                        "sponsorName" to sponsor.take(80),
                        "rewardPts" to rewardPts,
                        "durationSec" to durationSec,
                        "ownerRevenueInr" to ownerRevenueInr,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                RepoResult.Success(Unit, "Updated ad \"$title\".")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "custom_ads")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not save ad."))
        }
    }

    suspend fun toggleCustomAd(ad: CustomAdEntity, active: Boolean): RepoResult<Unit> {
        val docId = cloud.adDocIds[ad.adId] ?: return RepoResult.Error("Ad not found.")
        return try {
            db.collection("custom_ads").document(docId).update(
                mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            RepoResult.Success(Unit, if (active) "\"${ad.title}\" enabled." else "\"${ad.title}\" paused.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "custom_ads/$docId")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not toggle ad."))
        }
    }

    suspend fun deleteCustomAd(localAdId: Long): RepoResult<Unit> {
        val docId = cloud.adDocIds[localAdId] ?: return RepoResult.Error("Ad not found.")
        return try {
            db.collection("custom_ads").document(docId).delete().await()
            RepoResult.Success(Unit, "Ad deleted.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "custom_ads/$docId")
            RepoResult.Error(friendlyFirestoreMessage(e, "Could not delete ad."))
        }
    }
}
