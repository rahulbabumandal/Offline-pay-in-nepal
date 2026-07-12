package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.OfflineAccountState
import com.example.data.model.OfflineTransaction
import kotlinx.coroutines.flow.Flow

@Dao
interface OfflineDao {

    @Query("SELECT * FROM offline_account_state WHERE id = 1 LIMIT 1")
    fun getAccountStateFlow(): Flow<OfflineAccountState?>

    @Query("SELECT * FROM offline_account_state WHERE id = 1 LIMIT 1")
    suspend fun getAccountState(): OfflineAccountState?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccountState(state: OfflineAccountState)

    @Query("SELECT * FROM offline_transactions ORDER BY timestamp DESC")
    fun getAllTransactionsFlow(): Flow<List<OfflineTransaction>>

    @Query("SELECT * FROM offline_transactions WHERE status = 'PENDING'")
    suspend fun getPendingTransactions(): List<OfflineTransaction>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: OfflineTransaction)

    @Update
    suspend fun updateTransaction(transaction: OfflineTransaction)

    @Query("UPDATE offline_transactions SET status = :status, disputeDetails = :details WHERE id = :id")
    suspend fun updateTransactionStatus(id: String, status: String, details: String?)

    @Query("DELETE FROM offline_transactions")
    suspend fun clearAllTransactions()
}
