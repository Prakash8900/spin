package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["username"], unique = true),
        Index(value = ["referral_code"], unique = true)
    ]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "user_id")
    val userId: Long = 0,
    val username: String,
    @ColumnInfo(name = "password_hash")
    val passwordHash: String,
    @ColumnInfo(name = "referral_code")
    val referralCode: String,
    @ColumnInfo(name = "referred_by")
    val referredBy: String? = null,
    val points: Long = 0,
    @ColumnInfo(name = "spins_total")
    val spinsTotal: Int = 5,
    @ColumnInfo(name = "spins_left")
    val spinsLeft: Int = 5,
    @ColumnInfo(name = "last_spin_time")
    val lastSpinTime: Long? = null,
    @ColumnInfo(name = "slots_tokens")
    val slotsTokens: Int = 10,
    @ColumnInfo(name = "scratch_cards_left")
    val scratchCardsLeft: Int = 3,
    @ColumnInfo(name = "last_scratch_time")
    val lastScratchTime: Long? = null,
    @ColumnInfo(name = "last_daily_bonus_claimed")
    val lastDailyBonusClaimed: String? = null, // yyyy-MM-dd
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "activity_log",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["user_id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["user_id"])]
)
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "log_id")
    val logId: Long = 0,
    @ColumnInfo(name = "user_id")
    val userId: Long,
    @ColumnInfo(name = "activity_type")
    val activityType: String,
    val description: String,
    @ColumnInfo(name = "points_change")
    val pointsChange: Long = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "withdrawals",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["user_id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["user_id"])]
)
data class WithdrawalEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "withdrawal_id")
    val withdrawalId: Long = 0,
    @ColumnInfo(name = "user_id")
    val userId: Long,
    @ColumnInfo(name = "amount_points")
    val amountPoints: Long,
    val method: String,
    val details: String,
    val status: String = WithdrawalStatus.PENDING,
    @ColumnInfo(name = "request_timestamp")
    val requestTimestamp: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "processed_timestamp")
    val processedTimestamp: Long? = null,
    @ColumnInfo(name = "admin_notes")
    val adminNotes: String? = null
)

data class WithdrawalWithUser(
    @ColumnInfo(name = "withdrawal_id") val withdrawalId: Long,
    @ColumnInfo(name = "user_id") val userId: Long,
    val username: String,
    @ColumnInfo(name = "amount_points") val amountPoints: Long,
    val method: String,
    val details: String,
    val status: String,
    @ColumnInfo(name = "request_timestamp") val requestTimestamp: Long,
    @ColumnInfo(name = "processed_timestamp") val processedTimestamp: Long?,
    @ColumnInfo(name = "admin_notes") val adminNotes: String?
)

@Entity(
    tableName = "support_tickets",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["user_id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["user_id"])]
)
data class SupportTicketEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "ticket_id")
    val ticketId: Long = 0,
    @ColumnInfo(name = "user_id")
    val userId: Long,
    val subject: String,
    val message: String,
    val status: String = TicketStatus.OPEN,
    @ColumnInfo(name = "admin_reply")
    val adminReply: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

data class SupportTicketWithUser(
    @ColumnInfo(name = "ticket_id") val ticketId: Long,
    @ColumnInfo(name = "user_id") val userId: Long,
    val username: String,
    val subject: String,
    val message: String,
    val status: String,
    @ColumnInfo(name = "admin_reply") val adminReply: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey
    @ColumnInfo(name = "config_key")
    val key: String,
    @ColumnInfo(name = "config_value")
    val value: String
)

object WithdrawalStatus {
    const val PENDING = "pending"
    const val APPROVED = "approved"
    const val REJECTED = "rejected"
}

object TicketStatus {
    const val OPEN = "open"
    const val RESOLVED = "resolved"
}

object ActivityType {
    const val SPIN_WIN = "spin_win"
    const val SLOT_WIN = "slot_win"
    const val SLOT_LOSS = "slot_loss"
    const val SCRATCH_WIN = "scratch_win"
    const val SCRATCH_LOSS = "scratch_loss"
    const val BONUS_CLAIM = "bonus_claim"
    const val REFERRAL = "referral"
    const val WITHDRAWAL_REQUEST = "withdrawal_request"
    const val WITHDRAWAL_APPROVED = "withdrawal_approved"
    const val WITHDRAWAL_REJECTED = "withdrawal_rejected"
    const val ADMIN_UPDATE = "admin_update"
    const val CASINO_WIN = "casino_win"
    const val CASINO_LOSS = "casino_loss"
    const val AD_REWARD = "ad_reward"
    const val TOPUP_CREDIT = "topup_credit"
}

