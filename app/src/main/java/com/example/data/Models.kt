package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TournamentStatus(val label: String) {
    UPCOMING("Upcoming"),
    REGISTRATION_OPEN("Registration Open"),
    ALMOST_FULL("Almost Full"),
    FULL("Full"),
    LIVE("Ongoing"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String): TournamentStatus =
            entries.firstOrNull { it.name == raw } ?: UPCOMING
    }
}

enum class TeamSizeType(val label: String, val maxTeammates: Int) {
    SOLO("Solo", 0),
    DUO("Duo", 1),
    SQUAD("Squad", 3);

    companion object {
        fun fromRaw(raw: String): TeamSizeType =
            entries.firstOrNull { it.name == raw } ?: SOLO
    }
}

enum class CurrencyType(val label: String) {
    DIAMONDS("Diamonds"),
    NOVA_COIN("F Coin");

    companion object {
        fun fromRaw(raw: String): CurrencyType =
            entries.firstOrNull { it.name == raw } ?: DIAMONDS
    }
}

enum class TicketStatus(val label: String) {
    OPEN("Open"),
    IN_REVIEW("In Review"),
    WAITING_FOR_USER("Waiting for User"),
    RESOLVED("Resolved"),
    CLOSED("Closed");

    companion object {
        fun fromRaw(raw: String): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val freeFireUid: String = "",
    val freeFireIgn: String = "",
    val avatarUri: String = "",
    val playerIdCode: String = "",
    val referralCode: String = "",
    val referredBy: String = "",
    val accountStatus: String = "active",
    val lastWarningMessage: String = "",
    val warningCount: Long = 0L,
    val vipActive: Boolean = false,
    val vipExpiryMillis: Long = 0L,
    val vipDiscountPercent: Long = 0L,
    val novaCoins: Long = 0L,
    val diamonds: Long = 0L,
    val winningBalance: Long = 0L,
    val totalWins: Long = 0L,
    val totalKills: Long = 0L,
    val totalWinnings: Long = 0L,
    val totalPoints: Long = 0L,
    val dailyStreak: Long = 0L,
    val lastDailyClaimDay: Long = 0L,
    val lastCouponId: String = "",
    val latestWinnerTitle: String = "",
    val winnerTitles: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasValidVip(nowMillis: Long = System.currentTimeMillis()): Boolean =
        vipActive && (vipExpiryMillis == 0L || vipExpiryMillis > nowMillis)
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val avatarUri: String = "",
    val vipActive: Boolean = false,
    val fCoins: Long = 0L,
    val totalWinnings: Long = 0L,
    val totalWins: Long = 0L,
    val totalKills: Long = 0L,
    val totalPoints: Long = 0L,
    val period: String = "ALL_TIME",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val title: String = "",
    val gameName: String = "Free Fire",
    val gameMode: String = "Battle Royale",
    val mapName: String = "Bermuda",
    val teamSizeType: String = "SOLO",
    val entryCurrency: String = "DIAMONDS",
    val entryFee: Long = 0L,
    val prizePool: Long = 0L,
    val perKillReward: Long = 0L,
    val maxPlayers: Long = 48L,
    val joinedPlayers: Long = 0L,
    val matchDate: String = "",
    val matchTime: String = "",
    val matchTimestampMillis: Long = 0L,
    val status: String = "REGISTRATION_OPEN",
    val rules: String = "",
    val vipOnly: Boolean = false,
    val vipDiscountPercent: Long = 20L,
    val thumbnailKey: String = "bermuda",
    val winnerUserId: String = "",
    val winnerIgn: String = "",
    val winnerTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val remainingSlots: Long get() = (maxPlayers - joinedPlayers).coerceAtLeast(0L)
    val statusEnum: TournamentStatus get() = TournamentStatus.fromRaw(status)
    val teamTypeEnum: TeamSizeType get() = TeamSizeType.fromRaw(teamSizeType)
    val currencyEnum: CurrencyType get() = CurrencyType.fromRaw(entryCurrency)
}

@Keep
@IgnoreExtraProperties
data class TournamentParticipant(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tournamentId: String = "",
    val freeFireUid: String = "",
    val freeFireIgn: String = "",
    val teamName: String = "",
    val teammates: List<String> = emptyList(),
    val feePaid: Long = 0L,
    val currencyUsed: String = "DIAMONDS",
    val status: String = "REGISTERED",
    val removalReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomSecret(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val openingTime: String = "",
    val startTime: String = "",
    val instructions: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DiamondRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val paymentMethod: String = "JazzCash",
    val jazzCashNumberUsed: String = "",
    val accountHolderNameUsed: String = "",
    val amountDiamonds: Long = 0L,
    val amountPkr: Long = 0L,
    val transactionRef: String = "",
    val proofNote: String = "",
    val proofImageUri: String = "",
    val status: String = "PENDING",
    val rejectionReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val amount: Long = 0L,
    val sourceCurrency: String = "WINNINGS",
    val paymentMethod: String = "JazzCash",
    val accountHolderName: String = "",
    val accountNumber: String = "",
    val accountDetails: String = "",
    val status: String = "PENDING",
    val paymentReference: String = "",
    val rejectionReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txCode: String = "",
    val txType: String = "",
    val currency: String = "NOVA_COIN",
    val amount: Long = 0L,
    val previousBalance: Long = 0L,
    val newBalance: Long = 0L,
    val status: String = "COMPLETED",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinLedgerEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entryType: String = "",
    val delta: Long = 0L,
    val balanceAfter: Long = 0L,
    val description: String = "",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val rewardType: String = "NOVA_COIN",
    val rewardAmount: Long = 0L,
    val vipDays: Long = 0L,
    val expiryMillis: Long = 0L,
    val usageLimit: Long = 100L,
    val usedCount: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CouponRedemption(
    @DocumentId val id: String = "",
    val userId: String = "",
    val couponId: String = "",
    val couponCode: String = "",
    val rewardType: String = "",
    val rewardAmount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val referrerUid: String = "",
    val referralCodeUsed: String = "",
    val bonusAwarded: Long = 0L,
    val referrerCredited: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchResult(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val userId: String = "",
    val freeFireIgn: String = "",
    val placement: Long = 1L,
    val kills: Long = 0L,
    val pointsEarned: Long = 0L,
    val winningAmount: Long = 0L,
    val published: Boolean = false,
    val payoutCredited: Boolean = false,
    val resultNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "SYSTEM",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val username: String = "",
    val ticketCode: String = "",
    val category: String = "Other issues",
    val title: String = "",
    val description: String = "",
    val screenshotUri: String = "",
    val relatedTournamentId: String = "",
    val relatedTransactionId: String = "",
    val status: String = "OPEN",
    val internalAdminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportMessage(
    @DocumentId val id: String = "",
    val ticketId: String = "",
    val ticketOwnerId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "USER",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EventItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val bannerKey: String = "arena",
    val startDate: String = "",
    val endDate: String = "",
    val instructions: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NewsItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "Update",
    val important: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Advertisement(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val destinationUrl: String = "",
    val bannerKey: String = "arena",
    val displayOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentSettings(
    @DocumentId val id: String = "default",
    val jazzCashNumber: String = "03703540363",
    val jazzCashAccountName: String = "SK Tournaments Official",
    val jazzCashEnabled: Boolean = true,
    val paymentInstructions: String = "Transfer the exact PKR amount to the active JazzCash account, copy your Transaction ID (TID), and attach payment proof. Deposits are verified manually by an admin.",
    val supportedDepositMethods: List<String> = listOf("JazzCash"),
    val supportedWithdrawalMethods: List<String> = listOf("JazzCash", "EasyPaisa", "Bank Transfer"),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "default",
    val appName: String = "SK TOURNAMENTS",
    val supportEmail: String = "maazwali35@gmail.com",
    val referralBonus: Long = 5L,
    val vipDiscountPercent: Long = 20L,
    val dailyRewards: List<Long> = listOf(10L, 15L, 20L, 30L, 40L, 50L, 100L),
    val maintenanceMode: Boolean = false,
    val announcementBanner: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val reason: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
