package com.example.data.firebase

import androidx.annotation.Keep
import com.example.data.ActivityLogEntity
import com.example.data.CustomAdEntity
import com.example.data.EconomySettingsEntity
import com.example.data.GameConfigEntity
import com.example.data.SupportTicketEntity
import com.example.data.SupportTicketWithUser
import com.example.data.TopUpRequestEntity
import com.example.data.TopUpStatus
import com.example.data.TopUpWithUser
import com.example.data.UserEntity
import com.example.data.WithdrawalEntity
import com.example.data.WithdrawalStatus
import com.example.data.WithdrawalWithUser
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.abs

@Keep
@IgnoreExtraProperties
data class FsUserProfile(
    @DocumentId val id: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val referralCode: String = "",
    val referredBy: String? = null,
    val points: Long = 0L,
    val spinsTotal: Int = 5,
    val spinsLeft: Int = 5,
    val slotsTokens: Int = 10,
    val scratchCardsLeft: Int = 3,
    val lastDailyBonusClaimed: String? = null,
    val lastSpinTime: Long? = null,
    val lastScratchTime: Long? = null,
    val adViewsDate: String? = null,
    val adViewsToday: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toUiEntity(localId: Long): UserEntity = UserEntity(
        userId = localId,
        username = displayName.ifBlank { email.substringBefore("@").ifBlank { "Player" } },
        passwordHash = "",
        referralCode = referralCode,
        referredBy = referredBy,
        points = points,
        spinsTotal = spinsTotal,
        spinsLeft = spinsLeft,
        lastSpinTime = lastSpinTime,
        slotsTokens = slotsTokens,
        scratchCardsLeft = scratchCardsLeft,
        lastScratchTime = lastScratchTime,
        lastDailyBonusClaimed = lastDailyBonusClaimed,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsActivity(
    @DocumentId val id: String = "",
    val activityType: String = "",
    val description: String = "",
    val pointsChange: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toUiEntity(userLocalId: Long, localId: Long): ActivityLogEntity = ActivityLogEntity(
        logId = localId,
        userId = userLocalId,
        activityType = activityType,
        description = description,
        pointsChange = pointsChange,
        timestamp = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsReferralCode(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsReferralClaim(
    @DocumentId val id: String = "",
    val referrerUid: String = "",
    val referrerName: String = "",
    val refereeUid: String = "",
    val refereeName: String = "",
    val bonusPts: Long = 50L,
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsWithdrawal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val amountPoints: Long = 0L,
    val method: String = "",
    val details: String = "",
    val status: String = WithdrawalStatus.PENDING,
    val adminNotes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toUiEntity(localId: Long, userLocalId: Long): WithdrawalEntity = WithdrawalEntity(
        withdrawalId = localId,
        userId = userLocalId,
        amountPoints = amountPoints,
        method = method,
        details = details,
        status = status,
        requestTimestamp = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        processedTimestamp = updatedAt?.toDate()?.time,
        adminNotes = adminNotes
    )

    fun toAdminUiEntity(localId: Long, userLocalId: Long): WithdrawalWithUser = WithdrawalWithUser(
        withdrawalId = localId,
        userId = userLocalId,
        username = username,
        amountPoints = amountPoints,
        method = method,
        details = details,
        status = status,
        requestTimestamp = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        processedTimestamp = updatedAt?.toDate()?.time,
        adminNotes = adminNotes
    )
}

@Keep
@IgnoreExtraProperties
data class FsTopUpRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val packName: String = "",
    val pointsAmount: Long = 0L,
    val priceInr: Double = 0.0,
    val paymentRef: String = "",
    val status: String = TopUpStatus.PENDING,
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toUiEntity(localId: Long, userLocalId: Long): TopUpRequestEntity = TopUpRequestEntity(
        topUpId = localId,
        userId = userLocalId,
        packName = packName,
        pointsAmount = pointsAmount,
        priceInr = priceInr,
        paymentRef = paymentRef,
        status = status,
        adminNote = adminNote,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        processedAt = updatedAt?.toDate()?.time
    )

    fun toAdminUiEntity(localId: Long, userLocalId: Long): TopUpWithUser = TopUpWithUser(
        topUpId = localId,
        userId = userLocalId,
        username = username,
        packName = packName,
        pointsAmount = pointsAmount,
        priceInr = priceInr,
        paymentRef = paymentRef,
        status = status,
        adminNote = adminNote,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsSupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "open",
    val adminReply: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toUiEntity(localId: Long, userLocalId: Long): SupportTicketEntity = SupportTicketEntity(
        ticketId = localId,
        userId = userLocalId,
        subject = subject,
        message = message,
        status = status,
        adminReply = adminReply,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    )

    fun toAdminUiEntity(localId: Long, userLocalId: Long): SupportTicketWithUser = SupportTicketWithUser(
        ticketId = localId,
        userId = userLocalId,
        username = username,
        subject = subject,
        message = message,
        status = status,
        adminReply = adminReply,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FsEconomySettings(
    @DocumentId val id: String = "",
    val referralBonusPts: Long = 50L,
    val dailyBonusPts: Long = 25L,
    val adRewardPts: Long = 15L,
    val adOwnerRevenueInr: Double = 0.50,
    val dailyAdLimit: Int = 10,
    val totalAdViews: Long = 0L,
    val totalAdRevenueInr: Double = 0.0,
    val totalTopUpRevenueInr: Double = 0.0,
    val totalGameWageredPts: Long = 0L,
    val totalGamePaidPts: Long = 0L,
    val adminUpiId: String = "spinearn@upi",
    val adminUpiName: String = "SpinEarn Rewards",
    val paymentNote: String = "Pay exact amount via any UPI app and submit the 12-digit UTR number for quick verification.",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toUiEntity(localQrPath: String? = null): EconomySettingsEntity = EconomySettingsEntity(
        id = 1,
        referralBonusPts = referralBonusPts,
        dailyBonusPts = dailyBonusPts,
        adRewardPts = adRewardPts,
        adOwnerRevenueInr = adOwnerRevenueInr,
        dailyAdLimit = dailyAdLimit,
        totalAdViews = totalAdViews,
        totalAdRevenueInr = totalAdRevenueInr,
        totalTopUpRevenueInr = totalTopUpRevenueInr,
        totalGameWageredPts = totalGameWageredPts,
        totalGamePaidPts = totalGamePaidPts,
        adminUpiId = adminUpiId,
        adminUpiName = adminUpiName,
        adminQrPath = localQrPath,
        paymentNote = paymentNote
    )
}

@Keep
@IgnoreExtraProperties
data class FsGameConfig(
    @DocumentId val id: String = "",
    val title: String = "",
    val enabled: Boolean = true,
    val minBet: Long = 10L,
    val maxBet: Long = 500L,
    val houseEdgePct: Double = 12.0,
    val totalBetsCount: Long = 0L,
    val totalWagered: Long = 0L,
    val totalPaidOut: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toUiEntity(): GameConfigEntity = GameConfigEntity(
        gameId = id,
        title = title,
        enabled = enabled,
        minBet = minBet,
        maxBet = maxBet,
        houseEdgePct = houseEdgePct,
        totalBetsCount = totalBetsCount,
        totalWagered = totalWagered,
        totalPaidOut = totalPaidOut
    )
}

@Keep
@IgnoreExtraProperties
data class FsCustomAd(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val sponsorName: String = "",
    val rewardPts: Long = 15L,
    val durationSec: Int = 5,
    val ownerRevenueInr: Double = 0.50,
    val active: Boolean = true,
    val totalViews: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toUiEntity(localId: Long): CustomAdEntity = CustomAdEntity(
        adId = localId,
        title = title,
        description = description,
        sponsorName = sponsorName,
        rewardPts = rewardPts,
        durationSec = durationSec,
        ownerRevenueInr = ownerRevenueInr,
        isActive = active,
        totalViews = totalViews,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

object FirestoreIdCodec {
    fun toStableLong(docId: String): Long {
        var h = 1125899906842597L
        for (c in docId) {
            h = 31L * h + c.code
        }
        val positive = abs(h and Long.MAX_VALUE)
        return if (positive == 0L) 1L else positive
    }
}
