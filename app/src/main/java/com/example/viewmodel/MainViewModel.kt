package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class FeedbackBanner(
    val message: String,
    val isError: Boolean = false,
    val id: Long = System.currentTimeMillis()
)

class MainViewModel(
    private val repository: TournamentRepository,
    private val prefsRepository: UserPreferencesRepository,
    val currentUserId: String
) : ViewModel() {

    private val _feedback = MutableStateFlow<FeedbackBanner?>(null)
    val feedback = _feedback.asStateFlow()

    private val _coinCelebration = MutableStateFlow<Long?>(null)
    val coinCelebration = _coinCelebration.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val isBusy = _busy.asStateFlow()

    private fun <T> Flow<T>.toUiStateFlow(tag: String, fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("MainVM:$tag", "Stream error", root)
                emit(UiState.Error(root.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun <T> Flow<T>.safeStateIn(defaultValue: T, tag: String): StateFlow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w("MainVM:$tag", "Stream fallback", firestoreError ?: error)
            emit(defaultValue)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = defaultValue
        )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow("User", "Failed to load profile")

    val tournaments: StateFlow<UiState<List<Tournament>>> =
        repository.observeTournaments().toUiStateFlow("Tournaments", "Failed to load tournaments")

    val leaderboard: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard().toUiStateFlow("Leaderboard", "Failed to load leaderboard")

    val paymentSettings: StateFlow<PaymentSettings> =
        repository.observePaymentSettings().safeStateIn(PaymentSettings(), "PaySettings")

    val appSettings: StateFlow<AppSettings> =
        repository.observeAppSettings().safeStateIn(AppSettings(), "AppSettings")

    val events: StateFlow<List<EventItem>> =
        repository.observeEvents().safeStateIn(emptyList(), "Events")

    val news: StateFlow<List<NewsItem>> =
        repository.observeNews().safeStateIn(emptyList(), "News")

    val advertisements: StateFlow<List<Advertisement>> =
        repository.observeAdvertisements().safeStateIn(emptyList(), "Ads")

    val notifications: StateFlow<List<AppNotification>> =
        repository.observeMyNotifications(currentUserId).safeStateIn(emptyList(), "Notifs")

    val deposits: StateFlow<List<DiamondRequest>> =
        repository.observeMyDeposits(currentUserId).safeStateIn(emptyList(), "Deposits")

    val withdrawals: StateFlow<List<WithdrawalRequest>> =
        repository.observeMyWithdrawals(currentUserId).safeStateIn(emptyList(), "Withdrawals")

    val transactions: StateFlow<List<WalletTransaction>> =
        repository.observeMyTransactions(currentUserId).safeStateIn(emptyList(), "Transactions")

    val coinLedger: StateFlow<List<CoinLedgerEntry>> =
        repository.observeMyCoinLedger(currentUserId).safeStateIn(emptyList(), "CoinLedger")

    val couponRedemptions: StateFlow<List<CouponRedemption>> =
        repository.observeMyCouponRedemptions(currentUserId).safeStateIn(emptyList(), "Coupons")

    val supportTickets: StateFlow<List<SupportTicket>> =
        repository.observeMySupportTickets(currentUserId).safeStateIn(emptyList(), "Tickets")

    val publishedResults: StateFlow<List<MatchResult>> =
        repository.observePublishedMatchResults().safeStateIn(emptyList(), "Results")

    val localPrefs: StateFlow<LocalAppPreferences> =
        prefsRepository.preferencesFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = LocalAppPreferences()
        )

    fun observeParticipation(tournamentId: String): Flow<TournamentParticipant?> =
        repository.observeMyParticipation(tournamentId, currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(null)
            }

    fun observeRoomCredentials(tournamentId: String): Flow<RoomSecret?> =
        repository.observeRoomCredentials(tournamentId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(null)
            }

    fun observeTicketMessages(ticketId: String, ownerId: String): Flow<List<SupportMessage>> =
        repository.observeTicketMessages(ticketId, ownerId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun bootstrapProfile(firebaseUser: FirebaseUser) {
        viewModelScope.launch {
            repository.ensureUserProfileExists(firebaseUser)
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun dismissCoinCelebration() {
        _coinCelebration.value = null
    }

    fun updateProfile(
        username: String,
        fullName: String,
        phone: String,
        freeFireUid: String,
        freeFireIgn: String,
        avatarUri: String
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.updateProfile(username, fullName, phone, freeFireUid, freeFireIgn, avatarUri)
            _busy.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner("Profile synchronized with Arena HQ")
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Update failed", isError = true)
            }
        }
    }

    fun joinTournament(
        tournamentId: String,
        freeFireUid: String,
        freeFireIgn: String,
        teamName: String,
        teammates: List<String>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.joinTournament(tournamentId, freeFireUid, freeFireIgn, teamName, teammates)
            _busy.value = false
            res.onSuccess { fee ->
                _feedback.value = FeedbackBanner("Slot Locked! Entry fee $fee processed.")
                onSuccess()
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Failed to join tournament", isError = true)
            }
        }
    }

    fun submitDeposit(
        username: String,
        amountFCoins: Long,
        transactionRef: String,
        proofNote: String,
        proofImageUri: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.submitDiamondDepositRequest(
                username = username,
                paymentSettings = paymentSettings.value,
                amountDiamonds = amountFCoins,
                amountPkr = amountFCoins,
                transactionRef = transactionRef,
                proofNote = proofNote,
                proofImageUri = proofImageUri
            )
            _busy.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner("F Coin deposit request sent to Admin!")
                onSuccess()
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Deposit request failed", isError = true)
            }
        }
    }

    fun deleteDepositRequest(requestId: String) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.deleteDepositRequest(requestId)
            _busy.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner("Deposit history entry deleted.")
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Delete failed", isError = true)
            }
        }
    }

    fun clearAllDeposits() {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.clearAllDeposits()
            _busy.value = false
            res.onSuccess { count ->
                _feedback.value = FeedbackBanner(if (count > 0) "Cleared $count deposit receipt(s)." else "Deposit history is already empty.")
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Clear failed", isError = true)
            }
        }
    }

    fun clearAllWithdrawals() {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.clearAllWithdrawals()
            _busy.value = false
            res.onSuccess { count ->
                _feedback.value = FeedbackBanner(if (count > 0) "Cleared $count withdrawal record(s)." else "Withdrawal history is already empty.")
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Clear failed", isError = true)
            }
        }
    }

    fun clearAllWalletHistory() {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.clearAllWalletHistory()
            _busy.value = false
            res.onSuccess { count ->
                _feedback.value = FeedbackBanner(if (count > 0) "Cleared $count wallet history item(s)." else "Wallet history is already empty.")
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Clear failed", isError = true)
            }
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.clearAllNotifications()
            _busy.value = false
            res.onSuccess { count ->
                _feedback.value = FeedbackBanner(if (count > 0) "Cleared $count notification(s)." else "Notifications already empty.")
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Clear failed", isError = true)
            }
        }
    }

    fun requestWithdrawal(
        amount: Long,
        method: String,
        holderName: String,
        accountNumber: String,
        details: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.requestWithdrawal(amount, method, holderName, accountNumber, details, "NOVA_COIN")
            _busy.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner("F Coin withdrawal request submitted for admin payout.")
                onSuccess()
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Withdrawal failed", isError = true)
            }
        }
    }

    fun redeemCoupon(code: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.redeemCoupon(code)
            _busy.value = false
            res.onSuccess { coupon ->
                _coinCelebration.value = coupon.rewardAmount
                _feedback.value = FeedbackBanner("Coupon ${coupon.code} redeemed! +${coupon.rewardAmount} F Coins")
                onSuccess()
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Coupon invalid", isError = true)
            }
        }
    }

    fun submitSupportTicket(
        user: UserProfile,
        category: String,
        title: String,
        description: String,
        screenshotUri: String,
        relatedTournamentId: String,
        relatedTransactionId: String,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.submitSupportTicket(
                user, category, title, description, screenshotUri, relatedTournamentId, relatedTransactionId
            )
            _busy.value = false
            res.onSuccess { ticketCode ->
                _feedback.value = FeedbackBanner("Ticket $ticketCode submitted to SK Support!")
                onSuccess(ticketCode)
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Ticket submission failed", isError = true)
            }
        }
    }

    fun replySupportTicket(ticket: SupportTicket, senderName: String, message: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val res = repository.replyToSupportTicket(ticket, senderName, message)
            _busy.value = false
            res.onSuccess {
                onSuccess()
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Reply failed", isError = true)
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun setSoundEffects(enabled: Boolean) = viewModelScope.launch { prefsRepository.setSoundEffects(enabled) }
    fun setHaptics(enabled: Boolean) = viewModelScope.launch { prefsRepository.setHaptics(enabled) }
    fun setMatchReminders(enabled: Boolean) = viewModelScope.launch { prefsRepository.setMatchReminders(enabled) }
    fun setPromoAlerts(enabled: Boolean) = viewModelScope.launch { prefsRepository.setPromoAlerts(enabled) }
    fun setLowMotionMode(enabled: Boolean) = viewModelScope.launch { prefsRepository.setLowMotionMode(enabled) }
}
