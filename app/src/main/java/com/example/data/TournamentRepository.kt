package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class TournamentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.handleStreamErrors(uid: String, path: String, op: OperationType = OperationType.LIST): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    private fun generateRandomReferralCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rnd = java.security.SecureRandom()
        return buildString {
            append("SK")
            repeat(6) { append(chars[rnd.nextInt(chars.length)]) }
        }
    }

    private fun generateRandomPlayerId(): String {
        val rnd = java.security.SecureRandom()
        val num = 1000000 + rnd.nextInt(9000000)
        return "MZ$num"
    }

    suspend fun ensureUserProfileExists(firebaseUser: FirebaseUser): Result<Unit> {
        val uid = firebaseUser.uid
        val userPath = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val baseName = (firebaseUser.displayName ?: firebaseUser.email?.substringBefore("@") ?: "CyberPlayer")
                    .replace(Regex("[^a-zA-Z0-9_ ]"), "")
                    .trim()
                    .ifBlank { "CyberPlayer" }
                val cleanUsername = baseName.replace(" ", "_").take(24).ifBlank { "Player_${uid.take(5)}" }
                val referralCode = generateRandomReferralCode()
                val playerIdCode = generateRandomPlayerId()

                val batch = db.batch()
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "username" to cleanUsername,
                        "fullName" to baseName.take(60),
                        "email" to (firebaseUser.email ?: ""),
                        "phone" to "",
                        "freeFireUid" to "",
                        "freeFireIgn" to cleanUsername,
                        "avatarUri" to (firebaseUser.photoUrl?.toString() ?: ""),
                        "playerIdCode" to playerIdCode,
                        "referralCode" to referralCode,
                        "referredBy" to "",
                        "accountStatus" to "active",
                        "lastWarningMessage" to "",
                        "warningCount" to 0L,
                        "vipActive" to false,
                        "vipExpiryMillis" to 0L,
                        "vipDiscountPercent" to 0L,
                        "novaCoins" to 0L,
                        "diamonds" to 0L,
                        "winningBalance" to 0L,
                        "totalWins" to 0L,
                        "totalKills" to 0L,
                        "totalWinnings" to 0L,
                        "totalPoints" to 0L,
                        "dailyStreak" to 0L,
                        "lastDailyClaimDay" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("leaderboard_public").document(uid),
                    mapOf(
                        "userId" to uid,
                        "username" to cleanUsername,
                        "avatarUri" to (firebaseUser.photoUrl?.toString() ?: ""),
                        "vipActive" to false,
                        "fCoins" to 0L,
                        "totalWinnings" to 0L,
                        "totalWins" to 0L,
                        "totalKills" to 0L,
                        "totalPoints" to 0L,
                        "period" to "ALL_TIME",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("referral_codes").document(referralCode),
                    mapOf(
                        "code" to referralCode,
                        "ownerUid" to uid,
                        "ownerUsername" to cleanUsername,
                        "used" to false,
                        "usedByUid" to "",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("player_ids").document(playerIdCode),
                    mapOf(
                        "code" to playerIdCode,
                        "userId" to uid,
                        "username" to cleanUsername,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            } else if (snap.getString("playerIdCode").isNullOrBlank()) {
                val playerIdCode = generateRandomPlayerId()
                val uname = snap.getString("username").orEmpty().ifBlank { "Player" }
                val batch = db.batch()
                batch.update(
                    userRef,
                    mapOf(
                        "playerIdCode" to playerIdCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("player_ids").document(playerIdCode),
                    mapOf(
                        "code" to playerIdCode,
                        "userId" to uid,
                        "username" to uname,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, userPath)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val activeUid = requireUserId()
        require(activeUid == uid) { "Profile stream mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, path, OperationType.GET)
        )
    }

    fun observePaymentSettings(): Flow<PaymentSettings> = flow {
        val uid = requireUserId()
        val path = "payment_settings/default"
        emitAll(
            db.collection("payment_settings").document("default")
                .snapshots()
                .map { snap ->
                    snap.toObject(PaymentSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PaymentSettings()
                }
                .handleStreamErrors(uid, path, OperationType.GET)
        )
    }

    fun observeAppSettings(): Flow<AppSettings> = flow {
        val uid = requireUserId()
        val path = "app_settings/default"
        emitAll(
            db.collection("app_settings").document("default")
                .snapshots()
                .map { snap ->
                    snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AppSettings()
                }
                .handleStreamErrors(uid, path, OperationType.GET)
        )
    }

    fun observeTournaments(): Flow<List<Tournament>> = flow {
        val uid = requireUserId()
        val path = "tournaments"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.matchTimestampMillis }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeMyParticipation(tournamentId: String, uid: String): Flow<TournamentParticipant?> = flow {
        val activeUid = requireUserId()
        require(activeUid == uid)
        val path = "tournaments/$tournamentId/participants/$uid"
        emitAll(
            db.collection("tournaments").document(tournamentId)
                .collection("participants").document(uid)
                .snapshots()
                .map { it.toObject(TournamentParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, path, OperationType.GET)
        )
    }

    fun observeRoomCredentials(tournamentId: String): Flow<RoomSecret?> = flow {
        val uid = requireUserId()
        val path = "tournaments/$tournamentId/room_secrets/credentials"
        emitAll(
            db.collection("tournaments").document(tournamentId)
                .collection("room_secrets").document("credentials")
                .snapshots()
                .map { it.toObject(RoomSecret::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, path, OperationType.GET)
        )
    }

    fun observeMyDeposits(uid: String): Flow<List<DiamondRequest>> = flow {
        val activeUid = requireUserId()
        require(activeUid == uid)
        val path = "diamond_requests"
        emitAll(
            db.collection(path).whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DiamondRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeMyWithdrawals(uid: String): Flow<List<WithdrawalRequest>> = flow {
        val activeUid = requireUserId()
        require(activeUid == uid)
        val path = "withdrawals"
        emitAll(
            db.collection(path).whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeMyTransactions(uid: String): Flow<List<WalletTransaction>> = flow {
        val activeUid = requireUserId()
        require(activeUid == uid)
        val path = "transactions"
        emitAll(
            db.collection(path).whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeMyCoinLedger(uid: String): Flow<List<CoinLedgerEntry>> = flow {
        val activeUid = requireUserId()
        require(activeUid == uid)
        val path = "coin_ledger"
        emitAll(
            db.collection(path).whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoinLedgerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeMyCouponRedemptions(uid: String): Flow<List<CouponRedemption>> = flow {
        val activeUid = requireUserId()
        require(activeUid == uid)
        val path = "coupon_redemptions"
        emitAll(
            db.collection(path).whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CouponRedemption::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeMyReferrals(uid: String): Flow<List<ReferralRecord>> = flow {
        val activeUid = requireUserId()
        require(activeUid == uid)
        val path = "referrals"
        emitAll(
            db.collection(path).whereEqualTo("referrerUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard_public"
        emitAll(
            db.collection(path)
                .orderBy("totalPoints", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeEvents(): Flow<List<EventItem>> = flow {
        val uid = requireUserId()
        val path = "events"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(EventItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.active }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeNews(): Flow<List<NewsItem>> = flow {
        val uid = requireUserId()
        val path = "news"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(NewsItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeAdvertisements(): Flow<List<Advertisement>> = flow {
        val uid = requireUserId()
        val path = "advertisements"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Advertisement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.active }
                        .sortedBy { it.displayOrder }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeMyNotifications(uid: String): Flow<List<AppNotification>> = flow {
        val activeUid = requireUserId()
        require(activeUid == uid)
        val path = "notifications"
        emitAll(
            db.collection(path).whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeMySupportTickets(uid: String): Flow<List<SupportTicket>> = flow {
        val activeUid = requireUserId()
        require(activeUid == uid)
        val path = "support_tickets"
        emitAll(
            db.collection(path).whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeTicketMessages(ticketId: String, ticketOwnerId: String): Flow<List<SupportMessage>> = flow {
        val uid = requireUserId()
        val path = "support_tickets/$ticketId/messages"
        emitAll(
            db.collection("support_tickets").document(ticketId)
                .collection("messages")
                .whereEqualTo("ticketOwnerId", ticketOwnerId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observePublishedMatchResults(): Flow<List<MatchResult>> = flow {
        val uid = requireUserId()
        val path = "match_results"
        emitAll(
            db.collection(path).whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.placement }
                }
                .handleStreamErrors(uid, path)
        )
    }

    // --- USER MUTATIONS ---

    suspend fun updateProfile(
        username: String,
        fullName: String,
        phone: String,
        freeFireUid: String,
        freeFireIgn: String,
        avatarUri: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        return try {
            val activeUid = requireUserId()
            val cleanUsername = username.trim()
            val cleanFullName = fullName.trim()
            require(cleanUsername.length in 2..40) { "Username must be 2–40 characters" }
            require(cleanFullName.length in 1..80) { "Full name must be 1–80 characters" }
            require(freeFireUid.trim().length <= 30) { "Free Fire UID too long" }
            require(freeFireIgn.trim().length <= 40) { "In-game name too long" }

            val userRef = db.collection("users").document(activeUid)
            val lbRef = db.collection("leaderboard_public").document(activeUid)
            db.runTransaction { transaction ->
                val userSnap = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("Profile not found")
                transaction.update(
                    userRef,
                    mapOf(
                        "username" to cleanUsername,
                        "fullName" to cleanFullName,
                        "phone" to phone.trim().take(30),
                        "freeFireUid" to freeFireUid.trim().take(30),
                        "freeFireIgn" to freeFireIgn.trim().take(40),
                        "avatarUri" to avatarUri.take(600),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(
                    lbRef,
                    mapOf(
                        "username" to cleanUsername,
                        "avatarUri" to avatarUri.take(600),
                        "fCoins" to userSnap.novaCoins,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun joinTournament(
        tournamentId: String,
        freeFireUid: String,
        freeFireIgn: String,
        teamName: String,
        teammates: List<String>
    ): Result<Long> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        return try {
            val activeUid = requireUserId()
            val cleanFfUid = freeFireUid.trim()
            val cleanFfIgn = freeFireIgn.trim()
            require(cleanFfUid.length in 4..30) { "Enter a valid Free Fire UID (4–30 chars)" }
            require(cleanFfIgn.length in 2..40) { "Enter a valid in-game name (2–40 chars)" }

            val tourRef = db.collection("tournaments").document(tournamentId)
            val partRef = tourRef.collection("participants").document(activeUid)
            val userRef = db.collection("users").document(activeUid)
            val txId = "join_${tournamentId}_${activeUid}_${System.currentTimeMillis()}"
            val txRef = db.collection("transactions").document(txId)
            val notifRef = db.collection("notifications").document("notif_$txId")

            val paidFee = db.runTransaction { transaction ->
                val userSnap = transaction.get(userRef)
                val user = userSnap.toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("User profile not found")
                if (user.accountStatus != "active") {
                    throw IllegalStateException("Your account is currently ${user.accountStatus}")
                }

                val tourSnap = transaction.get(tourRef)
                val tour = tourSnap.toObject(Tournament::class.java)
                    ?: throw IllegalStateException("Tournament no longer exists")
                if (tour.status !in listOf("UPCOMING", "REGISTRATION_OPEN", "ALMOST_FULL")) {
                    throw IllegalStateException("Tournament registration is closed (${tour.statusEnum.label})")
                }
                if (tour.joinedPlayers >= tour.maxPlayers) {
                    throw IllegalStateException("Tournament is already full")
                }
                if (tour.vipOnly && !user.hasValidVip()) {
                    throw IllegalStateException("This tournament is exclusive to active VIP members")
                }

                val existingPart = transaction.get(partRef)
                if (existingPart.exists()) {
                    throw IllegalStateException("You are already registered in this tournament")
                }

                val discountPct = if (user.hasValidVip()) {
                    tour.vipDiscountPercent.coerceAtLeast(user.vipDiscountPercent).coerceIn(0L, 90L)
                } else 0L
                val effectiveFee = ((tour.entryFee * (100L - discountPct)) / 100L).coerceAtLeast(0L)

                val isFCoin = tour.entryCurrency == "NOVA_COIN"
                val prevBal = if (isFCoin) user.novaCoins else user.diamonds
                if (prevBal < effectiveFee) {
                    val unit = if (isFCoin) "F Coins" else "Diamonds"
                    throw IllegalStateException("Insufficient $unit. Need $effectiveFee, have $prevBal")
                }
                val newBal = prevBal - effectiveFee
                val newJoined = tour.joinedPlayers + 1L
                val newStatus = when {
                    newJoined >= tour.maxPlayers -> "FULL"
                    newJoined >= (tour.maxPlayers * 0.8).toLong() -> "ALMOST_FULL"
                    else -> tour.status
                }

                val cleanTeammates = teammates.map { it.trim() }.filter { it.isNotBlank() }.take(6)

                transaction.set(
                    partRef,
                    mapOf(
                        "userId" to activeUid,
                        "tournamentId" to tournamentId,
                        "freeFireUid" to cleanFfUid,
                        "freeFireIgn" to cleanFfIgn,
                        "teamName" to teamName.trim().take(50),
                        "teammates" to cleanTeammates,
                        "feePaid" to effectiveFee,
                        "currencyUsed" to tour.entryCurrency,
                        "status" to "REGISTERED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.update(
                    tourRef,
                    mapOf(
                        "joinedPlayers" to newJoined,
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val balanceUpdate = if (isFCoin) {
                    mapOf("novaCoins" to newBal, "updatedAt" to FieldValue.serverTimestamp())
                } else {
                    mapOf("diamonds" to newBal, "updatedAt" to FieldValue.serverTimestamp())
                }
                transaction.update(userRef, balanceUpdate)

                if (isFCoin) {
                    transaction.update(
                        db.collection("leaderboard_public").document(activeUid),
                        mapOf("fCoins" to newBal, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }

                transaction.set(
                    txRef,
                    mapOf(
                        "userId" to activeUid,
                        "txCode" to "TX-${UUID.randomUUID().toString().take(8).uppercase()}",
                        "txType" to "TOURNAMENT_ENTRY",
                        "currency" to tour.entryCurrency,
                        "amount" to effectiveFee,
                        "previousBalance" to prevBal,
                        "newBalance" to newBal,
                        "status" to "COMPLETED",
                        "description" to "Joined ${tour.title} (${tour.teamTypeEnum.label})".take(300),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                if (isFCoin && effectiveFee > 0L) {
                    val ledgerRef = db.collection("coin_ledger").document("entry_${tournamentId}_$activeUid")
                    transaction.set(
                        ledgerRef,
                        mapOf(
                            "userId" to activeUid,
                            "entryType" to "TOURNAMENT_ENTRY",
                            "delta" to -effectiveFee,
                            "balanceAfter" to newBal,
                            "description" to "Entry fee for ${tour.title}".take(300),
                            "referenceId" to tournamentId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to activeUid,
                        "title" to "Tournament Slot Confirmed",
                        "body" to "You joined ${tour.title}. Check Match Room before ${tour.matchTime} for Room ID & Password.",
                        "category" to "TOURNAMENT",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                effectiveFee
            }.await()

            Result.success(paidFee)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tournaments/$tournamentId/participants/$uid")
            Result.failure(e)
        }
    }

    suspend fun submitDiamondDepositRequest(
        username: String,
        paymentSettings: PaymentSettings,
        amountDiamonds: Long,
        amountPkr: Long,
        transactionRef: String,
        proofNote: String,
        proofImageUri: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        return try {
            val activeUid = requireUserId()
            require(paymentSettings.jazzCashEnabled) { "JazzCash deposits are temporarily disabled by admin" }
            require(amountDiamonds in 10L..1_000_000L) { "Minimum deposit is 10 Diamonds" }
            val cleanRef = transactionRef.trim()
            require(cleanRef.length in 4..80) { "Enter a valid JazzCash Transaction ID (4–80 chars)" }
            val cleanProof = proofImageUri.trim()
            require(cleanProof.length >= 5) { "Payment receipt screenshot upload is mandatory" }

            val docId = "dep_${activeUid}_${System.currentTimeMillis()}"
            db.collection("diamond_requests").document(docId).set(
                mapOf(
                    "userId" to activeUid,
                    "username" to username.ifBlank { "Player" }.take(40),
                    "paymentMethod" to "JazzCash",
                    "jazzCashNumberUsed" to paymentSettings.jazzCashNumber.take(30),
                    "accountHolderNameUsed" to paymentSettings.jazzCashAccountName.take(80),
                    "amountDiamonds" to amountDiamonds,
                    "amountPkr" to amountPkr.coerceAtLeast(0L),
                    "transactionRef" to cleanRef,
                    "proofNote" to proofNote.trim().take(300),
                    "proofImageUri" to cleanProof.take(450_000),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "diamond_requests/$uid")
            Result.failure(e)
        }
    }

    suspend fun deleteDepositRequest(requestId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        return try {
            requireUserId()
            require(requestId.isNotBlank()) { "Invalid deposit record" }
            db.collection("diamond_requests").document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "diamond_requests/$requestId ($uid)")
            Result.failure(e)
        }
    }

    suspend fun requestWithdrawal(
        amount: Long,
        paymentMethod: String,
        accountHolderName: String,
        accountNumber: String,
        accountDetails: String,
        sourceCurrency: String = "NOVA_COIN"
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        return try {
            val activeUid = requireUserId()
            val cleanSource = if (sourceCurrency == "WINNINGS") "WINNINGS" else "NOVA_COIN"
            require(amount in 50L..10_000_000L) { "Minimum withdrawal is 50 PKR" }
            require(accountHolderName.trim().length in 2..80) { "Enter account holder name" }
            require(accountNumber.trim().length in 5..40) { "Enter valid account number" }

            val userRef = db.collection("users").document(activeUid)
            val lbRef = db.collection("leaderboard_public").document(activeUid)
            val reqId = "wd_${activeUid}_${System.currentTimeMillis()}"
            val wdRef = db.collection("withdrawals").document(reqId)
            val txRef = db.collection("transactions").document("tx_$reqId")
            val ledgerRef = db.collection("coin_ledger").document("cl_$reqId")

            db.runTransaction { transaction ->
                val user = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("Profile not found")
                if (user.accountStatus != "active") {
                    throw IllegalStateException("Account is ${user.accountStatus}")
                }
                val isFCoin = cleanSource == "NOVA_COIN"
                val prevBalance = if (isFCoin) user.novaCoins else user.winningBalance
                if (prevBalance < amount) {
                    val label = if (isFCoin) "F Coins" else "Winning Balance"
                    throw IllegalStateException("Insufficient $label ($prevBalance)")
                }
                val newBalance = prevBalance - amount
                if (isFCoin) {
                    transaction.update(
                        userRef,
                        mapOf(
                            "novaCoins" to newBalance,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.update(
                        lbRef,
                        mapOf(
                            "fCoins" to newBalance,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    transaction.update(
                        userRef,
                        mapOf(
                            "winningBalance" to newBalance,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                transaction.set(
                    wdRef,
                    mapOf(
                        "userId" to activeUid,
                        "username" to user.username.ifBlank { "Player" }.take(40),
                        "amount" to amount,
                        "sourceCurrency" to cleanSource,
                        "paymentMethod" to paymentMethod.take(40),
                        "accountHolderName" to accountHolderName.trim().take(80),
                        "accountNumber" to accountNumber.trim().take(40),
                        "accountDetails" to accountDetails.trim().take(300),
                        "status" to "PENDING",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    txRef,
                    mapOf(
                        "userId" to activeUid,
                        "txCode" to "WD-${UUID.randomUUID().toString().take(8).uppercase()}",
                        "txType" to "WITHDRAWAL_REQUEST",
                        "currency" to cleanSource,
                        "amount" to amount,
                        "previousBalance" to prevBalance,
                        "newBalance" to newBalance,
                        "status" to "PENDING",
                        "description" to "Withdrawal $amount PKR (1 F Coin = 1 PKR) via $paymentMethod ($accountNumber)".take(300),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                if (isFCoin) {
                    transaction.set(
                        ledgerRef,
                        mapOf(
                            "userId" to activeUid,
                            "entryType" to "WITHDRAWAL_REQUEST",
                            "delta" to -amount,
                            "balanceAfter" to newBalance,
                            "description" to "Withdrew $amount F Coins ($amount PKR)".take(300),
                            "referenceId" to reqId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "withdrawals/$uid")
            Result.failure(e)
        }
    }

    suspend fun redeemCoupon(rawCode: String): Result<Coupon> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        return try {
            val activeUid = requireUserId()
            val cleanCode = rawCode.trim().uppercase()
            require(cleanCode.length in 3..30) { "Enter a valid coupon code" }

            val matches = db.collection("coupons")
                .whereEqualTo("code", cleanCode)
                .limit(1)
                .get()
                .await()
            val couponDoc = matches.documents.firstOrNull()
                ?: throw IllegalStateException("Coupon code '$cleanCode' not found")
            val couponId = couponDoc.id

            val userRef = db.collection("users").document(activeUid)
            val lbRef = db.collection("leaderboard_public").document(activeUid)
            val couponRef = db.collection("coupons").document(couponId)
            val redemptionRef = db.collection("coupon_redemptions").document("${couponId}_${activeUid}")
            val txId = "cpn_${couponId}_${activeUid}"
            val txRef = db.collection("transactions").document(txId)
            val notifRef = db.collection("notifications").document("notif_$txId")

            val redeemedCoupon = db.runTransaction { transaction ->
                val coupon = transaction.get(couponRef).toObject(Coupon::class.java)
                    ?: throw IllegalStateException("Coupon not found")
                if (!coupon.active) throw IllegalStateException("This coupon is inactive")
                if (coupon.rewardType == "VIP") {
                    throw IllegalStateException("VIP Pass can only be granted directly by Admin")
                }
                if (coupon.expiryMillis > 0L && coupon.expiryMillis < System.currentTimeMillis()) {
                    throw IllegalStateException("This coupon has expired")
                }
                if (coupon.usedCount >= coupon.usageLimit) {
                    throw IllegalStateException("Coupon redemption limit reached")
                }
                if (transaction.get(redemptionRef).exists()) {
                    throw IllegalStateException("You have already redeemed this coupon")
                }
                val user = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("User profile not found")

                var newFCoins = user.novaCoins
                var newDiamonds = user.diamonds
                var txCurrency = "NOVA_COIN"
                var prevBal = user.novaCoins
                var newBal = user.novaCoins

                when (coupon.rewardType) {
                    "DIAMONDS" -> {
                        prevBal = user.diamonds
                        newDiamonds = user.diamonds + coupon.rewardAmount
                        newBal = newDiamonds
                        txCurrency = "DIAMONDS"
                    }
                    else -> {
                        prevBal = user.novaCoins
                        newFCoins = user.novaCoins + coupon.rewardAmount
                        newBal = newFCoins
                        txCurrency = "NOVA_COIN"
                    }
                }

                transaction.update(
                    couponRef,
                    mapOf(
                        "usedCount" to (coupon.usedCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    redemptionRef,
                    mapOf(
                        "userId" to activeUid,
                        "couponId" to couponId,
                        "couponCode" to coupon.code,
                        "rewardType" to coupon.rewardType,
                        "rewardAmount" to coupon.rewardAmount,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(
                    userRef,
                    mapOf(
                        "novaCoins" to newFCoins,
                        "diamonds" to newDiamonds,
                        "lastCouponId" to couponId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (coupon.rewardType != "DIAMONDS") {
                    transaction.update(
                        lbRef,
                        mapOf(
                            "fCoins" to newFCoins,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                transaction.set(
                    txRef,
                    mapOf(
                        "userId" to activeUid,
                        "txCode" to "CPN-${coupon.code}",
                        "txType" to "COUPON_REWARD",
                        "currency" to txCurrency,
                        "amount" to coupon.rewardAmount,
                        "previousBalance" to prevBal,
                        "newBalance" to newBal,
                        "status" to "COMPLETED",
                        "description" to "Redeemed coupon ${coupon.code} (${coupon.rewardType})".take(300),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                if (coupon.rewardType == "NOVA_COIN" || coupon.rewardType == "DISCOUNT") {
                    transaction.set(
                        db.collection("coin_ledger").document("cpn_${couponId}_$activeUid"),
                        mapOf(
                            "userId" to activeUid,
                            "entryType" to "COUPON_REWARD",
                            "delta" to coupon.rewardAmount,
                            "balanceAfter" to newFCoins,
                            "description" to "Coupon ${coupon.code} F Coin reward",
                            "referenceId" to couponId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to activeUid,
                        "title" to "Coupon Redeemed: ${coupon.code}",
                        "body" to "Reward unlocked: ${coupon.rewardAmount} ${if (coupon.rewardType == "DIAMONDS") "Diamonds" else "F Coins"}",
                        "category" to "COUPON",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                coupon
            }.await()

            Result.success(redeemedCoupon)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "coupons/$uid")
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(rawCode: String): Result<Long> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        return try {
            val activeUid = requireUserId()
            val cleanCode = rawCode.trim().uppercase()
            require(cleanCode.length in 4..20) { "Invalid referral code format" }

            val codeRef = db.collection("referral_codes").document(cleanCode)
            val bonus = 5L
            val userRef = db.collection("users").document(activeUid)
            val referralRef = db.collection("referrals").document(activeUid)
            val txRef = db.collection("transactions").document("tx_ref_$activeUid")

            db.runTransaction { transaction ->
                val codeSnap = transaction.get(codeRef)
                if (!codeSnap.exists()) {
                    throw IllegalStateException("Referral code '$cleanCode' does not exist")
                }
                val referrerUid = codeSnap.getString("ownerUid")
                    ?: throw IllegalStateException("Referral code is invalid")
                if (referrerUid == activeUid) {
                    throw IllegalStateException("Self-referral is not allowed")
                }
                if (codeSnap.getBoolean("used") == true) {
                    throw IllegalStateException("This referral code has already been used")
                }

                val user = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("Profile not found")
                if (user.referredBy.isNotBlank() || transaction.get(referralRef).exists()) {
                    throw IllegalStateException("You have already claimed a referral code on this account")
                }

                val newDiamonds = user.diamonds + bonus
                transaction.update(
                    codeRef,
                    mapOf(
                        "used" to true,
                        "usedByUid" to activeUid
                    )
                )
                transaction.set(
                    referralRef,
                    mapOf(
                        "userId" to activeUid,
                        "referrerUid" to referrerUid,
                        "referralCodeUsed" to cleanCode,
                        "bonusAwarded" to bonus,
                        "referrerCredited" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(
                    userRef,
                    mapOf(
                        "referredBy" to cleanCode,
                        "diamonds" to newDiamonds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    txRef,
                    mapOf(
                        "userId" to activeUid,
                        "txCode" to "REF-$cleanCode",
                        "txType" to "REFERRAL_BONUS",
                        "currency" to "DIAMONDS",
                        "amount" to bonus,
                        "previousBalance" to user.diamonds,
                        "newBalance" to newDiamonds,
                        "status" to "COMPLETED",
                        "description" to "Referral bonus (+5 Diamonds) for code $cleanCode",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(bonus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "referrals/$uid")
            Result.failure(e)
        }
    }

    suspend fun claimReferrerReward(referralRecord: ReferralRecord): Result<Long> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        return try {
            val activeUid = requireUserId()
            require(referralRecord.referrerUid == activeUid) { "Not your referral" }
            val referredUid = referralRecord.userId
            val userRef = db.collection("users").document(activeUid)
            val referralRef = db.collection("referrals").document(referredUid)
            val txRef = db.collection("transactions").document("tx_refclaim_$referredUid")

            val bonus = db.runTransaction { transaction ->
                val refSnap = transaction.get(referralRef).toObject(ReferralRecord::class.java)
                    ?: throw IllegalStateException("Referral record missing")
                if (refSnap.referrerCredited) {
                    throw IllegalStateException("Referral reward already claimed")
                }
                val user = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("Profile missing")
                val amount = 5L
                val newDiamonds = user.diamonds + amount

                transaction.update(referralRef, mapOf("referrerCredited" to true))
                transaction.update(
                    userRef,
                    mapOf(
                        "diamonds" to newDiamonds,
                        "lastCouponId" to referredUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    txRef,
                    mapOf(
                        "userId" to activeUid,
                        "txCode" to "REFB-${referredUid.take(6).uppercase()}",
                        "txType" to "REFERRAL_BONUS",
                        "currency" to "DIAMONDS",
                        "amount" to amount,
                        "previousBalance" to user.diamonds,
                        "newBalance" to newDiamonds,
                        "status" to "COMPLETED",
                        "description" to "Referrer bonus (+5 Diamonds) claimed",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                amount
            }.await()
            Result.success(bonus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "referrals/$uid")
            Result.failure(e)
        }
    }

    suspend fun submitSupportTicket(
        user: UserProfile,
        category: String,
        title: String,
        description: String,
        screenshotUri: String,
        relatedTournamentId: String,
        relatedTransactionId: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        return try {
            val activeUid = requireUserId()
            require(title.trim().length in 3..120) { "Title must be 3–120 characters" }
            require(description.trim().length in 5..2000) { "Description must be 5–2000 characters" }

            val ticketId = "tkt_${activeUid.take(8)}_${System.currentTimeMillis()}"
            val ticketCode = "SKT-${(1000..9999).random()}"
            val batch = db.batch()
            val ticketRef = db.collection("support_tickets").document(ticketId)
            batch.set(
                ticketRef,
                mapOf(
                    "userId" to activeUid,
                    "userEmail" to user.email.take(160),
                    "username" to user.username.ifBlank { "Player" }.take(40),
                    "ticketCode" to ticketCode,
                    "category" to category.take(60),
                    "title" to title.trim().take(120),
                    "description" to description.trim().take(2000),
                    "screenshotUri" to screenshotUri.take(600),
                    "relatedTournamentId" to relatedTournamentId.trim().take(128),
                    "relatedTransactionId" to relatedTransactionId.trim().take(128),
                    "status" to "OPEN",
                    "internalAdminNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                ticketRef.collection("messages").document("msg_init_${System.currentTimeMillis()}"),
                mapOf(
                    "ticketId" to ticketId,
                    "ticketOwnerId" to activeUid,
                    "senderId" to activeUid,
                    "senderName" to user.username.ifBlank { "Player" }.take(60),
                    "senderRole" to "USER",
                    "message" to description.trim().take(1500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(ticketCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "support_tickets/$uid")
            Result.failure(e)
        }
    }

    suspend fun replyToSupportTicket(
        ticket: SupportTicket,
        senderName: String,
        message: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        return try {
            val activeUid = requireUserId()
            require(message.trim().isNotBlank()) { "Reply cannot be empty" }
            val ticketRef = db.collection("support_tickets").document(ticket.id)
            val msgRef = ticketRef.collection("messages").document("msg_${System.currentTimeMillis()}")

            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "ticketId" to ticket.id,
                    "ticketOwnerId" to ticket.userId,
                    "senderId" to activeUid,
                    "senderName" to senderName.ifBlank { "Player" }.take(60),
                    "senderRole" to "USER",
                    "message" to message.trim().take(1500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                ticketRef,
                mapOf("updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "support_tickets/${ticket.id}/messages/$uid")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
            Result.failure(e)
        }
    }
}
