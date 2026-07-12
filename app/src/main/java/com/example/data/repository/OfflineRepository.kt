package com.example.data.repository

import com.example.data.database.OfflineDao
import com.example.data.model.OfflineAccountState
import com.example.data.model.OfflineTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.security.MessageDigest
import java.util.UUID

class OfflineRepository(private val offlineDao: OfflineDao) {

    val accountStateFlow: Flow<OfflineAccountState?> = offlineDao.getAccountStateFlow()
    val allTransactionsFlow: Flow<List<OfflineTransaction>> = offlineDao.getAllTransactionsFlow()

    suspend fun initializeStateIfNeeded() {
        val current = offlineDao.getAccountState()
        if (current == null) {
            offlineDao.insertAccountState(OfflineAccountState())
        }
    }

    /**
     * Pre-loads the offline balance (spending buffer) from the online balance (eSewa or Bank).
     * Capped at max NPR 10,000.
     */
    suspend fun loadOfflineBalance(amount: Double, source: String): Result<Unit> {
        if (amount <= 0) {
            return Result.failure(Exception("Amount must be greater than zero"))
        }

        val state = offlineDao.getAccountState() ?: OfflineAccountState()
        val newOfflineCapped = state.offlineBalanceCapped + amount

        if (newOfflineCapped > state.offlineMaxCap) {
            return Result.failure(Exception("Offline balance cannot exceed the maximum cap of NPR ${state.offlineMaxCap} for small payments."))
        }

        if (source == "eSewa") {
            if (!state.isEsewaLinked) {
                return Result.failure(Exception("eSewa is not linked to your PayTara wallet."))
            }
            if (state.esewaOnlineBalance < amount) {
                return Result.failure(Exception("Insufficient online balance in your linked eSewa account (NPR ${state.esewaOnlineBalance})"))
            }
            val updatedState = state.copy(
                esewaOnlineBalance = state.esewaOnlineBalance - amount,
                onlineBalance = (state.onlineBalance - amount).coerceAtLeast(0.0),
                offlineBalanceCapped = newOfflineCapped
            )
            offlineDao.insertAccountState(updatedState)
        } else {
            if (!state.isBankLinked) {
                return Result.failure(Exception("Mobile Banking is not linked to your PayTara wallet."))
            }
            if (state.bankOnlineBalance < amount) {
                return Result.failure(Exception("Insufficient online balance in your linked bank account (NPR ${state.bankOnlineBalance})"))
            }
            val updatedState = state.copy(
                bankOnlineBalance = state.bankOnlineBalance - amount,
                onlineBalance = (state.onlineBalance - amount).coerceAtLeast(0.0),
                offlineBalanceCapped = newOfflineCapped
            )
            offlineDao.insertAccountState(updatedState)
        }

        return Result.success(Unit)
    }

    /**
     * Unloads offline balance (withdraws/refunds offline buffer back into eSewa or Mobile Bank).
     */
    suspend fun unloadOfflineBalance(amount: Double, destination: String): Result<Unit> {
        if (amount <= 0) return Result.failure(Exception("Amount must be greater than zero"))

        val state = offlineDao.getAccountState() ?: return Result.failure(Exception("Account state not found"))

        if (amount > state.availableOfflineSpending) {
            return Result.failure(Exception("Amount exceeds available offline balance"))
        }

        if (state.offlineSpentAmount > 0) {
            return Result.failure(Exception("Cannot unload balance while offline transactions are pending sync"))
        }

        val updatedState = if (destination == "eSewa") {
            if (!state.isEsewaLinked) {
                return Result.failure(Exception("eSewa is not linked."))
            }
            state.copy(
                offlineBalanceCapped = (state.offlineBalanceCapped - amount).coerceAtLeast(0.0),
                esewaOnlineBalance = state.esewaOnlineBalance + amount,
                onlineBalance = state.onlineBalance + amount
            )
        } else {
            if (!state.isBankLinked) {
                return Result.failure(Exception("Mobile banking is not linked."))
            }
            state.copy(
                offlineBalanceCapped = (state.offlineBalanceCapped - amount).coerceAtLeast(0.0),
                bankOnlineBalance = state.bankOnlineBalance + amount,
                onlineBalance = state.onlineBalance + amount
            )
        }
        offlineDao.insertAccountState(updatedState)
        return Result.success(Unit)
    }

    /**
     * Toggles the linked state of eSewa.
     */
    suspend fun toggleEsewaLink(): Result<Unit> {
        val state = offlineDao.getAccountState() ?: return Result.failure(Exception("Account state not found"))
        val updatedState = state.copy(isEsewaLinked = !state.isEsewaLinked)
        offlineDao.insertAccountState(updatedState)
        return Result.success(Unit)
    }

    /**
     * Toggles the linked state of Mobile Banking.
     */
    suspend fun toggleBankLink(bankName: String): Result<Unit> {
        val state = offlineDao.getAccountState() ?: return Result.failure(Exception("Account state not found"))
        val updatedState = state.copy(
            isBankLinked = !state.isBankLinked,
            linkedBankName = bankName
        )
        offlineDao.insertAccountState(updatedState)
        return Result.success(Unit)
    }

