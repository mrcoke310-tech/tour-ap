package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireAdminUser(): Pair<String, String> {
        val user = auth.currentUser
            ?: throw IllegalStateException("Not authenticated")
        if (!AuthHelper.isAuthorizedAdmin(user)) {
            throw SecurityException("Unauthorized: Admin access restricted to ${AuthHelper.AUTHORIZED_ADMIN_EMAIL}")
        }
        return user.uid to (user.email ?: AuthHelper.AUTHORIZED_ADMIN_EMAIL)
    }

    private fun <T> Flow<T>.handleAdminStreamErrors(path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && AuthHelper.isAuthorizedAdmin(auth.currentUser)) {
                handleFirestoreError(toLog, OperationType.LIST, path)
            }
            throw error
        }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        requireAdminUser()
        emitAll(
            db.collection("users").snapshots()
                .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleAdminStreamErrors("users")
        )
    }

    fun observeAllDeposits(): Flow<List<DiamondRequest>> = flow {
        requireAdminUser()
        emitAll(
            db.collection("diamond_requests").snapshots()
                .map { snap ->
                    snap.toObjects(DiamondRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleAdminStreamErrors("diamond_requests")
        )
    }

    fun observeAllWithdrawals(): Flow<List<WithdrawalRequest>> = flow {
        requireAdminUser()
        emitAll(
            db.collection("withdrawals").snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleAdminStreamErrors("withdrawals")
        )
    }

    fun observeAllTickets(): Flow<List<SupportTicket>> = flow {
        requireAdminUser()
        emitAll(
            db.collection("support_tickets").snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .handleAdminStreamErrors("support_tickets")
        )
    }

    fun observeAllCoupons(): Flow<List<Coupon>> = flow {
        requireAdminUser()
        emitAll(
            db.collection("coupons").snapshots()
                .map { snap ->
                    snap.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleAdminStreamErrors("coupons")
        )
    }

    fun observeAllEvents(): Flow<List<EventItem>> = flow {
        requireAdminUser()
        emitAll(
            db.collection("events").snapshots()
                .map { snap -> snap.toObjects(EventItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleAdminStreamErrors("events")
        )
    }

    fun observeAllAds(): Flow<List<Advertisement>> = flow {
        requireAdminUser()
        emitAll(
            db.collection("advertisements").snapshots()
                .map { snap ->
                    snap.toObjects(Advertisement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayOrder }
                }
                .handleAdminStreamErrors("advertisements")
        )
    }

    fun observeAllMatchResults(): Flow<List<MatchResult>> = flow {
        requireAdminUser()
        emitAll(
            db.collection("match_results").snapshots()
                .map { snap ->
                    snap.toObjects(MatchResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleAdminStreamErrors("match_results")
        )
    }

    fun observeAuditLogs(): Flow<List<AdminAuditLog>> = flow {
        requireAdminUser()
        emitAll(
            db.collection("admin_audit_logs").snapshots()
                .map { snap ->
                    snap.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleAdminStreamErrors("admin_audit_logs")
        )
    }

    fun observeParticipants(tournamentId: String): Flow<List<TournamentParticipant>> = flow {
        requireAdminUser()
        val path = "tournaments/$tournamentId/participants"
        emitAll(
            db.collection("tournaments").document(tournamentId)
                .collection("participants")
                .snapshots()
                .map { snap -> snap.toObjects(TournamentParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleAdminStreamErrors(path)
        )
    }

    private fun newAuditLogMap(
        adminUid: String,
        adminEmail: String,
        action: String,
        targetType: String,
        targetId: String,
        reason: String,
        details: String = ""
    ) = mapOf(
        "adminUid" to adminUid,
        "adminEmail" to adminEmail,
        "action" to action.take(80),
        "targetType" to targetType.take(60),
                        "targetId" to targetId.take(128),
        "reason" to reason.ifBlank { "Admin action" }.take(500),
        "details" to details.take(1000),
        "createdAt" to FieldValue.serverTimestamp()
    )

    suspend fun saveTournament(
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
        roomInstructions: String
    ): Result<String> {
        return try {
            val (adminUid, adminEmail) = requireAdminUser()
            val id = existingId?.takeIf { it.isNotBlank() } ?: "tour_${System.currentTimeMillis()}"
            val tourRef = db.collection("tournaments").document(id)
            val batch = db.batch()

            val effectiveTimestamp = if (matchTimestampMillis > 0L) matchTimestampMillis else (System.currentTimeMillis() + 3_600_000L)
            val payload = mutableMapOf<String, Any>(
                "title" to title.trim().take(100),
                "gameName" to "Free Fire",
                "gameMode" to gameMode.trim().take(40),
                "mapName" to mapName.trim().take(40),
                "teamSizeType" to teamSizeType,
                "entryCurrency" to "NOVA_COIN",
                "entryFee" to entryFee.coerceAtLeast(0L),
                "prizePool" to prizePool.coerceAtLeast(0L),
                "perKillReward" to perKillReward.coerceAtLeast(0L),
                "maxPlayers" to maxPlayers.coerceIn(2L, 500L),
                "matchDate" to matchDate.trim().take(30),
                "matchTime" to matchTime.trim().take(30),
                "matchTimestampMillis" to effectiveTimestamp,
                "status" to status,
                "rules" to rules.trim().take(4000),
                "vipOnly" to false,
                "vipDiscountPercent" to 0L,
                "thumbnailKey" to thumbnailKey.take(60),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingId.isNullOrBlank()) {
                payload["joinedPlayers"] = 0L
                payload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(tourRef, payload)
            } else {
                batch.update(tourRef, payload)
            }

            if (roomId.isNotBlank() && roomPassword.isNotBlank()) {
                batch.set(
                    tourRef.collection("room_secrets").document("credentials"),
                    mapOf(
                        "roomId" to roomId.trim().take(60),
                        "roomPassword" to roomPassword.trim().take(60),
                        "openingTime" to roomOpeningTime.trim().take(40),
                        "startTime" to matchTime.trim().take(40),
                        "instructions" to roomInstructions.trim().take(1000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                db.collection("admin_audit_logs").document("log_${System.currentTimeMillis()}"),
                newAuditLogMap(
                    adminUid, adminEmail,
                    if (existingId.isNullOrBlank()) "CREATE_TOURNAMENT" else "UPDATE_TOURNAMENT",
                    "tournament", id, "Tournament configuration saved", title
                )
            )
            batch.commit().await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tournaments")
            Result.failure(e)
        }
    }

    suspend fun deleteTournament(tournamentId: String, reason: String): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminUser()
            val batch = db.batch()
            batch.delete(db.collection("tournaments").document(tournamentId))
            batch.set(
                db.collection("admin_audit_logs").document("log_${System.currentTimeMillis()}"),
                newAuditLogMap(adminUid, adminEmail, "DELETE_TOURNAMENT", "tournament", tournamentId, reason)
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "tournaments/$tournamentId")
            Result.failure(e)
        }
    }

    suspend fun removeParticipantAndRefund(
        tournament: Tournament,
        participant: TournamentParticipant,
        reason: String
    ): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminUser()
            require(reason.trim().length >= 2) { "Removal reason is required" }

            val tourRef = db.collection("tournaments").document(tournament.id)
            val partRef = tourRef.collection("participants").document(participant.id)
            val userRef = db.collection("users").document(participant.userId)
            val lbRef = db.collection("leaderboard_public").document(participant.userId)
            val txId = "refund_${tournament.id}_${participant.userId}_${System.currentTimeMillis()}"
            val txRef = db.collection("transactions").document(txId)
            val ledgerRef = db.collection("coin_ledger").document("cl_$txId")
            val notifRef = db.collection("notifications").document("notif_$txId")
            val logRef = db.collection("admin_audit_logs").document("log_$txId")

            db.runTransaction { transaction ->
                val part = transaction.get(partRef).toObject(TournamentParticipant::class.java)
                    ?: throw IllegalStateException("Participant missing")
                if (part.status == "REMOVED") throw IllegalStateException("Already removed")
                val user = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("User missing")
                val tour = transaction.get(tourRef).toObject(Tournament::class.java)
                    ?: throw IllegalStateException("Tournament missing")
                val lbSnap = transaction.get(lbRef)

                val prevBal = user.novaCoins
                val newBal = prevBal + part.feePaid

                transaction.update(
                    partRef,
                    mapOf(
                        "status" to "REMOVED",
                        "removalReason" to reason.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(
                    tourRef,
                    mapOf(
                        "joinedPlayers" to (tour.joinedPlayers - 1L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (part.feePaid > 0L) {
                    transaction.update(userRef, mapOf("novaCoins" to newBal, "updatedAt" to FieldValue.serverTimestamp()))
                    if (lbSnap.exists()) {
                        transaction.update(lbRef, mapOf("fCoins" to newBal, "updatedAt" to FieldValue.serverTimestamp()))
                    }
                    transaction.set(
                        txRef,
                        mapOf(
                            "userId" to participant.userId,
                            "txCode" to "RFD-${UUID.randomUUID().toString().take(7).uppercase()}",
                            "txType" to "REFUND",
                            "currency" to "NOVA_COIN",
                            "amount" to part.feePaid,
                            "previousBalance" to prevBal,
                            "newBalance" to newBal,
                            "status" to "REFUNDED",
                            "description" to "Refund ${part.feePaid} F Coins from ${tournament.title}: $reason".take(300),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        ledgerRef,
                        mapOf(
                            "userId" to participant.userId,
                            "entryType" to "REFUND",
                            "delta" to part.feePaid,
                            "balanceAfter" to newBal,
                            "description" to "Tournament refund: ${tournament.title}".take(300),
                            "referenceId" to tournament.id,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to participant.userId,
                        "title" to "Removed from ${tournament.title}",
                        "body" to "Reason: $reason. Entry F Coins refunded if applicable.",
                        "category" to "TOURNAMENT",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    logRef,
                    newAuditLogMap(adminUid, adminEmail, "REMOVE_PARTICIPANT", "participant", participant.userId, reason, tournament.title)
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tournaments/${tournament.id}/participants/${participant.id}")
            Result.failure(e)
        }
    }

    suspend fun reviewDepositRequest(
        request: DiamondRequest,
        approve: Boolean,
        rejectionReason: String = ""
    ): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminUser()
            if (!approve) require(rejectionReason.trim().length >= 2) { "Rejection reason is required" }

            val reqRef = db.collection("diamond_requests").document(request.id)
            val userRef = db.collection("users").document(request.userId)
            val lbRef = db.collection("leaderboard_public").document(request.userId)
            val txId = "dep_${request.id}"
            val txRef = db.collection("transactions").document(txId)
            val ledgerRef = db.collection("coin_ledger").document("cl_$txId")
            val notifRef = db.collection("notifications").document("notif_$txId")
            val logRef = db.collection("admin_audit_logs").document("log_$txId")

            db.runTransaction { transaction ->
                val latestReq = transaction.get(reqRef).toObject(DiamondRequest::class.java)
                    ?: throw IllegalStateException("Deposit request not found")
                if (latestReq.status != "PENDING") {
                    throw IllegalStateException("Deposit request already ${latestReq.status} (duplicate prevented)")
                }
                val user = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("User not found")
                val lbSnap = transaction.get(lbRef)

                if (approve) {
                    val prevCoins = user.novaCoins
                    val newCoins = prevCoins + latestReq.amountDiamonds
                    transaction.update(
                        reqRef,
                        mapOf(
                            "status" to "APPROVED",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.update(
                        userRef,
                        mapOf(
                            "novaCoins" to newCoins,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (lbSnap.exists()) {
                        transaction.update(
                            lbRef,
                            mapOf(
                                "fCoins" to newCoins,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    transaction.set(
                        txRef,
                        mapOf(
                            "userId" to latestReq.userId,
                            "txCode" to "DEP-${latestReq.transactionRef.take(10).uppercase()}",
                            "txType" to "DIAMOND_DEPOSIT",
                            "currency" to "NOVA_COIN",
                            "amount" to latestReq.amountDiamonds,
                            "previousBalance" to prevCoins,
                            "newBalance" to newCoins,
                            "status" to "COMPLETED",
                            "description" to "JazzCash Deposit Approved (+${latestReq.amountDiamonds} F Coins, TID: ${latestReq.transactionRef})".take(300),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        ledgerRef,
                        mapOf(
                            "userId" to latestReq.userId,
                            "entryType" to "ADMIN_CREDIT",
                            "delta" to latestReq.amountDiamonds,
                            "balanceAfter" to newCoins,
                            "description" to "JazzCash F Coin Deposit (TID: ${latestReq.transactionRef})".take(300),
                            "referenceId" to request.id,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        notifRef,
                        mapOf(
                            "userId" to latestReq.userId,
                            "title" to "F Coins Credited!",
                            "body" to "+${latestReq.amountDiamonds} F Coins added from JazzCash TID ${latestReq.transactionRef}.",
                            "category" to "WALLET",
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        logRef,
                        newAuditLogMap(adminUid, adminEmail, "APPROVE_DEPOSIT", "fcoin_deposit", request.id, "Verified TID ${latestReq.transactionRef}", "${latestReq.amountDiamonds} F Coins")
                    )
                } else {
                    transaction.update(
                        reqRef,
                        mapOf(
                            "status" to "REJECTED",
                            "rejectionReason" to rejectionReason.trim().take(300),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        notifRef,
                        mapOf(
                            "userId" to latestReq.userId,
                            "title" to "Deposit Request Rejected",
                            "body" to "TID ${latestReq.transactionRef} was rejected: ${rejectionReason.trim()}",
                            "category" to "WALLET",
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        logRef,
                        newAuditLogMap(adminUid, adminEmail, "REJECT_DEPOSIT", "fcoin_deposit", request.id, rejectionReason.trim())
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "diamond_requests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun updateWithdrawalStatus(
        withdrawal: WithdrawalRequest,
        newStatus: String,
        paymentReference: String = "",
        rejectionReason: String = ""
    ): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminUser()
            if (newStatus == "REJECTED") require(rejectionReason.trim().length >= 2) { "Rejection reason required" }

            val wdRef = db.collection("withdrawals").document(withdrawal.id)
            val userRef = db.collection("users").document(withdrawal.userId)
            val lbRef = db.collection("leaderboard_public").document(withdrawal.userId)
            val txRef = db.collection("transactions").document("tx_wd_${withdrawal.id}_$newStatus")
            val ledgerRef = db.collection("coin_ledger").document("cl_wd_${withdrawal.id}_$newStatus")
            val notifRef = db.collection("notifications").document("notif_wd_${withdrawal.id}_$newStatus")
            val logRef = db.collection("admin_audit_logs").document("log_wd_${withdrawal.id}_$newStatus")

            db.runTransaction { transaction ->
                val latest = transaction.get(wdRef).toObject(WithdrawalRequest::class.java)
                    ?: throw IllegalStateException("Withdrawal request missing")
                if (latest.status == "PAID" || latest.status == "REJECTED") {
                    throw IllegalStateException("Withdrawal is already finalized (${latest.status})")
                }
                val user = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("User missing")
                val lbSnap = transaction.get(lbRef)

                val updates = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (paymentReference.isNotBlank()) updates["paymentReference"] = paymentReference.trim().take(80)
                if (rejectionReason.isNotBlank()) updates["rejectionReason"] = rejectionReason.trim().take(300)
                transaction.update(wdRef, updates)

                val isLegacyWinning = latest.sourceCurrency == "WINNINGS" && user.novaCoins == 0L && user.winningBalance > 0L
                val curBal = if (isLegacyWinning) user.winningBalance else user.novaCoins

                if (newStatus == "REJECTED") {
                    val restored = curBal + latest.amount
                    if (isLegacyWinning) {
                        transaction.update(
                            userRef,
                            mapOf("winningBalance" to restored, "updatedAt" to FieldValue.serverTimestamp())
                        )
                    } else {
                        transaction.update(
                            userRef,
                            mapOf("novaCoins" to restored, "updatedAt" to FieldValue.serverTimestamp())
                        )
                        if (lbSnap.exists()) {
                            transaction.update(
                                lbRef,
                                mapOf("fCoins" to restored, "updatedAt" to FieldValue.serverTimestamp())
                            )
                        }
                        transaction.set(
                            ledgerRef,
                            mapOf(
                                "userId" to latest.userId,
                                "entryType" to "REFUND",
                                "delta" to latest.amount,
                                "balanceAfter" to restored,
                                "description" to "Withdrawal rejected & refunded: ${rejectionReason.trim()}".take(300),
                                "referenceId" to withdrawal.id,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    transaction.set(
                        txRef,
                        mapOf(
                            "userId" to latest.userId,
                            "txCode" to "WDR-${UUID.randomUUID().toString().take(7).uppercase()}",
                            "txType" to "REFUND",
                            "currency" to "NOVA_COIN",
                            "amount" to latest.amount,
                            "previousBalance" to curBal,
                            "newBalance" to restored,
                            "status" to "REFUNDED",
                            "description" to "Withdrawal rejected & restored (+${latest.amount} F Coins): ${rejectionReason.trim()}".take(300),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else if (newStatus == "PAID") {
                    transaction.set(
                        txRef,
                        mapOf(
                            "userId" to latest.userId,
                            "txCode" to "PAID-${paymentReference.ifBlank { withdrawal.id.take(6) }.uppercase()}",
                            "txType" to "WITHDRAWAL",
                            "currency" to "NOVA_COIN",
                            "amount" to latest.amount,
                            "previousBalance" to curBal,
                            "newBalance" to curBal,
                            "status" to "COMPLETED",
                            "description" to "Withdrawal paid (${latest.amount} F Coins) via ${latest.paymentMethod} Ref: $paymentReference".take(300),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to latest.userId,
                        "title" to "Withdrawal Update: $newStatus",
                        "body" to when (newStatus) {
                            "PAID" -> "Your withdrawal of ${latest.amount} F Coins has been paid. Ref: $paymentReference"
                            "REJECTED" -> "Withdrawal rejected (${rejectionReason.trim()}). ${latest.amount} F Coins restored."
                            else -> "Your withdrawal of ${latest.amount} F Coins is now $newStatus."
                        },
                        "category" to "WALLET",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    logRef,
                    newAuditLogMap(
                        adminUid, adminEmail, "WITHDRAWAL_$newStatus", "withdrawal", withdrawal.id,
                        rejectionReason.ifBlank { paymentReference.ifBlank { "Status updated to $newStatus" } }
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "withdrawals/${withdrawal.id}")
            Result.failure(e)
        }
    }

    suspend fun adjustUserAccount(
        targetUser: UserProfile,
        coinDelta: Long,
        accountStatus: String,
        reason: String
    ): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminUser()
            require(reason.trim().length >= 2) { "Audit reason is mandatory for admin adjustments" }

            val userRef = db.collection("users").document(targetUser.userId)
            val lbRef = db.collection("leaderboard_public").document(targetUser.userId)
            val stamp = System.currentTimeMillis()
            val logRef = db.collection("admin_audit_logs").document("log_adj_${targetUser.userId}_$stamp")

            db.runTransaction { transaction ->
                val latest = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("User not found")
                val lbSnap = transaction.get(lbRef)
                val newCoins = (latest.novaCoins + coinDelta).coerceAtLeast(0L)

                transaction.update(
                    userRef,
                    mapOf(
                        "novaCoins" to newCoins,
                        "accountStatus" to accountStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (lbSnap.exists()) {
                    transaction.update(
                        lbRef,
                        mapOf(
                            "fCoins" to newCoins,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (coinDelta != 0L) {
                    transaction.set(
                        db.collection("coin_ledger").document("adj_nova_${targetUser.userId}_$stamp"),
                        mapOf(
                            "userId" to targetUser.userId,
                            "entryType" to if (coinDelta > 0) "ADMIN_CREDIT" else "ADMIN_DEBIT",
                            "delta" to coinDelta,
                            "balanceAfter" to newCoins,
                            "description" to "Admin adjustment: ${reason.trim()}".take(300),
                            "referenceId" to adminUid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        db.collection("transactions").document("tx_adj_nova_${targetUser.userId}_$stamp"),
                        mapOf(
                            "userId" to targetUser.userId,
                            "txCode" to "ADM-${UUID.randomUUID().toString().take(6).uppercase()}",
                            "txType" to "ADMIN_ADJUSTMENT",
                            "currency" to "NOVA_COIN",
                            "amount" to kotlin.math.abs(coinDelta),
                            "previousBalance" to latest.novaCoins,
                            "newBalance" to newCoins,
                            "status" to "COMPLETED",
                            "description" to "Admin F Coin adjustment: ${reason.trim()}".take(300),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.set(
                    db.collection("notifications").document("notif_adj_${targetUser.userId}_$stamp"),
                    mapOf(
                        "userId" to targetUser.userId,
                        "title" to "Account Updated by Admin",
                        "body" to reason.trim().take(400),
                        "category" to "SYSTEM",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    logRef,
                    newAuditLogMap(
                        adminUid, adminEmail, "USER_ADJUSTMENT", "user", targetUser.userId,
                        reason.trim(), "F Coins:$coinDelta, Status:$accountStatus"
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${targetUser.userId}")
            Result.failure(e)
        }
    }

    suspend fun publishMatchResultAndPayout(
        tournament: Tournament,
        participant: TournamentParticipant,
        placement: Long,
        kills: Long,
        pointsEarned: Long,
        winningAmount: Long,
        note: String
    ): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminUser()
            val resultId = "res_${tournament.id}_${participant.userId}"
            val resultRef = db.collection("match_results").document(resultId)
            val userRef = db.collection("users").document(participant.userId)
            val lbRef = db.collection("leaderboard_public").document(participant.userId)
            val tourRef = db.collection("tournaments").document(tournament.id)
            val txRef = db.collection("transactions").document("tx_win_$resultId")
            val ledgerRef = db.collection("coin_ledger").document("cl_win_$resultId")
            val notifRef = db.collection("notifications").document("notif_win_$resultId")
            val logRef = db.collection("admin_audit_logs").document("log_win_$resultId")

            db.runTransaction { transaction ->
                val existingResult = transaction.get(resultRef).toObject(MatchResult::class.java)
                if (existingResult?.payoutCredited == true) {
                    throw IllegalStateException("Payout already credited for this player in this tournament")
                }
                val user = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("Player account not found")
                val lbSnap = transaction.get(lbRef)

                val safeWin = winningAmount.coerceAtLeast(0L)
                val isWinner = placement == 1L
                val newCoins = user.novaCoins + safeWin
                val newTotalWinnings = user.totalWinnings + safeWin
                val newTotalWins = user.totalWins + if (isWinner) 1L else 0L
                val newTotalKills = user.totalKills + kills.coerceAtLeast(0L)
                val newTotalPoints = user.totalPoints + pointsEarned.coerceAtLeast(0L)

                transaction.set(
                    resultRef,
                    mapOf(
                        "tournamentId" to tournament.id,
                        "tournamentTitle" to tournament.title.take(100),
                        "userId" to participant.userId,
                        "freeFireIgn" to participant.freeFireIgn.ifBlank { user.freeFireIgn }.take(40),
                        "placement" to placement.coerceIn(1L, 500L),
                        "kills" to kills.coerceAtLeast(0L),
                        "pointsEarned" to pointsEarned.coerceAtLeast(0L),
                        "winningAmount" to safeWin,
                        "published" to true,
                        "payoutCredited" to true,
                        "resultNote" to note.trim().take(300),
                        "createdAt" to (existingResult?.createdAt ?: FieldValue.serverTimestamp()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.update(
                    userRef,
                    mapOf(
                        "novaCoins" to newCoins,
                        "totalWinnings" to newTotalWinnings,
                        "totalWins" to newTotalWins,
                        "totalKills" to newTotalKills,
                        "totalPoints" to newTotalPoints,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (lbSnap.exists()) {
                    transaction.update(
                        lbRef,
                        mapOf(
                            "fCoins" to newCoins,
                            "totalWinnings" to newTotalWinnings,
                            "totalWins" to newTotalWins,
                            "totalKills" to newTotalKills,
                            "totalPoints" to newTotalPoints,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                transaction.update(
                    tourRef,
                    mapOf(
                        "status" to "COMPLETED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (safeWin > 0L) {
                    transaction.set(
                        txRef,
                        mapOf(
                            "userId" to participant.userId,
                            "txCode" to "WIN-${tournament.id.take(5).uppercase()}-${placement}",
                            "txType" to "WINNING_REWARD",
                            "currency" to "NOVA_COIN",
                            "amount" to safeWin,
                            "previousBalance" to user.novaCoins,
                            "newBalance" to newCoins,
                            "status" to "COMPLETED",
                            "description" to "Rank #$placement ($kills kills) in ${tournament.title} (+$safeWin F Coins)".take(300),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        ledgerRef,
                        mapOf(
                            "userId" to participant.userId,
                            "entryType" to "TOURNAMENT_PRIZE",
                            "delta" to safeWin,
                            "balanceAfter" to newCoins,
                            "description" to "Rank #$placement prize in ${tournament.title}".take(300),
                            "referenceId" to tournament.id,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to participant.userId,
                        "title" to "Match Results Published!",
                        "body" to "${tournament.title}: Rank #$placement, $kills Kills, +$safeWin F Coins Prize credited!",
                        "category" to "RESULT",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    logRef,
                    newAuditLogMap(
                        adminUid, adminEmail, "PUBLISH_RESULT_PAYOUT", "match_result", resultId,
                        "Rank #$placement payout $safeWin F Coins", "${participant.freeFireIgn} (${kills}K)"
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "match_results/${tournament.id}")
            Result.failure(e)
        }
    }

    suspend fun decideTournamentWinner(
        tournament: Tournament,
        participant: TournamentParticipant,
        winnerTitle: String,
        prizeAmount: Long,
        kills: Long,
        pointsEarned: Long,
        note: String
    ): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminUser()
            val resultId = "res_${tournament.id}_${participant.userId}"
            val resultRef = db.collection("match_results").document(resultId)
            val userRef = db.collection("users").document(participant.userId)
            val lbRef = db.collection("leaderboard_public").document(participant.userId)
            val tourRef = db.collection("tournaments").document(tournament.id)
            val stamp = System.currentTimeMillis()
            val txRef = db.collection("transactions").document("tx_winner_${tournament.id}_$stamp")
            val ledgerRef = db.collection("coin_ledger").document("cl_winner_${tournament.id}_$stamp")
            val notifRef = db.collection("notifications").document("notif_winner_${tournament.id}_$stamp")
            val logRef = db.collection("admin_audit_logs").document("log_winner_${tournament.id}_$stamp")

            db.runTransaction { transaction ->
                val user = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("Winner account not found")
                val lbSnap = transaction.get(lbRef)
                val existingResult = transaction.get(resultRef).toObject(MatchResult::class.java)
                val safePrize = prizeAmount.coerceAtLeast(0L)
                val creditDelta = if (existingResult?.payoutCredited == true) 0L else safePrize

                val newCoins = user.novaCoins + creditDelta
                val newTotalWinnings = user.totalWinnings + creditDelta
                val newTotalWins = user.totalWins + 1L
                val newTotalKills = user.totalKills + kills.coerceAtLeast(0L)
                val newTotalPoints = user.totalPoints + pointsEarned.coerceAtLeast(0L)
                val winnerIgn = participant.freeFireIgn.ifBlank { user.freeFireIgn.ifBlank { user.username } }.take(40)

                transaction.update(
                    tourRef,
                    mapOf(
                        "status" to "COMPLETED",
                        "winnerUserId" to participant.userId,
                        "winnerIgn" to winnerIgn,
                        "winnerTitle" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    resultRef,
                    mapOf(
                        "tournamentId" to tournament.id,
                        "tournamentTitle" to tournament.title.take(100),
                        "userId" to participant.userId,
                        "freeFireIgn" to winnerIgn,
                        "placement" to 1L,
                        "kills" to kills.coerceAtLeast(0L),
                        "pointsEarned" to pointsEarned.coerceAtLeast(0L),
                        "winningAmount" to safePrize,
                        "published" to true,
                        "payoutCredited" to true,
                        "resultNote" to note.trim().ifBlank { "Match Winner" }.take(300),
                        "createdAt" to (existingResult?.createdAt ?: FieldValue.serverTimestamp()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.update(
                    userRef,
                    mapOf(
                        "novaCoins" to newCoins,
                        "totalWinnings" to newTotalWinnings,
                        "totalWins" to newTotalWins,
                        "totalKills" to newTotalKills,
                        "totalPoints" to newTotalPoints,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (lbSnap.exists()) {
                    transaction.update(
                        lbRef,
                        mapOf(
                            "fCoins" to newCoins,
                            "totalWinnings" to newTotalWinnings,
                            "totalWins" to newTotalWins,
                            "totalKills" to newTotalKills,
                            "totalPoints" to newTotalPoints,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (creditDelta > 0L) {
                    transaction.set(
                        txRef,
                        mapOf(
                            "userId" to participant.userId,
                            "txCode" to "WIN-${tournament.id.take(5).uppercase()}",
                            "txType" to "WINNING_REWARD",
                            "currency" to "NOVA_COIN",
                            "amount" to creditDelta,
                            "previousBalance" to user.novaCoins,
                            "newBalance" to newCoins,
                            "status" to "COMPLETED",
                            "description" to "Match Winner — ${tournament.title} (+$creditDelta F Coins)".take(300),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        ledgerRef,
                        mapOf(
                            "userId" to participant.userId,
                            "entryType" to "TOURNAMENT_PRIZE",
                            "delta" to creditDelta,
                            "balanceAfter" to newCoins,
                            "description" to "Winner Prize (${tournament.title})".take(300),
                            "referenceId" to tournament.id,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to participant.userId,
                        "title" to "Match Winner: ${tournament.title}!",
                        "body" to "Congratulations! You won ${tournament.title}" +
                            if (creditDelta > 0L) " (+$creditDelta F Coins credited)." else ".",
                        "category" to "WALLET",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    logRef,
                    newAuditLogMap(
                        adminUid, adminEmail, "DECIDE_WINNER", "tournament", tournament.id,
                        "Confirmed $winnerIgn as winner", "Prize: $creditDelta F Coins"
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "tournaments/${tournament.id}")
            Result.failure(e)
        }
    }

    suspend fun saveCoupon(
        code: String,
        rewardAmount: Long,
        usageLimit: Long,
        active: Boolean
    ): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminUser()
            val cleanCode = code.trim().uppercase()
            require(cleanCode.length in 3..30) { "Coupon code must be 3–30 chars" }
            val id = "cpn_${cleanCode}_${System.currentTimeMillis()}"
            val batch = db.batch()
            batch.set(
                db.collection("coupons").document(id),
                mapOf(
                    "code" to cleanCode,
                    "rewardType" to "NOVA_COIN",
                    "rewardAmount" to rewardAmount.coerceAtLeast(1L),
                    "vipDays" to 0L,
                    "expiryMillis" to 0L,
                    "usageLimit" to usageLimit.coerceAtLeast(1L),
                    "usedCount" to 0L,
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_audit_logs").document("log_$id"),
                newAuditLogMap(adminUid, adminEmail, "CREATE_COUPON", "coupon", id, "Coupon $cleanCode created (+${rewardAmount} F Coins)")
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "coupons")
            Result.failure(e)
        }
    }

    suspend fun toggleCouponActive(coupon: Coupon): Result<Unit> {
        return try {
            requireAdminUser()
            db.collection("coupons").document(coupon.id).update(
                mapOf("active" to !coupon.active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "coupons/${coupon.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteCoupon(couponId: String): Result<Unit> {
        return try {
            requireAdminUser()
            db.collection("coupons").document(couponId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "coupons/$couponId")
            Result.failure(e)
        }
    }

    suspend fun saveEvent(title: String, description: String, startDate: String, endDate: String, instructions: String): Result<Unit> {
        return try {
            requireAdminUser()
            val id = "evt_${System.currentTimeMillis()}"
            db.collection("events").document(id).set(
                mapOf(
                    "title" to title.trim().take(100),
                    "description" to description.trim().take(2000),
                    "bannerKey" to "arena",
                    "startDate" to startDate.trim().take(40),
                    "endDate" to endDate.trim().take(40),
                    "instructions" to instructions.trim().take(1000),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "events")
            Result.failure(e)
        }
    }

    suspend fun deleteEvent(eventId: String): Result<Unit> {
        return try {
            requireAdminUser()
            db.collection("events").document(eventId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "events/$eventId")
            Result.failure(e)
        }
    }

    suspend fun saveNews(title: String, body: String, category: String, important: Boolean): Result<Unit> {
        return try {
            requireAdminUser()
            val id = "news_${System.currentTimeMillis()}"
            db.collection("news").document(id).set(
                mapOf(
                    "title" to title.trim().take(120),
                    "body" to body.trim().take(2500),
                    "category" to category.trim().take(40),
                    "important" to important,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "news")
            Result.failure(e)
        }
    }

    suspend fun deleteNews(newsId: String): Result<Unit> {
        return try {
            requireAdminUser()
            db.collection("news").document(newsId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "news/$newsId")
            Result.failure(e)
        }
    }

    suspend fun saveAdvertisement(title: String, subtitle: String, destinationUrl: String, displayOrder: Long): Result<Unit> {
        return try {
            requireAdminUser()
            val id = "ad_${System.currentTimeMillis()}"
            db.collection("advertisements").document(id).set(
                mapOf(
                    "title" to title.trim().take(100),
                    "subtitle" to subtitle.trim().take(200),
                    "destinationUrl" to destinationUrl.trim().take(500),
                    "bannerKey" to "arena",
                    "displayOrder" to displayOrder.coerceIn(0L, 1000L),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "advertisements")
            Result.failure(e)
        }
    }

    suspend fun deleteAdvertisement(adId: String): Result<Unit> {
        return try {
            requireAdminUser()
            db.collection("advertisements").document(adId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "advertisements/$adId")
            Result.failure(e)
        }
    }

    suspend fun savePaymentSettings(
        jazzCashNumber: String,
        jazzCashAccountName: String,
        jazzCashEnabled: Boolean,
        paymentInstructions: String
    ): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminUser()
            val cleanNum = jazzCashNumber.trim()
            require(cleanNum.length in 7..30) { "Enter a valid JazzCash number" }
            require(jazzCashAccountName.trim().length in 2..80) { "Enter account holder name" }

            val batch = db.batch()
            batch.set(
                db.collection("payment_settings").document("default"),
                mapOf(
                    "jazzCashNumber" to cleanNum,
                    "jazzCashAccountName" to jazzCashAccountName.trim().take(80),
                    "jazzCashEnabled" to jazzCashEnabled,
                    "paymentInstructions" to paymentInstructions.trim().take(1500),
                    "supportedDepositMethods" to listOf("JazzCash"),
                    "supportedWithdrawalMethods" to listOf("JazzCash", "EasyPaisa", "Bank Transfer"),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_audit_logs").document("log_pay_${System.currentTimeMillis()}"),
                newAuditLogMap(adminUid, adminEmail, "UPDATE_PAYMENT_SETTINGS", "payment_settings", "default", "Updated JazzCash to $cleanNum")
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "payment_settings/default")
            Result.failure(e)
        }
    }

    suspend fun saveAppSettings(
        appName: String,
        supportEmail: String,
        referralBonus: Long,
        maintenanceMode: Boolean,
        announcementBanner: String
    ): Result<Unit> {
        return try {
            val (adminUid, adminEmail) = requireAdminUser()
            val batch = db.batch()
            batch.set(
                db.collection("app_settings").document("default"),
                mapOf(
                    "appName" to appName.trim().ifBlank { "SK TOURNAMENTS" }.take(60),
                    "supportEmail" to supportEmail.trim().take(160),
                    "referralBonus" to referralBonus.coerceIn(0L, 500L),
                    "vipDiscountPercent" to 0L,
                    "dailyRewards" to listOf(10L, 15L, 20L, 30L, 40L, 50L, 100L),
                    "maintenanceMode" to maintenanceMode,
                    "announcementBanner" to announcementBanner.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_audit_logs").document("log_app_${System.currentTimeMillis()}"),
                newAuditLogMap(adminUid, adminEmail, "UPDATE_APP_SETTINGS", "app_settings", "default", "Updated global app settings")
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_settings/default")
            Result.failure(e)
        }
    }

    suspend fun adminReplyAndUpdateTicket(
        ticket: SupportTicket,
        newStatus: String,
        replyMessage: String,
        internalNote: String
    ): Result<Unit> {
        return try {
            val (adminUid, _) = requireAdminUser()
            val ticketRef = db.collection("support_tickets").document(ticket.id)
            val batch = db.batch()
            batch.update(
                ticketRef,
                mapOf(
                    "status" to newStatus,
                    "internalAdminNote" to internalNote.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (replyMessage.isNotBlank()) {
                val msgRef = ticketRef.collection("messages").document("msg_adm_${System.currentTimeMillis()}")
                batch.set(
                    msgRef,
                    mapOf(
                        "ticketId" to ticket.id,
                        "ticketOwnerId" to ticket.userId,
                        "senderId" to adminUid,
                        "senderName" to "SK Support Admin",
                        "senderRole" to "ADMIN",
                        "message" to replyMessage.trim().take(1500),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("notifications").document("notif_tkt_${System.currentTimeMillis()}"),
                    mapOf(
                        "userId" to ticket.userId,
                        "title" to "Support Reply (${ticket.ticketCode})",
                        "body" to replyMessage.trim().take(300),
                        "category" to "SUPPORT",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "support_tickets/${ticket.id}")
            Result.failure(e)
        }
    }

    suspend fun findPlayerByIdCode(rawPlayerId: String): Result<PlayerLookupSummary> {
        return try {
            requireAdminUser()
            val cleanId = rawPlayerId.trim().uppercase()
            require(cleanId.length in 4..24) { "Enter a valid Player ID (e.g. MZ6484458)" }

            val mappingSnap = db.collection("player_ids").document(cleanId).get().await()
            val mappedUid = mappingSnap.getString("userId")
            val userProfile = if (!mappedUid.isNullOrBlank()) {
                db.collection("users").document(mappedUid).get().await()
                    .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                db.collection("users").whereEqualTo("playerIdCode", cleanId).limit(1).get().await()
                    .documents.firstOrNull()
                    ?.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            if (userProfile == null) {
                throw IllegalStateException("No registered player found with ID '$cleanId'")
            }

            val uid = userProfile.userId.ifBlank { userProfile.id }
            val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

            val latestWithdrawals = runCatching {
                db.collection("withdrawals").whereEqualTo("userId", uid).get().await()
                    .toObjects(WithdrawalRequest::class.java, est)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .take(3)
            }.getOrDefault(emptyList())

            val allUserTransactions = runCatching {
                db.collection("transactions").whereEqualTo("userId", uid).get().await()
                    .toObjects(WalletTransaction::class.java, est)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }.getOrDefault(emptyList())

            val latestWithdrawalTransactions = allUserTransactions
                .filter { it.txType in setOf("WITHDRAWAL", "WITHDRAWAL_REQUEST") }
                .take(3)

            val latestDepositTransactions = allUserTransactions
                .filter {
                    it.txType == "DIAMOND_DEPOSIT" ||
                        (it.txType == "ADMIN_ADJUSTMENT" && it.newBalance > it.previousBalance)
                }
                .take(3)

            val latestDiamondRequests = runCatching {
                db.collection("diamond_requests").whereEqualTo("userId", uid).get().await()
                    .toObjects(DiamondRequest::class.java, est)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .take(3)
            }.getOrDefault(emptyList())

            Result.success(
                PlayerLookupSummary(
                    player = userProfile.copy(userId = uid),
                    latestWithdrawals = latestWithdrawals,
                    latestWithdrawalTransactions = latestWithdrawalTransactions,
                    latestDepositTransactions = latestDepositTransactions,
                    latestDiamondRequests = latestDiamondRequests
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "player_ids/${rawPlayerId.trim().uppercase()}")
            Result.failure(e)
        }
    }

    suspend fun sendWarningToPlayer(
        targetUser: UserProfile,
        warningMessage: String
    ): Result<UserProfile> {
        return try {
            val (adminUid, adminEmail) = requireAdminUser()
            val cleanMsg = warningMessage.trim()
            require(cleanMsg.length >= 3) { "Enter a warning message (3+ chars)" }

            val userRef = db.collection("users").document(targetUser.userId)
            val stamp = System.currentTimeMillis()
            val updated = db.runTransaction { transaction ->
                val latest = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("Player account not found")
                val newCount = latest.warningCount + 1L
                transaction.update(
                    userRef,
                    mapOf(
                        "lastWarningMessage" to cleanMsg.take(400),
                        "warningCount" to newCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    db.collection("notifications").document("notif_warn_${targetUser.userId}_$stamp"),
                    mapOf(
                        "userId" to targetUser.userId,
                        "title" to "Official Admin Warning (#$newCount)",
                        "body" to cleanMsg.take(400),
                        "category" to "WARNING",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    db.collection("admin_audit_logs").document("log_warn_${targetUser.userId}_$stamp"),
                    newAuditLogMap(
                        adminUid, adminEmail, "WARN_PLAYER", "user", targetUser.userId,
                        cleanMsg, "PlayerID:${latest.playerIdCode}, TotalWarnings:$newCount"
                    )
                )
                latest.copy(lastWarningMessage = cleanMsg.take(400), warningCount = newCount)
            }.await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${targetUser.userId}")
            Result.failure(e)
        }
    }

    suspend fun setBanStatusByAdmin(
        targetUser: UserProfile,
        banned: Boolean,
        reason: String,
        isPermanent: Boolean = true,
        durationHours: Long = 0L
    ): Result<UserProfile> {
        return try {
            val (adminUid, adminEmail) = requireAdminUser()
            val newStatus = when {
                !banned -> "active"
                isPermanent -> "banned"
                else -> "suspended"
            }
            val safeHours = durationHours.coerceAtLeast(1L)
            val expiresAt = if (banned && !isPermanent) {
                System.currentTimeMillis() + safeHours * 3_600_000L
            } else {
                0L
            }
            val cleanReason = reason.trim().ifBlank {
                when {
                    !banned -> "Account unbanned by Admin"
                    isPermanent -> "Permanently banned by Admin"
                    else -> "Temporarily banned for ${safeHours}h by Admin"
                }
            }

            val userRef = db.collection("users").document(targetUser.userId)
            val stamp = System.currentTimeMillis()
            val updated = db.runTransaction { transaction ->
                val latest = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("Player account not found")
                transaction.update(
                    userRef,
                    mapOf(
                        "accountStatus" to newStatus,
                        "banReason" to if (banned) cleanReason.take(300) else "",
                        "banExpiresAtMillis" to expiresAt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    db.collection("notifications").document("notif_ban_${targetUser.userId}_$stamp"),
                    mapOf(
                        "userId" to targetUser.userId,
                        "title" to when {
                            !banned -> "Account Restored"
                            isPermanent -> "Account Permanently Banned"
                            else -> "Account Temporarily Banned"
                        },
                        "body" to cleanReason.take(400),
                        "category" to "SYSTEM",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    db.collection("admin_audit_logs").document("log_ban_${targetUser.userId}_$stamp"),
                    newAuditLogMap(
                        adminUid,
                        adminEmail,
                        when {
                            !banned -> "UNBAN_PLAYER"
                            isPermanent -> "BAN_PERMANENT"
                            else -> "BAN_TEMPORARY"
                        },
                        "user",
                        targetUser.userId,
                        cleanReason,
                        "PlayerID:${latest.playerIdCode}, Status:$newStatus, Hours:${if (!isPermanent && banned) safeHours else 0L}"
                    )
                )
                latest.copy(
                    accountStatus = newStatus,
                    banReason = if (banned) cleanReason.take(300) else "",
                    banExpiresAtMillis = expiresAt
                )
            }.await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${targetUser.userId}")
            Result.failure(e)
        }
    }

    private suspend fun deleteCollectionInBatches(collectionName: String): Int {
        val snap = db.collection(collectionName).get().await()
        val docs = snap.documents
        if (docs.isEmpty()) return 0
        docs.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
        return docs.size
    }

    suspend fun clearAllDeposits(): Result<Int> {
        return try {
            requireAdminUser()
            Result.success(deleteCollectionInBatches("diamond_requests"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "diamond_requests")
            Result.failure(e)
        }
    }

    suspend fun clearAllWithdrawals(): Result<Int> {
        return try {
            requireAdminUser()
            Result.success(deleteCollectionInBatches("withdrawals"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "withdrawals")
            Result.failure(e)
        }
    }

    suspend fun clearAllMatchResults(): Result<Int> {
        return try {
            requireAdminUser()
            Result.success(deleteCollectionInBatches("match_results"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "match_results")
            Result.failure(e)
        }
    }

    suspend fun clearAllAuditLogs(): Result<Int> {
        return try {
            requireAdminUser()
            Result.success(deleteCollectionInBatches("admin_audit_logs"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "admin_audit_logs")
            Result.failure(e)
        }
    }
}
