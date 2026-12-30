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
}
