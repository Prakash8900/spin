package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SpinEarnDao {

    // --- Users ---
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun findUserByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE user_id = :userId LIMIT 1")
    suspend fun getUserById(userId: Long): UserEntity?

    @Query("SELECT * FROM users WHERE user_id = :userId LIMIT 1")
    fun observeUserById(userId: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE UPPER(referral_code) = UPPER(:code) LIMIT 1")
    suspend fun findUserByReferralCode(code: String): UserEntity?

    @Query("SELECT * FROM users ORDER BY user_id DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT COUNT(*) FROM users")
    fun observeUserCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(points), 0) FROM users")
    fun observeTotalPoints(): Flow<Long>

    @Query(
        "UPDATE users SET points = :newPoints, spins_left = :spinsLeft, slots_tokens = :tokens, scratch_cards_left = :scratchCards, updated_at = :updatedAt WHERE user_id = :userId"
    )
    suspend fun adminUpdateUserBalances(
        userId: Long,
        newPoints: Long,
        spinsLeft: Int,
        tokens: Int,
        scratchCards: Int,
        updatedAt: Long
    )

    // --- Activity Log ---
    @Insert
    suspend fun insertActivity(entry: ActivityLogEntity): Long

    @Query("SELECT * FROM activity_log WHERE user_id = :userId ORDER BY timestamp DESC, log_id DESC")
    fun observeUserActivities(userId: Long): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_log WHERE user_id = :userId ORDER BY timestamp DESC, log_id DESC LIMIT :limit")
    fun observeRecentUserActivities(userId: Long, limit: Int): Flow<List<ActivityLogEntity>>

    // --- Withdrawals ---
    @Insert
    suspend fun insertWithdrawal(withdrawal: WithdrawalEntity): Long

    @Query("SELECT * FROM withdrawals WHERE withdrawal_id = :id LIMIT 1")
    suspend fun getWithdrawalById(id: Long): WithdrawalEntity?

    @Query("SELECT * FROM withdrawals WHERE user_id = :userId ORDER BY request_timestamp DESC, withdrawal_id DESC")
    fun observeUserWithdrawals(userId: Long): Flow<List<WithdrawalEntity>>

    @Query(
        """
        SELECT w.withdrawal_id, w.user_id, u.username, w.amount_points, w.method, w.details,
               w.status, w.request_timestamp, w.processed_timestamp, w.admin_notes
        FROM withdrawals w
        INNER JOIN users u ON w.user_id = u.user_id
        ORDER BY
            CASE WHEN w.status = 'pending' THEN 0 ELSE 1 END,
            w.request_timestamp DESC
        """
    )
    fun observeAllWithdrawalsWithUsers(): Flow<List<WithdrawalWithUser>>

    @Query("SELECT COUNT(*) FROM withdrawals WHERE status = 'pending'")
    fun observePendingWithdrawalCount(): Flow<Int>

    @Query(
        "UPDATE withdrawals SET status = :status, processed_timestamp = :processedAt, admin_notes = :notes WHERE withdrawal_id = :id AND status = 'pending'"
    )
    suspend fun updateWithdrawalStatusIfPending(
        id: Long,
        status: String,
        processedAt: Long,
        notes: String
    ): Int

    // --- Support Tickets ---
    @Insert
    suspend fun insertTicket(ticket: SupportTicketEntity): Long

    @Query("SELECT * FROM support_tickets WHERE user_id = :userId ORDER BY created_at DESC, ticket_id DESC")
    fun observeUserTickets(userId: Long): Flow<List<SupportTicketEntity>>

    @Query(
        """
        SELECT t.ticket_id, t.user_id, u.username, t.subject, t.message, t.status,
               t.admin_reply, t.created_at, t.updated_at
        FROM support_tickets t
        INNER JOIN users u ON t.user_id = u.user_id
        ORDER BY
            CASE WHEN t.status = 'open' THEN 0 ELSE 1 END,
            t.created_at DESC
        """
    )
    fun observeAllTicketsWithUsers(): Flow<List<SupportTicketWithUser>>

    @Query("SELECT COUNT(*) FROM support_tickets WHERE status = 'open'")
    fun observeOpenTicketCount(): Flow<Int>

    @Query(
        "UPDATE support_tickets SET status = :status, admin_reply = :reply, updated_at = :updatedAt WHERE ticket_id = :ticketId"
    )
    suspend fun updateTicketReply(ticketId: Long, status: String, reply: String, updatedAt: Long)

    // --- App Config (Admin Credential & Session) ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putConfig(config: AppConfigEntity)

    @Query("SELECT config_value FROM app_config WHERE config_key = :key LIMIT 1")
    suspend fun getConfig(key: String): String?

    @Query("SELECT config_value FROM app_config WHERE config_key = :key LIMIT 1")
    fun observeConfig(key: String): Flow<String?>

    @Query("DELETE FROM app_config WHERE config_key = :key")
    suspend fun deleteConfig(key: String)

    // --- Referral Queries ---
    @Query("SELECT * FROM users WHERE LOWER(referred_by) = LOWER(:username) ORDER BY created_at DESC")
    fun observeReferredUsers(username: String): Flow<List<UserEntity>>

    @Query("SELECT COALESCE(SUM(points_change), 0) FROM activity_log WHERE user_id = :userId AND activity_type = 'referral'")
    fun observeReferralBonusEarned(userId: Long): Flow<Long>

    @Query("SELECT COUNT(*) FROM activity_log WHERE user_id = :userId AND activity_type = 'ad_reward' AND timestamp >= :sinceMs")
    suspend fun countAdRewardsSince(userId: Long, sinceMs: Long): Int

    @Query("SELECT COUNT(*) FROM activity_log WHERE user_id = :userId AND activity_type = 'ad_reward' AND timestamp >= :sinceMs")
    fun observeAdRewardsSince(userId: Long, sinceMs: Long): Flow<Int>

    // --- Game Configs (Admin Controls for All 18 Games) ---
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGameConfigIgnore(config: GameConfigEntity)

    @Update
    suspend fun updateGameConfig(config: GameConfigEntity)

    @Query("SELECT * FROM game_configs WHERE game_id = :gameId LIMIT 1")
    suspend fun getGameConfig(gameId: String): GameConfigEntity?

    @Query("SELECT * FROM game_configs ORDER BY title ASC")
    fun observeAllGameConfigs(): Flow<List<GameConfigEntity>>

    @Query(
        "UPDATE game_configs SET total_bets_count = total_bets_count + 1, total_wagered = total_wagered + :wager WHERE game_id = :gameId"
    )
    suspend fun recordGameWagerStat(gameId: String, wager: Long)

    @Query(
        "UPDATE game_configs SET total_paid_out = total_paid_out + :payout WHERE game_id = :gameId"
    )
    suspend fun recordGamePayoutStat(gameId: String, payout: Long)

    // --- Economy Settings & Owner Revenue Ledger ---
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEconomySettingsIgnore(settings: EconomySettingsEntity)

    @Update
    suspend fun updateEconomySettings(settings: EconomySettingsEntity)

    @Query("SELECT * FROM economy_settings WHERE id = 1 LIMIT 1")
    suspend fun getEconomySettings(): EconomySettingsEntity?

    @Query("SELECT * FROM economy_settings WHERE id = 1 LIMIT 1")
    fun observeEconomySettings(): Flow<EconomySettingsEntity?>

    @Query(
        "UPDATE economy_settings SET total_game_wagered_pts = total_game_wagered_pts + :wager WHERE id = 1"
    )
    suspend fun addEconomyWager(wager: Long)

    @Query(
        "UPDATE economy_settings SET total_game_paid_pts = total_game_paid_pts + :payout WHERE id = 1"
    )
    suspend fun addEconomyPayout(payout: Long)

    @Query(
        "UPDATE economy_settings SET total_ad_views = total_ad_views + 1, total_ad_revenue_inr = total_ad_revenue_inr + :revInr WHERE id = 1"
    )
    suspend fun addEconomyAdView(revInr: Double)

    @Query(
        "UPDATE economy_settings SET total_topup_revenue_inr = total_topup_revenue_inr + :revInr WHERE id = 1"
    )
    suspend fun addEconomyTopUpRevenue(revInr: Double)

    // --- Top-Up Requests (Point Packs) ---
    @Insert
    suspend fun insertTopUpRequest(request: TopUpRequestEntity): Long

    @Query("SELECT * FROM topup_requests WHERE topup_id = :id LIMIT 1")
    suspend fun getTopUpById(id: Long): TopUpRequestEntity?

    @Query("SELECT * FROM topup_requests WHERE UPPER(payment_ref) = UPPER(:ref) LIMIT 1")
    suspend fun findTopUpByRef(ref: String): TopUpRequestEntity?

    @Query("SELECT * FROM topup_requests WHERE user_id = :userId ORDER BY created_at DESC")
    fun observeUserTopUps(userId: Long): Flow<List<TopUpRequestEntity>>

    @Query(
        """
        SELECT t.topup_id, t.user_id, u.username, t.pack_name, t.points_amount,
               t.price_inr, t.payment_ref, t.status, t.admin_note, t.created_at
        FROM topup_requests t
        INNER JOIN users u ON t.user_id = u.user_id
        ORDER BY CASE WHEN t.status = 'pending' THEN 0 ELSE 1 END, t.created_at DESC
        """
    )
    fun observeAllTopUpsWithUsers(): Flow<List<TopUpWithUser>>

    @Query("SELECT COUNT(*) FROM topup_requests WHERE status = 'pending'")
    fun observePendingTopUpCount(): Flow<Int>

    @Query("UPDATE topup_requests SET status = :status, admin_note = :note, processed_at = :processedAt WHERE topup_id = :id AND status = 'pending'")
    suspend fun updateTopUpStatusIfPending(id: Long, status: String, note: String, processedAt: Long): Int

    // --- Admin Custom Ads ---
    @Insert
    suspend fun insertCustomAd(ad: CustomAdEntity): Long

    @Update
    suspend fun updateCustomAd(ad: CustomAdEntity)

    @Query("DELETE FROM custom_ads WHERE ad_id = :adId")
    suspend fun deleteCustomAdById(adId: Long)

    @Query("SELECT * FROM custom_ads WHERE ad_id = :adId LIMIT 1")
    suspend fun getCustomAdById(adId: Long): CustomAdEntity?

    @Query("SELECT COUNT(*) FROM custom_ads")
    suspend fun countCustomAds(): Int

    @Query("SELECT * FROM custom_ads ORDER BY is_active DESC, created_at DESC")
    fun observeAllCustomAds(): Flow<List<CustomAdEntity>>

    @Query("SELECT * FROM custom_ads WHERE is_active = 1 ORDER BY created_at DESC")
    fun observeActiveCustomAds(): Flow<List<CustomAdEntity>>

    @Query("UPDATE custom_ads SET total_views = total_views + 1 WHERE ad_id = :adId")
    suspend fun incrementCustomAdViews(adId: Long)
}
