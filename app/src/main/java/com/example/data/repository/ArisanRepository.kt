package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ArisanFrequency
import com.example.data.model.ArisanGroup
import com.example.data.model.ArisanMember
import com.example.data.model.DrawHistory
import com.example.data.model.KasTransaction
import com.example.data.model.KasTransactionType
import com.example.data.model.MemberPayment
import com.example.data.model.PaymentPeriod
import com.example.data.model.PeriodStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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
import java.util.Calendar

class ArisanRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Pengguna harus masuk dengan Google terlebih dahulu." }
        return uid
    }

    private fun userDocRef(uid: String) = db.collection("users").document(uid)

    private fun arisansRef(uid: String) = userDocRef(uid).collection("arisans")

    private fun arisanDocRef(uid: String, arisanId: String) = arisansRef(uid).document(arisanId)

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Sesi akun berubah." }
            val ref = userDocRef(uid)
            val snap = ref.get().await()
            val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Pengelola Arisan").take(100)
            val safeEmail = (user.email ?: "").take(200)
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            } else {
                ref.update(
                    mapOf(
                        "displayName" to safeName,
                        "email" to safeEmail,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeArisans(userId: String): Flow<List<ArisanGroup>> = flow {
        require(userId.isNotBlank()) { "UID tidak boleh kosong." }
        val path = "users/$userId/arisans"
        emitAll(
            arisansRef(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ArisanGroup::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    fun observeMembers(userId: String, arisanId: String): Flow<List<ArisanMember>> = flow {
        require(userId.isNotBlank() && arisanId.isNotBlank()) { "Parameter arisan tidak valid." }
        val path = "users/$userId/arisans/$arisanId/members"
        emitAll(
            arisanDocRef(userId, arisanId).collection("members")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ArisanMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    fun observePeriods(userId: String, arisanId: String): Flow<List<PaymentPeriod>> = flow {
        require(userId.isNotBlank() && arisanId.isNotBlank()) { "Parameter arisan tidak valid." }
        val path = "users/$userId/arisans/$arisanId/periods"
        emitAll(
            arisanDocRef(userId, arisanId).collection("periods")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PaymentPeriod::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.periodNumber }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    fun observePayments(userId: String, arisanId: String): Flow<List<MemberPayment>> = flow {
        require(userId.isNotBlank() && arisanId.isNotBlank()) { "Parameter arisan tidak valid." }
        val path = "users/$userId/arisans/$arisanId/payments"
        emitAll(
            arisanDocRef(userId, arisanId).collection("payments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MemberPayment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    fun observeKasTransactions(userId: String, arisanId: String): Flow<List<KasTransaction>> = flow {
        require(userId.isNotBlank() && arisanId.isNotBlank()) { "Parameter arisan tidak valid." }
        val path = "users/$userId/arisans/$arisanId/kas_transactions"
        emitAll(
            arisanDocRef(userId, arisanId).collection("kas_transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        KasTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.dateMillis }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    fun observeDraws(userId: String, arisanId: String): Flow<List<DrawHistory>> = flow {
        require(userId.isNotBlank() && arisanId.isNotBlank()) { "Parameter arisan tidak valid." }
        val path = "users/$userId/arisans/$arisanId/draws"
        emitAll(
            arisanDocRef(userId, arisanId).collection("draws")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DrawHistory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.periodNumber }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(error: Throwable, expectedUid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }

    suspend fun createArisan(
        name: String,
        description: String,
        contributionAmount: Long,
        kasAmount: Long,
        frequency: ArisanFrequency,
    ): Result<String> {
        val trimmedName = name.trim()
        val trimmedDesc = description.trim()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/arisans"
        return try {
            val uid = requireUserId()
            require(trimmedName.length in 3..60) { "Nama arisan harus 3–60 karakter." }
            require(trimmedDesc.length <= 200) { "Deskripsi maksimal 200 karakter." }
            require(contributionAmount in 1L..1_000_000_000L) { "Nominal iuran arisan harus antara Rp 1 dan Rp 1.000.000.000." }
            require(kasAmount in 0L..1_000_000_000L) { "Nominal iuran kas tidak valid." }

            val arisanRef = arisansRef(uid).document()
            val arisanId = arisanRef.id
            docPath = arisanRef.path
            val periodRef = arisanRef.collection("periods").document()

            val dueCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, frequency.daysInterval)
            }

            val batch = db.batch()
            batch.set(
                arisanRef,
                mapOf(
                    "userId" to uid,
                    "name" to trimmedName,
                    "description" to trimmedDesc,
                    "contributionAmount" to contributionAmount,
                    "kasAmount" to kasAmount,
                    "frequency" to frequency.name,
                    "currentCycle" to 1L,
                    "currentPeriod" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                periodRef,
                mapOf(
                    "userId" to uid,
                    "arisanId" to arisanId,
                    "periodNumber" to 1L,
                    "cycleNumber" to 1L,
                    "title" to "Putaran #1",
                    "dueDateMillis" to dueCal.timeInMillis,
                    "contributionAmount" to contributionAmount,
                    "kasAmount" to kasAmount,
                    "status" to PeriodStatus.OPEN.name,
                    "winnerMemberId" to "",
                    "winnerName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(arisanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateArisan(
        arisanId: String,
        name: String,
        description: String,
        contributionAmount: Long,
        kasAmount: Long,
        frequency: ArisanFrequency,
    ): Result<Unit> {
        val trimmedName = name.trim()
        val trimmedDesc = description.trim()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/arisans/$arisanId"
        return try {
            val uid = requireUserId()
            require(arisanId.isNotBlank()) { "ID arisan tidak valid." }
            require(trimmedName.length in 3..60) { "Nama arisan harus 3–60 karakter." }
            require(trimmedDesc.length <= 200) { "Deskripsi maksimal 200 karakter." }
            require(contributionAmount in 1L..1_000_000_000L) { "Nominal iuran arisan tidak valid." }
            require(kasAmount in 0L..1_000_000_000L) { "Nominal iuran kas tidak valid." }

            val ref = arisanDocRef(uid, arisanId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "name" to trimmedName,
                    "description" to trimmedDesc,
                    "contributionAmount" to contributionAmount,
                    "kasAmount" to kasAmount,
                    "frequency" to frequency.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteArisan(arisanId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/arisans/$arisanId"
        return try {
            val uid = requireUserId()
            require(arisanId.isNotBlank()) { "ID arisan tidak valid." }
            val ref = arisanDocRef(uid, arisanId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addMember(arisanId: String, name: String, phone: String): Result<Unit> {
        val trimmedName = name.trim()
        val trimmedPhone = phone.trim()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/arisans/$arisanId/members"
        return try {
            val uid = requireUserId()
            require(arisanId.isNotBlank()) { "ID arisan tidak valid." }
            require(trimmedName.length in 2..50) { "Nama anggota harus 2–50 karakter." }
            require(trimmedPhone.length <= 25) { "Nomor telepon maksimal 25 karakter." }

            val ref = arisanDocRef(uid, arisanId).collection("members").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "arisanId" to arisanId,
                    "name" to trimmedName,
                    "phone" to trimmedPhone,
                    "hasWonInCycle" to false,
                    "wonPeriod" to 0L,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMember(
        arisanId: String,
        memberId: String,
        name: String,
        phone: String,
        active: Boolean,
    ): Result<Unit> {
        val trimmedName = name.trim()
        val trimmedPhone = phone.trim()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/arisans/$arisanId/members/$memberId"
        return try {
            val uid = requireUserId()
            require(arisanId.isNotBlank() && memberId.isNotBlank()) { "Data anggota tidak valid." }
            require(trimmedName.length in 2..50) { "Nama anggota harus 2–50 karakter." }
            require(trimmedPhone.length <= 25) { "Nomor telepon maksimal 25 karakter." }

            val ref = arisanDocRef(uid, arisanId).collection("members").document(memberId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "name" to trimmedName,
                    "phone" to trimmedPhone,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMember(arisanId: String, memberId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/arisans/$arisanId/members/$memberId"
        return try {
            val uid = requireUserId()
            require(arisanId.isNotBlank() && memberId.isNotBlank()) { "Data anggota tidak valid." }
            val ref = arisanDocRef(uid, arisanId).collection("members").document(memberId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createPeriod(
        arisanId: String,
        periodNumber: Long,
        cycleNumber: Long,
        title: String,
        dueDateMillis: Long,
        contributionAmount: Long,
        kasAmount: Long,
    ): Result<Unit> {
        val trimmedTitle = title.trim()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/arisans/$arisanId/periods"
        return try {
            val uid = requireUserId()
            require(arisanId.isNotBlank()) { "ID arisan tidak valid." }
            require(trimmedTitle.length in 2..80) { "Judul putaran harus 2–80 karakter." }
            require(periodNumber in 1L..100_000L) { "Nomor putaran tidak valid." }
            require(cycleNumber in 1L..10_000L) { "Nomor siklus tidak valid." }
            require(contributionAmount in 1L..1_000_000_000L) { "Nominal iuran arisan tidak valid." }
            require(kasAmount in 0L..1_000_000_000L) { "Nominal iuran kas tidak valid." }
            require(dueDateMillis >= 0L) { "Tanggal jatuh tempo tidak valid." }

            val ref = arisanDocRef(uid, arisanId).collection("periods").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "arisanId" to arisanId,
                    "periodNumber" to periodNumber,
                    "cycleNumber" to cycleNumber,
                    "title" to trimmedTitle,
                    "dueDateMillis" to dueDateMillis,
                    "contributionAmount" to contributionAmount,
                    "kasAmount" to kasAmount,
                    "status" to PeriodStatus.OPEN.name,
                    "winnerMemberId" to "",
                    "winnerName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleArisanPayment(
        arisanId: String,
        period: PaymentPeriod,
        member: ArisanMember,
        targetPaid: Boolean,
    ): Result<Unit> {
        val paymentId = "${period.id}_${member.id}"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/arisans/$arisanId/payments/$paymentId"
        return try {
            val uid = requireUserId()
            require(arisanId.isNotBlank() && period.id.isNotBlank() && member.id.isNotBlank()) {
                "Data pembayaran tidak lengkap."
            }
            require(period.contributionAmount in 1L..1_000_000_000L) { "Nominal iuran arisan tidak valid." }

            val paymentRef = arisanDocRef(uid, arisanId).collection("payments").document(paymentId)
            docPath = paymentRef.path
            val existingSnap = paymentRef.get().await()
            val safeMemberName = member.name.trim().take(50)

            if (!existingSnap.exists()) {
                paymentRef.set(
                    mapOf(
                        "userId" to uid,
                        "arisanId" to arisanId,
                        "periodId" to period.id,
                        "memberId" to member.id,
                        "memberName" to safeMemberName,
                        "amount" to period.contributionAmount,
                        "paid" to targetPaid,
                        "kasAmount" to period.kasAmount,
                        "kasPaid" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                paymentRef.update(
                    mapOf(
                        "paid" to targetPaid,
                        "amount" to period.contributionAmount,
                        "memberName" to safeMemberName,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleKasPayment(
        arisanId: String,
        period: PaymentPeriod,
        member: ArisanMember,
        targetKasPaid: Boolean,
    ): Result<Unit> {
        val paymentId = "${period.id}_${member.id}"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/arisans/$arisanId/payments/$paymentId"
        return try {
            val uid = requireUserId()
            require(arisanId.isNotBlank() && period.id.isNotBlank() && member.id.isNotBlank()) {
                "Data pembayaran kas tidak lengkap."
            }
            require(period.kasAmount in 0L..1_000_000_000L) { "Nominal iuran kas tidak valid." }

            val paymentRef = arisanDocRef(uid, arisanId).collection("payments").document(paymentId)
            docPath = paymentRef.path
            val existingSnap = paymentRef.get().await()
            val safeMemberName = member.name.trim().take(50)

            if (!existingSnap.exists()) {
                paymentRef.set(
                    mapOf(
                        "userId" to uid,
                        "arisanId" to arisanId,
                        "periodId" to period.id,
                        "memberId" to member.id,
                        "memberName" to safeMemberName,
                        "amount" to period.contributionAmount,
                        "paid" to false,
                        "kasAmount" to period.kasAmount,
                        "kasPaid" to targetKasPaid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                paymentRef.update(
                    mapOf(
                        "kasPaid" to targetKasPaid,
                        "kasAmount" to period.kasAmount,
                        "memberName" to safeMemberName,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addKasTransaction(
        arisanId: String,
        type: KasTransactionType,
        title: String,
        note: String,
        amount: Long,
        dateMillis: Long,
    ): Result<Unit> {
        val trimmedTitle = title.trim()
        val trimmedNote = note.trim()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/arisans/$arisanId/kas_transactions"
        return try {
            val uid = requireUserId()
            require(arisanId.isNotBlank()) { "ID arisan tidak valid." }
            require(trimmedTitle.length in 2..80) { "Keterangan transaksi kas harus 2–80 karakter." }
            require(trimmedNote.length <= 200) { "Catatan maksimal 200 karakter." }
            require(amount in 1L..1_000_000_000L) { "Nominal transaksi kas harus lebih dari Rp 0." }
            require(dateMillis >= 0L) { "Tanggal tidak valid." }

            val ref = arisanDocRef(uid, arisanId).collection("kas_transactions").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "arisanId" to arisanId,
                    "type" to type.name,
                    "title" to trimmedTitle,
                    "note" to trimmedNote,
                    "amount" to amount,
                    "dateMillis" to dateMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteKasTransaction(arisanId: String, txId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/arisans/$arisanId/kas_transactions/$txId"
        return try {
            val uid = requireUserId()
            require(arisanId.isNotBlank() && txId.isNotBlank()) { "Data transaksi tidak valid." }
            val ref = arisanDocRef(uid, arisanId).collection("kas_transactions").document(txId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun executeFairDraw(
        arisanId: String,
        period: PaymentPeriod,
        winner: ArisanMember,
        eligibleMembers: List<ArisanMember>,
        prizeAmount: Long,
        auditHash: String,
    ): Result<DrawHistory> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/arisans/$arisanId/draws"
        return try {
            val uid = requireUserId()
            require(arisanId.isNotBlank() && period.id.isNotBlank() && winner.id.isNotBlank()) {
                "Data pengundian tidak valid."
            }
            require(period.statusEnum() == PeriodStatus.OPEN) { "Putaran ini sudah selesai diundi." }
            require(eligibleMembers.isNotEmpty()) { "Tidak ada kandidat yang memenuhi syarat." }
            require(prizeAmount in 0L..10_000_000_000L) { "Nominal hadiah tidak valid." }
            require(auditHash.length in 16..128) { "Audit hash tidak valid." }

            val candidateSummary = eligibleMembers
                .joinToString(", ") { it.name.trim() }
                .take(1000)
                .ifBlank { winner.name }
            val safeWinnerName = winner.name.trim().take(60)

            val arisanRef = arisanDocRef(uid, arisanId)
            val periodRef = arisanRef.collection("periods").document(period.id)
            val memberRef = arisanRef.collection("members").document(winner.id)
            val drawRef = arisanRef.collection("draws").document()
            docPath = drawRef.path

            val batch = db.batch()
            batch.set(
                drawRef,
                mapOf(
                    "userId" to uid,
                    "arisanId" to arisanId,
                    "periodId" to period.id,
                    "periodNumber" to period.periodNumber,
                    "cycleNumber" to period.cycleNumber,
                    "winnerMemberId" to winner.id,
                    "winnerName" to safeWinnerName,
                    "prizeAmount" to prizeAmount,
                    "eligibleCount" to eligibleMembers.size.toLong(),
                    "candidateSummary" to candidateSummary,
                    "auditHash" to auditHash,
                    "drawnAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                memberRef,
                mapOf(
                    "hasWonInCycle" to true,
                    "wonPeriod" to period.periodNumber,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                periodRef,
                mapOf(
                    "status" to PeriodStatus.DRAWN.name,
                    "winnerMemberId" to winner.id,
                    "winnerName" to safeWinnerName,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                arisanRef,
                mapOf(
                    "currentPeriod" to (period.periodNumber + 1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()

            Result.success(
                DrawHistory(
                    id = drawRef.id,
                    userId = uid,
                    arisanId = arisanId,
                    periodId = period.id,
                    periodNumber = period.periodNumber,
                    cycleNumber = period.cycleNumber,
                    winnerMemberId = winner.id,
                    winnerName = safeWinnerName,
                    prizeAmount = prizeAmount,
                    eligibleCount = eligibleMembers.size.toLong(),
                    candidateSummary = candidateSummary,
                    auditHash = auditHash,
                    drawnAt = Timestamp.now(),
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun startNewCycle(
        arisan: ArisanGroup,
        members: List<ArisanMember>,
        nextPeriodNumber: Long,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/arisans/${arisan.id}"
        return try {
            val uid = requireUserId()
            require(arisan.id.isNotBlank()) { "ID arisan tidak valid." }

            val arisanRef = arisanDocRef(uid, arisan.id)
            docPath = arisanRef.path
            val nextCycle = arisan.currentCycle + 1L
            val dueCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, arisan.frequencyEnum().daysInterval)
            }
            val newPeriodRef = arisanRef.collection("periods").document()

            val batch = db.batch()
            members.forEach { member ->
                val memberRef = arisanRef.collection("members").document(member.id)
                batch.update(
                    memberRef,
                    mapOf(
                        "hasWonInCycle" to false,
                        "wonPeriod" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.update(
                arisanRef,
                mapOf(
                    "currentCycle" to nextCycle,
                    "currentPeriod" to nextPeriodNumber,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                newPeriodRef,
                mapOf(
                    "userId" to uid,
                    "arisanId" to arisan.id,
                    "periodNumber" to nextPeriodNumber,
                    "cycleNumber" to nextCycle,
                    "title" to "Putaran #$nextPeriodNumber (Siklus $nextCycle)",
                    "dueDateMillis" to dueCal.timeInMillis,
                    "contributionAmount" to arisan.contributionAmount,
                    "kasAmount" to arisan.kasAmount,
                    "status" to PeriodStatus.OPEN.name,
                    "winnerMemberId" to "",
                    "winnerName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