@Entity(tableName = "game_configs")
data class GameConfigEntity(
    @PrimaryKey
    @ColumnInfo(name = "game_id")
    val gameId: String, // Matches GameId.name
    val title: String,
    val enabled: Boolean = true,
    @ColumnInfo(name = "min_bet")
    val minBet: Long = 10L,
    @ColumnInfo(name = "max_bet")
    val maxBet: Long = 500L,
    @ColumnInfo(name = "house_edge_pct")
    val houseEdgePct: Double = 12.0, // Transparent sustainable platform margin (0..30%)
    @ColumnInfo(name = "total_bets_count")
    val totalBetsCount: Long = 0L,
    @ColumnInfo(name = "total_wagered")
    val totalWagered: Long = 0L,
    @ColumnInfo(name = "total_paid_out")
    val totalPaidOut: Long = 0L
) {
    val ownerProfitPts: Long get() = totalWagered - totalPaidOut
    val payoutMultiplierScale: Double get() = ((100.0 - houseEdgePct) / 100.0).coerceIn(0.60, 1.0)
}

@Entity(tableName = "economy_settings")
data class EconomySettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    @ColumnInfo(name = "referral_bonus_pts")
    val referralBonusPts: Long = 50L,
    @ColumnInfo(name = "daily_bonus_pts")
    val dailyBonusPts: Long = 25L,
    @ColumnInfo(name = "ad_reward_pts")
    val adRewardPts: Long = 15L,
    @ColumnInfo(name = "ad_owner_revenue_inr")
    val adOwnerRevenueInr: Double = 0.50, // Simulated eCPM per rewarded ad view
    @ColumnInfo(name = "daily_ad_limit")
    val dailyAdLimit: Int = 10,
    @ColumnInfo(name = "total_ad_views")
    val totalAdViews: Long = 0L,
    @ColumnInfo(name = "total_ad_revenue_inr")
    val totalAdRevenueInr: Double = 0.0,
    @ColumnInfo(name = "total_topup_revenue_inr")
    val totalTopUpRevenueInr: Double = 0.0,
    @ColumnInfo(name = "total_game_wagered_pts")
    val totalGameWageredPts: Long = 0L,
    @ColumnInfo(name = "total_game_paid_pts")
    val totalGamePaidPts: Long = 0L,
    @ColumnInfo(name = "admin_upi_id")
    val adminUpiId: String = "spinearn@upi",
    @ColumnInfo(name = "admin_upi_name")
    val adminUpiName: String = "SpinEarn Rewards",
    @ColumnInfo(name = "admin_qr_path")
    val adminQrPath: String? = null,
    @ColumnInfo(name = "payment_note")
    val paymentNote: String = "Pay exact amount via any UPI app and submit the 12-digit UTR number for quick verification."
)

@Entity(
    tableName = "topup_requests",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["user_id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["user_id"])]
)
data class TopUpRequestEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "topup_id")
    val topUpId: Long = 0,
    @ColumnInfo(name = "user_id")
    val userId: Long,
    @ColumnInfo(name = "pack_name")
    val packName: String,
    @ColumnInfo(name = "points_amount")
    val pointsAmount: Long,
    @ColumnInfo(name = "price_inr")
    val priceInr: Double,
    @ColumnInfo(name = "payment_ref")
    val paymentRef: String,
    val status: String = TopUpStatus.PENDING,
    @ColumnInfo(name = "admin_note")
    val adminNote: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "processed_at")
    val processedAt: Long? = null
)

data class TopUpWithUser(
    @ColumnInfo(name = "topup_id") val topUpId: Long,
    @ColumnInfo(name = "user_id") val userId: Long,
    val username: String,
    @ColumnInfo(name = "pack_name") val packName: String,
    @ColumnInfo(name = "points_amount") val pointsAmount: Long,
    @ColumnInfo(name = "price_inr") val priceInr: Double,
    @ColumnInfo(name = "payment_ref") val paymentRef: String,
    val status: String,
    @ColumnInfo(name = "admin_note") val adminNote: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

object TopUpStatus {
    const val PENDING = "pending"
    const val APPROVED = "approved"
    const val REJECTED = "rejected"
}

@Entity(tableName = "custom_ads")
data class CustomAdEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "ad_id")
    val adId: Long = 0,
    val title: String,
    val description: String,
    @ColumnInfo(name = "sponsor_name")
    val sponsorName: String,
    @ColumnInfo(name = "reward_pts")
    val rewardPts: Long = 15L,
    @ColumnInfo(name = "duration_sec")
    val durationSec: Int = 5,
    @ColumnInfo(name = "owner_revenue_inr")
    val ownerRevenueInr: Double = 0.50,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,
    @ColumnInfo(name = "total_views")
    val totalViews: Long = 0L,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
