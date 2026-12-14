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
        entryCurrency: String,
        entryFee: Long,
        prizePool: Long,
        perKillReward: Long,
        maxPlayers: Long,
        matchDate: String,
        matchTime: String,
        matchTimestampMillis: Long,
        status: String,
        rules: String,
        vipOnly: Boolean,
        vipDiscountPercent: Long,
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
                "entryCurrency" to entryCurrency,
                "entryFee" to entryFee.coerceAtLeast(0L),
                "prizePool" to prizePool.coerceAtLeast(0L),
                "perKillReward" to perKillReward.coerceAtLeast(0L),
                "maxPlayers" to maxPlayers.coerceIn(2L, 500L),
                "matchDate" to matchDate.trim().take(30),
                "matchTime" to matchTime.trim().take(30),
                "matchTimestampMillis" to effectiveTimestamp,
                "status" to status,
                "rules" to rules.trim().take(4000),
                "vipOnly" to vipOnly,
                "vipDiscountPercent" to vipDiscountPercent.coerceIn(0L, 90L),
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
            val txId = "refund_${tournament.id}_${participant.userId}_${System.currentTimeMillis()}"
            val txRef = db.collection("transactions").document(txId)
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

                val isNova = part.currencyUsed == "NOVA_COIN"
                val prevBal = if (isNova) user.novaCoins else user.diamonds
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
                    val field = if (isNova) "novaCoins" else "diamonds"
                    transaction.update(userRef, mapOf(field to newBal, "updatedAt" to FieldValue.serverTimestamp()))
                    transaction.set(
                        txRef,
                        mapOf(
                            "userId" to participant.userId,
                            "txCode" to "RFD-${UUID.randomUUID().toString().take(7).uppercase()}",
                            "txType" to "REFUND",
                            "currency" to part.currencyUsed,
                            "amount" to part.feePaid,
                            "previousBalance" to prevBal,
                            "newBalance" to newBal,
                            "status" to "REFUNDED",
                            "description" to "Refund from ${tournament.title}: $reason".take(300),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to participant.userId,
                        "title" to "Removed from ${tournament.title}",
                        "body" to "Reason: $reason. Entry fee refunded if applicable.",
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
            val txId = "dep_${request.id}"
            val txRef = db.collection("transactions").document(txId)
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

                if (approve) {
                    val prevDiamonds = user.diamonds
                    val newDiamonds = prevDiamonds + latestReq.amountDiamonds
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
                            "diamonds" to newDiamonds,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        txRef,
                        mapOf(
                            "userId" to latestReq.userId,
                            "txCode" to "DEP-${latestReq.transactionRef.take(10).uppercase()}",
                            "txType" to "DIAMOND_DEPOSIT",
                            "currency" to "DIAMONDS",
                            "amount" to latestReq.amountDiamonds,
                            "previousBalance" to prevDiamonds,
                            "newBalance" to newDiamonds,
                            "status" to "COMPLETED",
                            "description" to "JazzCash Deposit Approved (TID: ${latestReq.transactionRef})".take(300),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        notifRef,
                        mapOf(
                            "userId" to latestReq.userId,
                            "title" to "Diamonds Credited!",
                            "body" to "+${latestReq.amountDiamonds} Diamonds added from JazzCash TID ${latestReq.transactionRef}.",
                            "category" to "WALLET",
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        logRef,
                        newAuditLogMap(adminUid, adminEmail, "APPROVE_DEPOSIT", "diamond_request", request.id, "Verified TID ${latestReq.transactionRef}", "${latestReq.amountDiamonds} Diamonds")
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
                        newAuditLogMap(adminUid, adminEmail, "REJECT_DEPOSIT", "diamond_request", request.id, rejectionReason.trim())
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

                val updates = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (paymentReference.isNotBlank()) updates["paymentReference"] = paymentReference.trim().take(80)
                if (rejectionReason.isNotBlank()) updates["rejectionReason"] = rejectionReason.trim().take(300)
                transaction.update(wdRef, updates)

                val isFCoinSource = latest.sourceCurrency == "NOVA_COIN"
                val curBal = if (isFCoinSource) user.novaCoins else user.winningBalance

                if (newStatus == "REJECTED") {
                    val restored = curBal + latest.amount
                    if (isFCoinSource) {
                        transaction.update(
                            userRef,
                            mapOf("novaCoins" to restored, "updatedAt" to FieldValue.serverTimestamp())
                        )
                        transaction.update(
                            lbRef,
                            mapOf("fCoins" to restored, "updatedAt" to FieldValue.serverTimestamp())
                        )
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
                    } else {
                        transaction.update(
                            userRef,
                            mapOf("winningBalance" to restored, "updatedAt" to FieldValue.serverTimestamp())
                        )
                    }
                    transaction.set(
                        txRef,
                        mapOf(
                            "userId" to latest.userId,
                            "txCode" to "WDR-${UUID.randomUUID().toString().take(7).uppercase()}",
                            "txType" to "REFUND",
                            "currency" to if (isFCoinSource) "NOVA_COIN" else "WINNINGS",
                            "amount" to latest.amount,
                            "previousBalance" to curBal,
                            "newBalance" to restored,
                            "status" to "REFUNDED",
                            "description" to "Withdrawal rejected & restored: ${rejectionReason.trim()}".take(300),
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
                            "currency" to if (isFCoinSource) "NOVA_COIN" else "WINNINGS",
                            "amount" to latest.amount,
                            "previousBalance" to curBal,
                            "newBalance" to curBal,
                            "status" to "COMPLETED",
                            "description" to "Withdrawal paid (${latest.amount} PKR) via ${latest.paymentMethod} Ref: $paymentReference".take(300),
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
                            "PAID" -> "Your withdrawal of ${latest.amount} PKR has been paid. Ref: $paymentReference"
                            "REJECTED" -> "Withdrawal rejected (${rejectionReason.trim()}). Balance restored to your account."
                            else -> "Your withdrawal of ${latest.amount} PKR is now $newStatus."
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
        novaDelta: Long,
        diamondDelta: Long,
        vipActive: Boolean,
        vipDays: Long,
        vipDiscountPercent: Long,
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
                val newNova = (latest.novaCoins + novaDelta).coerceAtLeast(0L)
                val newDiamonds = (latest.diamonds + diamondDelta).coerceAtLeast(0L)
                val newVipExpiry = if (vipActive) {
                    val base = maxOf(System.currentTimeMillis(), latest.vipExpiryMillis)
                    if (vipDays > 0L) base + vipDays * 86_400_000L else latest.vipExpiryMillis
                } else 0L

                transaction.update(
                    userRef,
                    mapOf(
                        "novaCoins" to newNova,
                        "diamonds" to newDiamonds,
                        "vipActive" to vipActive,
                        "vipExpiryMillis" to newVipExpiry,
                        "vipDiscountPercent" to if (vipActive) vipDiscountPercent.coerceIn(0L, 90L) else 0L,
                        "accountStatus" to accountStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(
                    lbRef,
                    mapOf(
                        "vipActive" to vipActive,
                        "fCoins" to newNova,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (novaDelta != 0L) {
                    transaction.set(
                        db.collection("coin_ledger").document("adj_nova_${targetUser.userId}_$stamp"),
                        mapOf(
                            "userId" to targetUser.userId,
                            "entryType" to if (novaDelta > 0) "ADMIN_CREDIT" else "ADMIN_DEBIT",
                            "delta" to novaDelta,
                            "balanceAfter" to newNova,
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
                            "amount" to kotlin.math.abs(novaDelta),
                            "previousBalance" to latest.novaCoins,
                            "newBalance" to newNova,
                            "status" to "COMPLETED",
                            "description" to "Admin F Coin adjustment: ${reason.trim()}".take(300),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (diamondDelta != 0L) {
                    transaction.set(
                        db.collection("transactions").document("tx_adj_dia_${targetUser.userId}_$stamp"),
                        mapOf(
                            "userId" to targetUser.userId,
                            "txCode" to "ADM-${UUID.randomUUID().toString().take(6).uppercase()}",
                            "txType" to "ADMIN_ADJUSTMENT",
                            "currency" to "DIAMONDS",
                            "amount" to kotlin.math.abs(diamondDelta),
                            "previousBalance" to latest.diamonds,
                            "newBalance" to newDiamonds,
                            "status" to "COMPLETED",
                            "description" to "Admin Diamond adjustment: ${reason.trim()}".take(300),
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
                        reason.trim(), "F Coins:$novaDelta, Diamonds:$diamondDelta, VIP:$vipActive, Status:$accountStatus"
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
            val notifRef = db.collection("notifications").document("notif_win_$resultId")
            val logRef = db.collection("admin_audit_logs").document("log_win_$resultId")

            db.runTransaction { transaction ->
                val existingResult = transaction.get(resultRef).toObject(MatchResult::class.java)
                if (existingResult?.payoutCredited == true) {
                    throw IllegalStateException("Payout already credited for this player in this tournament")
                }
                val user = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("Player account not found")

                val isWinner = placement == 1L
                val newWinBal = user.winningBalance + winningAmount.coerceAtLeast(0L)
                val newTotalWinnings = user.totalWinnings + winningAmount.coerceAtLeast(0L)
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
                        "winningAmount" to winningAmount.coerceAtLeast(0L),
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
                        "winningBalance" to newWinBal,
                        "totalWinnings" to newTotalWinnings,
                        "totalWins" to newTotalWins,
                        "totalKills" to newTotalKills,
                        "totalPoints" to newTotalPoints,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(
                    lbRef,
                    mapOf(
                        "totalWinnings" to newTotalWinnings,
                        "totalWins" to newTotalWins,
                        "totalKills" to newTotalKills,
                        "totalPoints" to newTotalPoints,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(
                    tourRef,
                    mapOf(
                        "status" to "COMPLETED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (winningAmount > 0L) {
                    transaction.set(
                        txRef,
                        mapOf(
                            "userId" to participant.userId,
                            "txCode" to "WIN-${tournament.id.take(5).uppercase()}-${placement}",
                            "txType" to "WINNING_REWARD",
                            "currency" to "WINNINGS",
                            "amount" to winningAmount,
                            "previousBalance" to user.winningBalance,
                            "newBalance" to newWinBal,
                            "status" to "COMPLETED",
                            "description" to "Rank #$placement ($kills kills) in ${tournament.title}".take(300),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to participant.userId,
                        "title" to "Match Results Published!",
                        "body" to "${tournament.title}: Rank #$placement, $kills Kills, +$winningAmount Prize credited!",
                        "category" to "RESULT",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    logRef,
                    newAuditLogMap(
                        adminUid, adminEmail, "PUBLISH_RESULT_PAYOUT", "match_result", resultId,
                        "Rank #$placement payout $winningAmount", "${participant.freeFireIgn} (${kills}K)"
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
            val cleanTitle = winnerTitle.trim().ifBlank { "${tournament.title} Champion" }.take(120)
            val resultId = "res_${tournament.id}_${participant.userId}"
            val resultRef = db.collection("match_results").document(resultId)
            val userRef = db.collection("users").document(participant.userId)
            val lbRef = db.collection("leaderboard_public").document(participant.userId)
            val tourRef = db.collection("tournaments").document(tournament.id)
            val stamp = System.currentTimeMillis()
            val txRef = db.collection("transactions").document("tx_winner_${tournament.id}_$stamp")
            val notifRef = db.collection("notifications").document("notif_winner_${tournament.id}_$stamp")
            val logRef = db.collection("admin_audit_logs").document("log_winner_${tournament.id}_$stamp")

            db.runTransaction { transaction ->
                val user = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("Winner account not found")
                val existingResult = transaction.get(resultRef).toObject(MatchResult::class.java)
                val safePrize = prizeAmount.coerceAtLeast(0L)
                val creditDelta = if (existingResult?.payoutCredited == true) 0L else safePrize

                val newWinBal = user.winningBalance + creditDelta
                val newTotalWinnings = user.totalWinnings + creditDelta
                val newTotalWins = user.totalWins + 1L
                val newTotalKills = user.totalKills + kills.coerceAtLeast(0L)
                val newTotalPoints = user.totalPoints + pointsEarned.coerceAtLeast(0L)
                val updatedTitles = (listOf(cleanTitle) + user.winnerTitles).distinct().take(50)
                val winnerIgn = participant.freeFireIgn.ifBlank { user.freeFireIgn.ifBlank { user.username } }.take(40)

                transaction.update(
                    tourRef,
                    mapOf(
                        "status" to "COMPLETED",
                        "winnerUserId" to participant.userId,
                        "winnerIgn" to winnerIgn,
                        "winnerTitle" to cleanTitle,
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
                        "resultNote" to note.trim().ifBlank { "Winner Title: $cleanTitle" }.take(300),
                        "createdAt" to (existingResult?.createdAt ?: FieldValue.serverTimestamp()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.update(
                    userRef,
                    mapOf(
                        "winningBalance" to newWinBal,
                        "totalWinnings" to newTotalWinnings,
                        "totalWins" to newTotalWins,
                        "totalKills" to newTotalKills,
                        "totalPoints" to newTotalPoints,
                        "latestWinnerTitle" to cleanTitle,
                        "winnerTitles" to updatedTitles,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.update(
                    lbRef,
                    mapOf(
                        "totalWinnings" to newTotalWinnings,
                        "totalWins" to newTotalWins,
                        "totalKills" to newTotalKills,
                        "totalPoints" to newTotalPoints,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (creditDelta > 0L) {
                    transaction.set(
                        txRef,
                        mapOf(
                            "userId" to participant.userId,
                            "txCode" to "CHAMP-${tournament.id.take(5).uppercase()}",
                            "txType" to "WINNING_REWARD",
                            "currency" to "WINNINGS",
                            "amount" to creditDelta,
                            "previousBalance" to user.winningBalance,
                            "newBalance" to newWinBal,
                            "status" to "COMPLETED",
                            "description" to "Winner ($cleanTitle) — ${tournament.title}".take(300),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.set(
                    notifRef,
                    mapOf(
                        "userId" to participant.userId,
                        "title" to "Winner Title Awarded: $cleanTitle!",
                        "body" to "Congratulations! You were crowned $cleanTitle in ${tournament.title}" +
                            if (creditDelta > 0L) " (+$creditDelta PKR prize credited)." else ".",
                        "category" to "WINNER",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    logRef,
                    newAuditLogMap(
                        adminUid, adminEmail, "DECIDE_WINNER", "tournament", tournament.id,
                        "Crowned $winnerIgn as $cleanTitle", "Prize: $creditDelta PKR"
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
        rewardType: String,
        rewardAmount: Long,
        vipDays: Long,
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
                    "rewardType" to rewardType,
                    "rewardAmount" to rewardAmount.coerceAtLeast(1L),
                    "vipDays" to vipDays.coerceAtLeast(0L),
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
                newAuditLogMap(adminUid, adminEmail, "CREATE_COUPON", "coupon", id, "Coupon $cleanCode created")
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
        vipDiscountPercent: Long,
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
                    "vipDiscountPercent" to vipDiscountPercent.coerceIn(0L, 90L),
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

    suspend fun findPlayerByIdCode(rawPlayerId: String): Result<UserProfile> {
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
            Result.success(userProfile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "player_ids/${rawPlayerId.trim().uppercase()}")
            Result.failure(e)
        }
    }

    suspend fun setVipBadgeById(
        targetUser: UserProfile,
        vipActive: Boolean,
        vipDays: Long,
        vipDiscountPercent: Long,
        reason: String
    ): Result<UserProfile> {
        return try {
            val (adminUid, adminEmail) = requireAdminUser()
            val userRef = db.collection("users").document(targetUser.userId)
            val lbRef = db.collection("leaderboard_public").document(targetUser.userId)
            val stamp = System.currentTimeMillis()
            val finalReason = reason.trim().ifBlank { if (vipActive) "VIP Pass granted by Admin" else "VIP Pass revoked by Admin" }

            val updated = db.runTransaction { transaction ->
                val latest = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("Player account not found")
                val newVipExpiry = if (vipActive) {
                    val base = maxOf(System.currentTimeMillis(), latest.vipExpiryMillis)
                    if (vipDays > 0L) base + vipDays * 86_400_000L else 0L
                } else 0L
                val finalDiscount = if (vipActive) vipDiscountPercent.coerceIn(0L, 90L) else 0L

                transaction.update(
                    userRef,
                    mapOf(
                        "vipActive" to vipActive,
                        "vipExpiryMillis" to newVipExpiry,
                        "vipDiscountPercent" to finalDiscount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(
                    lbRef,
                    mapOf(
                        "vipActive" to vipActive,
                        "fCoins" to latest.novaCoins,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    db.collection("notifications").document("notif_vip_${targetUser.userId}_$stamp"),
                    mapOf(
                        "userId" to targetUser.userId,
                        "title" to if (vipActive) "VIP Badge Unlocked!" else "VIP Status Updated",
                        "body" to finalReason.take(400),
                        "category" to "VIP",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    db.collection("admin_audit_logs").document("log_vip_${targetUser.userId}_$stamp"),
                    newAuditLogMap(
                        adminUid, adminEmail,
                        if (vipActive) "GRANT_VIP_BADGE" else "REVOKE_VIP_BADGE",
                        "user", targetUser.userId, finalReason,
                        "PlayerID:${latest.playerIdCode}, Days:$vipDays, Discount:$finalDiscount%"
                    )
                )
                latest.copy(
                    vipActive = vipActive,
                    vipExpiryMillis = newVipExpiry,
                    vipDiscountPercent = finalDiscount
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
        reason: String
    ): Result<UserProfile> {
        return try {
            val (adminUid, adminEmail) = requireAdminUser()
            val newStatus = if (banned) "banned" else "active"
            val cleanReason = reason.trim().ifBlank { if (banned) "Account banned by Admin" else "Account unbanned by Admin" }

            val userRef = db.collection("users").document(targetUser.userId)
            val stamp = System.currentTimeMillis()
            val updated = db.runTransaction { transaction ->
                val latest = transaction.get(userRef).toObject(UserProfile::class.java)
                    ?: throw IllegalStateException("Player account not found")
                transaction.update(
                    userRef,
                    mapOf(
                        "accountStatus" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    db.collection("notifications").document("notif_ban_${targetUser.userId}_$stamp"),
                    mapOf(
                        "userId" to targetUser.userId,
                        "title" to if (banned) "Account Banned" else "Account Restored",
                        "body" to cleanReason.take(400),
                        "category" to "SYSTEM",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    db.collection("admin_audit_logs").document("log_ban_${targetUser.userId}_$stamp"),
                    newAuditLogMap(
                        adminUid, adminEmail, if (banned) "BAN_PLAYER" else "UNBAN_PLAYER",
                        "user", targetUser.userId, cleanReason, "PlayerID:${latest.playerIdCode}"
                    )
                )
                latest.copy(accountStatus = newStatus)
            }.await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${targetUser.userId}")
            Result.failure(e)
        }
    }
}