    /**
     * Creates an offline payment (outgoing transaction).
     */
    suspend fun makeOfflinePayment(
        recipientId: String,
        recipientName: String,
        amount: Double,
        mode: String, // "Bluetooth", "NFC", "SMS"
        senderId: String = "9841320495", // Custom simulated user eSewa number
        senderName: String = "Rahul Babu Mandal"
    ): Result<OfflineTransaction> {
        if (amount <= 0) {
            return Result.failure(Exception("Payment amount must be greater than zero"))
        }

        val state = offlineDao.getAccountState() ?: return Result.failure(Exception("Account state not found"))

        if (amount > state.availableOfflineSpending) {
            return Result.failure(Exception("Insufficient available offline balance (Limit: NPR ${state.availableOfflineSpending})"))
        }

        val txId = "TXN-${UUID.randomUUID().toString().take(8).uppercase()}"
        val timestamp = System.currentTimeMillis()
        val signature = generateMockSignature(txId, senderId, recipientId, amount, timestamp)

        val transaction = OfflineTransaction(
            id = txId,
            senderId = senderId,
            senderName = senderName,
            receiverId = recipientId,
            receiverName = recipientName,
            amount = amount,
            timestamp = timestamp,
            mode = mode,
            cryptographicSignature = signature,
            status = "PENDING",
            isOutgoing = true
        )

        // Deduct offline spending locally
        val updatedState = state.copy(
            offlineSpentAmount = state.offlineSpentAmount + amount
        )

        offlineDao.insertAccountState(updatedState)
        offlineDao.insertTransaction(transaction)

        return Result.success(transaction)
    }

    /**
     * Receives an offline payment token (incoming transaction).
     */
    suspend fun receiveOfflinePayment(
        tokenString: String // Typically a string representing the transaction data and signature
    ): Result<OfflineTransaction> {
        // Parse simulated token. For simplicity, we support comma-separated or JSON-like format
        // E.g., "txId,senderId,senderName,receiverId,receiverName,amount,timestamp,mode,sig"
        val parts = tokenString.split(",")
        if (parts.size < 9) {
            return Result.failure(Exception("Invalid or corrupted transaction token format"))
        }

        try {
            val txId = parts[0]
            val senderId = parts[1]
            val senderName = parts[2]
            val receiverId = parts[3]
            val receiverName = parts[4]
            val amount = parts[5].toDoubleOrNull() ?: return Result.failure(Exception("Invalid transaction amount in token"))
            val timestamp = parts[6].toLongOrNull() ?: return Result.failure(Exception("Invalid timestamp in token"))
            val mode = parts[7]
            val signatureInToken = parts[8]

            // Verify signature
            val expectedSignature = generateMockSignature(txId, senderId, receiverId, amount, timestamp)
            if (expectedSignature != signatureInToken) {
                return Result.failure(Exception("Security verification failed: Signature mismatch or corrupted token"))
            }

            val transaction = OfflineTransaction(
                id = txId,
                senderId = senderId,
                senderName = senderName,
                receiverId = receiverId,
                receiverName = receiverName,
                amount = amount,
                timestamp = timestamp,
                mode = mode,
                cryptographicSignature = signatureInToken,
                status = "PENDING",
                isOutgoing = false
            )

            offlineDao.insertTransaction(transaction)
            return Result.success(transaction)
        } catch (e: Exception) {
            return Result.failure(Exception("Failed to decode token: ${e.localizedMessage}"))
        }
    }

    /**
     * Performs automatic reconciliation/sync with server once internet is restored.
     */
    suspend fun syncPendingTransactions(): Result<Int> {
        val pending = offlineDao.getPendingTransactions()
        if (pending.isEmpty()) {
            return Result.success(0)
        }

        var state = offlineDao.getAccountState() ?: OfflineAccountState()
        var syncCount = 0

        for (tx in pending) {
            // Simulate API upload & server verification.
            // In a real app, this sends the digital token signature to PayTara's gateway.
            
            if (tx.isOutgoing) {
                // Outgoing transaction: clear/reset the spent offline buffer allocation.
                // Note: The funds were already frozen and deducted from the online balance (eSewa or Bank) at load time.
                val newOfflineCapped = (state.offlineBalanceCapped - tx.amount).coerceAtLeast(0.0)
                val newOfflineSpent = (state.offlineSpentAmount - tx.amount).coerceAtLeast(0.0)

                state = state.copy(
                    offlineBalanceCapped = newOfflineCapped,
                    offlineSpentAmount = newOfflineSpent
                )
            } else {
                // Incoming transaction: credit main online balance and default linked eSewa balance
                val newEsewaBalance = state.esewaOnlineBalance + tx.amount
                val newOnlineBalance = state.onlineBalance + tx.amount
                state = state.copy(
                    esewaOnlineBalance = newEsewaBalance,
                    onlineBalance = newOnlineBalance
                )
            }

            // Mark as synced on the server
            offlineDao.updateTransactionStatus(tx.id, "SYNCED", null)
            syncCount++
        }

        offlineDao.insertAccountState(state)
        return Result.success(syncCount)
    }

    /**
     * Files a dispute for a specific transaction in case of conflicting ledgers.
     */
    suspend fun disputeTransaction(txId: String, details: String): Result<Unit> {
        offlineDao.updateTransactionStatus(txId, "DISPUTED", details)
        return Result.success(Unit)
    }

    /**
     * Resets database state for testing or demonstration.
     */
    suspend fun resetMockDatabase() {
        offlineDao.clearAllTransactions()
        offlineDao.insertAccountState(OfflineAccountState())
    }

    /**
     * Simple cryptographic signature representation.
     */
    fun generateMockSignature(
        txId: String,
        senderId: String,
        receiverId: String,
        amount: Double,
        timestamp: Long
    ): String {
        val data = "$txId|$senderId|$receiverId|$amount|$timestamp|NirbadhPaySecureSalt1029"
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val hash = digest.digest(data.toByteArray(Charsets.UTF_8))
            hash.joinToString("") { "%02x".format(it) }.take(24).uppercase()
        } catch (e: Exception) {
            "SIG-MOCK-SIGNATURE-ERR-102"
        }
    }
}
