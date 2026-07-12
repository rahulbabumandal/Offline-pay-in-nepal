package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.OfflineAccountState
import com.example.data.model.OfflineTransaction
import com.example.data.repository.OfflineRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OfflineViewModel(private val repository: OfflineRepository) : ViewModel() {

    // Is the device currently simulated as online (with internet) or offline?
    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    // Sync state
    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    // Status notifications
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    // Generated Token from the last offline pay, to copy/share in simulator
    private val _lastGeneratedToken = MutableStateFlow<String?>(null)
    val lastGeneratedToken: StateFlow<String?> = _lastGeneratedToken.asStateFlow()

    // UI flows from Room Database
    val accountState: StateFlow<OfflineAccountState?> = repository.accountStateFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val transactions: StateFlow<List<OfflineTransaction>> = repository.allTransactionsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            repository.initializeStateIfNeeded()
        }
    }

    fun toggleNetworkState() {
        viewModelScope.launch {
            val nextState = !_isOnline.value
            _isOnline.value = nextState
            if (nextState) {
                // Device reconnected, automatically trigger sync and reconciliation
                syncLedger()
            }
        }
    }

    fun loadOfflineBalance(amount: Double, source: String) {
        if (!_isOnline.value) {
            _errorMessage.value = "You must be online to load offline buffer balance to your PayTara wallet"
            return
        }
        viewModelScope.launch {
            repository.loadOfflineBalance(amount, source)
                .onSuccess {
                    _successMessage.value = "Successfully loaded NPR $amount to your Offline spending budget from $source!"
                }
                .onFailure {
                    _errorMessage.value = it.localizedMessage ?: "Failed to load offline balance"
                }
        }
    }

    fun unloadOfflineBalance(amount: Double, destination: String) {
        if (!_isOnline.value) {
            _errorMessage.value = "You must be online to withdraw offline balance from your PayTara wallet"
            return
        }
        viewModelScope.launch {
            repository.unloadOfflineBalance(amount, destination)
                .onSuccess {
                    _successMessage.value = "Successfully returned NPR $amount to your main $destination balance."
                }
                .onFailure {
                    _errorMessage.value = it.localizedMessage ?: "Failed to unload offline balance"
                }
        }
    }

    fun toggleEsewaLink() {
        viewModelScope.launch {
            repository.toggleEsewaLink()
                .onSuccess {
                    _successMessage.value = "eSewa link updated successfully."
                }
                .onFailure {
                    _errorMessage.value = it.localizedMessage ?: "Failed to toggle eSewa link"
                }
        }
    }

    fun toggleBankLink(bankName: String) {
        viewModelScope.launch {
            repository.toggleBankLink(bankName)
                .onSuccess {
                    _successMessage.value = "Mobile Banking link updated successfully ($bankName)."
                }
                .onFailure {
                    _errorMessage.value = it.localizedMessage ?: "Failed to toggle bank link"
                }
        }
    }

    fun makeOfflinePayment(
        recipientId: String,
        recipientName: String,
        amount: Double,
        mode: String
    ) {
        viewModelScope.launch {
            repository.makeOfflinePayment(recipientId, recipientName, amount, mode)
                .onSuccess { transaction ->
                    // Formulate the raw token that can be passed to the receiving device
                    // E.g., "txId,senderId,senderName,receiverId,receiverName,amount,timestamp,mode,sig"
                    val token = StringBuilder()
                        .append(transaction.id).append(",")
                        .append(transaction.senderId).append(",")
                        .append(transaction.senderName).append(",")
                        .append(transaction.receiverId).append(",")
                        .append(transaction.receiverName).append(",")
                        .append(transaction.amount).append(",")
                        .append(transaction.timestamp).append(",")
                        .append(transaction.mode).append(",")
                        .append(transaction.cryptographicSignature)
                        .toString()

                    _lastGeneratedToken.value = token
                    _successMessage.value = "Payment of NPR $amount generated successfully via $mode!"
                }
                .onFailure {
                    _errorMessage.value = it.localizedMessage ?: "Failed to generate offline payment"
                }
        }
    }

    fun receiveOfflinePayment(tokenString: String) {
        viewModelScope.launch {
            repository.receiveOfflinePayment(tokenString)
                .onSuccess { transaction ->
                    _successMessage.value = "Successfully received NPR ${transaction.amount} from ${transaction.senderName}! Status: Pending Sync."
                }
                .onFailure {
                    _errorMessage.value = it.localizedMessage ?: "Token validation failed"
                }
        }
    }

    fun syncLedger() {
        if (!_isOnline.value) {
            _errorMessage.value = "Cannot sync: Device is currently offline"
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            delay(1500) // Visual representation of network sync
            repository.syncPendingTransactions()
                .onSuccess { count ->
                    _isSyncing.value = false
                    if (count > 0) {
                        _successMessage.value = "Successfully synchronized $count offline transaction(s) with eSewa servers. Ledger settled!"
                    } else {
                        _successMessage.value = "Sync complete. All local transactions are fully updated and reconciled."
                    }
                }
                .onFailure {
                    _isSyncing.value = false
                    _errorMessage.value = "Sync failed: ${it.localizedMessage}"
                }
        }
    }

    fun disputeTransaction(txId: String, details: String) {
        viewModelScope.launch {
            repository.disputeTransaction(txId, details)
                .onSuccess {
                    _successMessage.value = "Dispute filed successfully for Transaction ID $txId. Our support team will review the cryptographic logs."
                }
                .onFailure {
                    _errorMessage.value = "Failed to file dispute: ${it.localizedMessage}"
                }
        }
    }

    fun resetMockDatabase() {
        viewModelScope.launch {
            repository.resetMockDatabase()
            _lastGeneratedToken.value = null
            _successMessage.value = "Demo database reset to default credentials."
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    fun clearLastGeneratedToken() {
        _lastGeneratedToken.value = null
    }

    class Factory(private val appDatabase: AppDatabase) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(OfflineViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return OfflineViewModel(OfflineRepository(appDatabase.offlineDao())) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
