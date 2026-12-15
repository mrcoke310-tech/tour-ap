package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AdminViewModel(
    private val adminRepo: AdminRepository,
    val adminUid: String
) : ViewModel() {

    private val _feedback = MutableStateFlow<FeedbackBanner?>(null)
    val feedback = _feedback.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val isBusy = _busy.asStateFlow()

    private val _lookedUpSummary = MutableStateFlow<PlayerLookupSummary?>(null)
    val lookedUpSummary = _lookedUpSummary.asStateFlow()

    private val _lookupLoading = MutableStateFlow(false)
    val lookupLoading = _lookupLoading.asStateFlow()

    private val _lookupError = MutableStateFlow<String?>(null)
    val lookupError = _lookupError.asStateFlow()

    private fun <T> Flow<T>.adminStateIn(defaultValue: T, tag: String): StateFlow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w("AdminVM:$tag", "Admin stream error", firestoreError ?: error)
            emit(defaultValue)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = defaultValue
        )

    val allUsers: StateFlow<List<UserProfile>> = adminRepo.observeAllUsers().adminStateIn(emptyList(), "Users")
    val allDeposits: StateFlow<List<DiamondRequest>> = adminRepo.observeAllDeposits().adminStateIn(emptyList(), "Deposits")
    val allWithdrawals: StateFlow<List<WithdrawalRequest>> = adminRepo.observeAllWithdrawals().adminStateIn(emptyList(), "Withdrawals")
    val allTickets: StateFlow<List<SupportTicket>> = adminRepo.observeAllTickets().adminStateIn(emptyList(), "Tickets")
    val allCoupons: StateFlow<List<Coupon>> = adminRepo.observeAllCoupons().adminStateIn(emptyList(), "Coupons")
    val allEvents: StateFlow<List<EventItem>> = adminRepo.observeAllEvents().adminStateIn(emptyList(), "Events")
    val allAds: StateFlow<List<Advertisement>> = adminRepo.observeAllAds().adminStateIn(emptyList(), "Ads")
    val allResults: StateFlow<List<MatchResult>> = adminRepo.observeAllMatchResults().adminStateIn(emptyList(), "Results")
    val auditLogs: StateFlow<List<AdminAuditLog>> = adminRepo.observeAuditLogs().adminStateIn(emptyList(), "Audit")

    fun observeParticipants(tournamentId: String): Flow<List<TournamentParticipant>> =
        adminRepo.observeParticipants(tournamentId).catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }

    fun clearFeedback() {
        _feedback.value = null
    }

    private fun runAdminTask(successMsg: String, onDone: () -> Unit = {}, block: suspend () -> Result<Any?>) {
        viewModelScope.launch {
            _busy.value = true
            val res = block()
            _busy.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner(successMsg)
                onDone()
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Admin operation failed", isError = true)
            }
        }
    }

    fun saveTournament(
        existingId: String?,
        title: String,
        gameMode: String,
        mapName: String,
        teamSizeType: String,
        entryFee: Long,
        prizePool: Long,
        perKillReward: Long,
        maxPlayers: Long,
        matchDate: String,
        matchTime: String,
        matchTimestampMillis: Long,
        status: String,
        rules: String,
        thumbnailKey: String,
        roomId: String,
        roomPassword: String,
        roomOpeningTime: String,
        roomInstructions: String,
        onDone: () -> Unit
    ) = runAdminTask("Tournament saved & synced", onDone) {
        adminRepo.saveTournament(
            existingId, title, gameMode, mapName, teamSizeType, entryFee,
            prizePool, perKillReward, maxPlayers, matchDate, matchTime, matchTimestampMillis, status, rules,
            thumbnailKey, roomId, roomPassword, roomOpeningTime, roomInstructions
        )
    }

    fun deleteTournament(id: String, reason: String) =
        runAdminTask("Tournament deleted") { adminRepo.deleteTournament(id, reason) }

    fun removeParticipant(tournament: Tournament, participant: TournamentParticipant, reason: String) =
        runAdminTask("Participant removed & refunded") { adminRepo.removeParticipantAndRefund(tournament, participant, reason) }

    fun reviewDeposit(request: DiamondRequest, approve: Boolean, reason: String = "") =
        runAdminTask(if (approve) "Deposit approved & F Coins credited" else "Deposit rejected") {
            adminRepo.reviewDepositRequest(request, approve, reason)
        }

    fun updateWithdrawal(withdrawal: WithdrawalRequest, newStatus: String, ref: String = "", reason: String = "") =
        runAdminTask("Withdrawal marked $newStatus") {
            adminRepo.updateWithdrawalStatus(withdrawal, newStatus, ref, reason)
        }

    fun adjustUser(
        user: UserProfile,
        coinDelta: Long,
        accountStatus: String,
        reason: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.adjustUserAccount(user, coinDelta, accountStatus, reason)
            _busy.value = false
            res.onSuccess {
                _lookedUpSummary.value = _lookedUpSummary.value?.let { summary ->
                    if (summary.player.userId == user.userId) {
                        summary.copy(
                            player = summary.player.copy(
                                novaCoins = (summary.player.novaCoins + coinDelta).coerceAtLeast(0L),
                                accountStatus = accountStatus
                            )
                        )
                    } else summary
                }
                _feedback.value = FeedbackBanner("Player updated & audit logged")
                onDone()
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Admin operation failed", isError = true)
            }
        }
    }

    fun publishResult(
        tournament: Tournament,
        participant: TournamentParticipant,
        placement: Long,
        kills: Long,
        pointsEarned: Long,
        winningAmount: Long,
        note: String,
        onDone: () -> Unit
    ) = runAdminTask("Result published & F Coins credited", onDone) {
        adminRepo.publishMatchResultAndPayout(tournament, participant, placement, kills, pointsEarned, winningAmount, note)
    }

    fun decideWinner(
        tournament: Tournament,
        participant: TournamentParticipant,
        winnerTitle: String,
        prizeAmount: Long,
        kills: Long,
        pointsEarned: Long,
        note: String,
        onDone: () -> Unit
    ) = runAdminTask("Winner crowned & F Coins credited!", onDone) {
        adminRepo.decideTournamentWinner(tournament, participant, winnerTitle, prizeAmount, kills, pointsEarned, note)
    }

    fun saveCoupon(code: String, rewardAmount: Long, usageLimit: Long, onDone: () -> Unit) =
        runAdminTask("Coupon $code created", onDone) {
            adminRepo.saveCoupon(code, rewardAmount, usageLimit, true)
        }

    fun toggleCoupon(coupon: Coupon) =
        runAdminTask("Coupon updated") { adminRepo.toggleCouponActive(coupon) }

    fun deleteCoupon(id: String) =
        runAdminTask("Coupon deleted") { adminRepo.deleteCoupon(id) }

    fun saveEvent(title: String, desc: String, start: String, end: String, instructions: String, onDone: () -> Unit) =
        runAdminTask("Event published", onDone) { adminRepo.saveEvent(title, desc, start, end, instructions) }

    fun deleteEvent(id: String) =
        runAdminTask("Event deleted") { adminRepo.deleteEvent(id) }

    fun saveNews(title: String, body: String, category: String, important: Boolean, onDone: () -> Unit) =
        runAdminTask("Announcement published", onDone) { adminRepo.saveNews(title, body, category, important) }

    fun deleteNews(id: String) =
        runAdminTask("Announcement deleted") { adminRepo.deleteNews(id) }

    fun saveAd(title: String, subtitle: String, url: String, order: Long, onDone: () -> Unit) =
        runAdminTask("Advertisement published", onDone) { adminRepo.saveAdvertisement(title, subtitle, url, order) }

    fun deleteAd(id: String) =
        runAdminTask("Advertisement deleted") { adminRepo.deleteAdvertisement(id) }

    fun savePaymentSettings(number: String, holder: String, enabled: Boolean, instructions: String) =
        runAdminTask("JazzCash & Payment Settings updated live!") {
            adminRepo.savePaymentSettings(number, holder, enabled, instructions)
        }

    fun saveAppSettings(appName: String, supportEmail: String, refBonus: Long, maintenance: Boolean, banner: String) =
        runAdminTask("Global App Settings updated!") {
            adminRepo.saveAppSettings(appName, supportEmail, refBonus, maintenance, banner)
        }

    fun replyTicket(ticket: SupportTicket, newStatus: String, reply: String, internalNote: String, onDone: () -> Unit) =
        runAdminTask("Ticket updated & reply sent", onDone) {
            adminRepo.adminReplyAndUpdateTicket(ticket, newStatus, reply, internalNote)
        }

    fun clearAllDeposits() =
        runAdminTask("All deposit receipts cleared") { adminRepo.clearAllDeposits() }

    fun clearAllWithdrawals() =
        runAdminTask("All withdrawal history cleared") { adminRepo.clearAllWithdrawals() }

    fun clearAllMatchResults() =
        runAdminTask("All match results cleared") { adminRepo.clearAllMatchResults() }

    fun clearAllAuditLogs() =
        runAdminTask("All audit logs cleared") { adminRepo.clearAllAuditLogs() }

    fun lookupPlayerById(playerIdCode: String) {
        viewModelScope.launch {
            _lookupLoading.value = true
            _lookupError.value = null
            _lookedUpSummary.value = null
            val res = adminRepo.findPlayerByIdCode(playerIdCode)
            _lookupLoading.value = false
            res.onSuccess { summary ->
                _lookedUpSummary.value = summary
            }.onFailure { err ->
                _lookupError.value = err.localizedMessage ?: "Player not found"
            }
        }
    }

    fun clearLookedUpPlayer() {
        _lookedUpSummary.value = null
        _lookupError.value = null
    }

    fun warnPlayer(user: UserProfile, warningMessage: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.sendWarningToPlayer(user, warningMessage)
            _busy.value = false
            res.onSuccess { updated ->
                _lookedUpSummary.value = _lookedUpSummary.value?.let {
                    if (it.player.userId == updated.userId) it.copy(player = updated) else it
                }
                _feedback.value = FeedbackBanner("Warning sent to ${updated.username}!")
                onDone()
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Failed to send warning", isError = true)
            }
        }
    }

    fun banOrUnbanPlayer(
        user: UserProfile,
        banned: Boolean,
        reason: String,
        isPermanent: Boolean = true,
        durationHours: Long = 0L,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = adminRepo.setBanStatusByAdmin(user, banned, reason, isPermanent, durationHours)
            _busy.value = false
            res.onSuccess { updated ->
                _lookedUpSummary.value = _lookedUpSummary.value?.let {
                    if (it.player.userId == updated.userId) it.copy(player = updated) else it
                }
                _feedback.value = FeedbackBanner(
                    when {
                        !banned -> "${updated.username} has been unbanned."
                        isPermanent -> "${updated.username} permanently banned."
                        else -> "${updated.username} temporarily banned (${durationHours}h)."
                    }
                )
                onDone()
            }.onFailure {
                _feedback.value = FeedbackBanner(it.localizedMessage ?: "Status update failed", isError = true)
            }
        }
    }
}
