package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "offline_account_state")
data class OfflineAccountState(
    @PrimaryKey val id: Int = 1,
    val onlineBalance: Double = 35000.0, // Total mock online balance combined
    val esewaOnlineBalance: Double = 15000.0, // Balance in linked eSewa account
    val bankOnlineBalance: Double = 20000.0, // Balance in linked Mobile Banking account
    val isEsewaLinked: Boolean = true,
    val isBankLinked: Boolean = true,
    val linkedBankName: String = "Global IME Bank",
    val offlineBalanceCapped: Double = 1500.0, // Pre-loaded offline spending budget
    val offlineSpentAmount: Double = 0.0, // Spent locally but not yet reconciled on the server
    val offlineMaxCap: Double = 10000.0 // Capped under 10,000 rupees
) {
    val availableOfflineSpending: Double
        get() = (offlineBalanceCapped - offlineSpentAmount).coerceAtLeast(0.0)

    val remainingOnlineBalance: Double
        get() = (onlineBalance - offlineBalanceCapped).coerceAtLeast(0.0)
}

@Entity(tableName = "offline_transactions")
data class OfflineTransaction(
    @PrimaryKey val id: String,
    val senderId: String,
    val senderName: String,
    val receiverId: String,
    val receiverName: String,
    val amount: Double,
    val timestamp: Long,
    val mode: String, // "Bluetooth", "NFC", "SMS"
    val cryptographicSignature: String, // SHA-256 HMAC representation
    val status: String, // "PENDING", "SYNCED", "DISPUTED"
    val isOutgoing: Boolean,
    val disputeDetails: String? = null
)
