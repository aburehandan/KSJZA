package com.example.data.repository

import android.content.Context
import com.example.data.local.KsjzaDao
import com.example.data.local.KsjzaDatabase
import com.example.data.model.ArisanFrequency
import com.example.data.model.ArisanGroup
import com.example.data.model.ArisanMember
import com.example.data.model.KasTransaction
import com.example.data.model.KasTransactionType
import com.example.data.model.MemberPayment
import com.example.data.model.PaymentPeriod
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import java.util.UUID

class ArisanRepository(
    private val dao: KsjzaDao,
) {
    constructor(context: Context) : this(
        KsjzaDatabase.getInstance(context).ksjzaDao()
    )

    fun observeArisans(): Flow<List<ArisanGroup>> = dao.observeArisans()

    fun observeMembers(arisanId: String): Flow<List<ArisanMember>> = dao.observeMembers(arisanId)

    fun observePeriods(arisanId: String): Flow<List<PaymentPeriod>> = dao.observePeriods(arisanId)

    fun observePayments(arisanId: String): Flow<List<MemberPayment>> = dao.observePayments(arisanId)

    fun observeKasTransactions(arisanId: String): Flow<List<KasTransaction>> = dao.observeKasTransactions(arisanId)

    suspend fun createArisan(
        name: String,
        description: String,
        contributionAmount: Long,
        kasAmount: Long,
        frequency: ArisanFrequency,
        firstEventLocation: String,
    ): Result<String> {
        val trimmedName = name.trim()
        val trimmedDesc = description.trim()
        val trimmedLocation = firstEventLocation.trim()
        return try {
            require(trimmedName.length in 3..60) { "Nama kegiatan harus 3–60 karakter." }
            require(trimmedDesc.length <= 200) { "Deskripsi maksimal 200 karakter." }
            require(trimmedLocation.length <= 100) { "Nama tempat acara maksimal 100 karakter." }
            require(contributionAmount in 1L..1_000_000_000L) { "Nominal uang arisan harus antara Rp 1 dan Rp 1.000.000.000." }
            require(kasAmount in 0L..1_000_000_000L) { "Nominal uang kas tidak valid." }

            val now = System.currentTimeMillis()
            val arisanId = UUID.randomUUID().toString()
            val periodId = UUID.randomUUID().toString()
            val dueCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, frequency.daysInterval)
            }

            val group = ArisanGroup(
                id = arisanId,
                name = trimmedName,
                description = trimmedDesc,
                contributionAmount = contributionAmount,
                kasAmount = kasAmount,
                frequency = frequency.name,
                currentPeriod = 1L,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
            val firstPeriod = PaymentPeriod(
                id = periodId,
                arisanId = arisanId,
                periodNumber = 1L,
                title = "Pertemuan #1",
                eventLocation = trimmedLocation,
                dueDateMillis = dueCal.timeInMillis,
                contributionAmount = contributionAmount,
                kasAmount = kasAmount,
                completed = false,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
            dao.createGroupWithFirstPeriod(group, firstPeriod)
            Result.success(arisanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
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
        return try {
            require(arisanId.isNotBlank()) { "ID grup tidak valid." }
            require(trimmedName.length in 3..60) { "Nama kegiatan harus 3–60 karakter." }
            require(trimmedDesc.length <= 200) { "Deskripsi maksimal 200 karakter." }
            require(contributionAmount in 1L..1_000_000_000L) { "Nominal uang arisan tidak valid." }
            require(kasAmount in 0L..1_000_000_000L) { "Nominal uang kas tidak valid." }

            val existing = dao.getArisanById(arisanId) ?: error("Grup tidak ditemukan.")
            dao.updateArisan(
                existing.copy(
                    name = trimmedName,
                    description = trimmedDesc,
                    contributionAmount = contributionAmount,
                    kasAmount = kasAmount,
                    frequency = frequency.name,
                    updatedAtMillis = System.currentTimeMillis(),
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteArisan(arisanId: String): Result<Unit> {
        return try {
            require(arisanId.isNotBlank()) { "ID grup tidak valid." }
            dao.deleteArisanById(arisanId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addMember(arisanId: String, name: String, phone: String): Result<Unit> {
        val trimmedName = name.trim()
        val trimmedPhone = phone.trim()
        return try {
            require(arisanId.isNotBlank()) { "ID grup tidak valid." }
            require(trimmedName.length in 2..50) { "Nama anggota harus 2–50 karakter." }
            require(trimmedPhone.length <= 25) { "Nomor telepon maksimal 25 karakter." }

            val now = System.currentTimeMillis()
            dao.insertMember(
                ArisanMember(
                    id = UUID.randomUUID().toString(),
                    arisanId = arisanId,
                    name = trimmedName,
                    phone = trimmedPhone,
                    active = true,
                    createdAtMillis = now,
                    updatedAtMillis = now,
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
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
        return try {
            require(arisanId.isNotBlank() && memberId.isNotBlank()) { "Data anggota tidak valid." }
            require(trimmedName.length in 2..50) { "Nama anggota harus 2–50 karakter." }
            require(trimmedPhone.length <= 25) { "Nomor telepon maksimal 25 karakter." }

            val existing = dao.getMemberById(memberId) ?: error("Anggota tidak ditemukan.")
            dao.updateMember(
                existing.copy(
                    name = trimmedName,
                    phone = trimmedPhone,
                    active = active,
                    updatedAtMillis = System.currentTimeMillis(),
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteMember(arisanId: String, memberId: String): Result<Unit> {
        return try {
            require(arisanId.isNotBlank() && memberId.isNotBlank()) { "Data anggota tidak valid." }
            dao.deleteMemberById(arisanId, memberId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createPeriod(
        arisanId: String,
        periodNumber: Long,
        title: String,
        eventLocation: String,
        dueDateMillis: Long,
        contributionAmount: Long,
        kasAmount: Long,
    ): Result<Unit> {
        val trimmedTitle = title.trim()
        val trimmedLocation = eventLocation.trim()
        return try {
            require(arisanId.isNotBlank()) { "ID grup tidak valid." }
            require(trimmedTitle.length in 2..80) { "Judul jadwal harus 2–80 karakter." }
            require(trimmedLocation.length <= 100) { "Nama tempat acara maksimal 100 karakter." }
            require(periodNumber in 1L..100_000L) { "Nomor pertemuan tidak valid." }
            require(contributionAmount in 1L..1_000_000_000L) { "Nominal uang arisan tidak valid." }
            require(kasAmount in 0L..1_000_000_000L) { "Nominal uang kas tidak valid." }
            require(dueDateMillis >= 0L) { "Tanggal acara tidak valid." }

            val now = System.currentTimeMillis()
            val period = PaymentPeriod(
                id = UUID.randomUUID().toString(),
                arisanId = arisanId,
                periodNumber = periodNumber,
                title = trimmedTitle,
                eventLocation = trimmedLocation,
                dueDateMillis = dueDateMillis,
                contributionAmount = contributionAmount,
                kasAmount = kasAmount,
                completed = false,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
            dao.insertPeriodAndAdvanceGroup(period)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePeriod(
        periodId: String,
        title: String,
        eventLocation: String,
        dueDateMillis: Long,
        contributionAmount: Long,
        kasAmount: Long,
        completed: Boolean,
    ): Result<Unit> {
        val trimmedTitle = title.trim()
        val trimmedLocation = eventLocation.trim()
        return try {
            require(periodId.isNotBlank()) { "ID jadwal tidak valid." }
            require(trimmedTitle.length in 2..80) { "Judul jadwal harus 2–80 karakter." }
            require(trimmedLocation.length <= 100) { "Nama tempat acara maksimal 100 karakter." }
            require(contributionAmount in 1L..1_000_000_000L) { "Nominal uang arisan tidak valid." }
            require(kasAmount in 0L..1_000_000_000L) { "Nominal uang kas tidak valid." }
            require(dueDateMillis >= 0L) { "Tanggal acara tidak valid." }

            val existing = dao.getPeriodById(periodId) ?: error("Jadwal tidak ditemukan.")
            dao.updatePeriod(
                existing.copy(
                    title = trimmedTitle,
                    eventLocation = trimmedLocation,
                    dueDateMillis = dueDateMillis,
                    contributionAmount = contributionAmount,
                    kasAmount = kasAmount,
                    completed = completed,
                    updatedAtMillis = System.currentTimeMillis(),
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePeriod(arisanId: String, periodId: String): Result<Unit> {
        return try {
            require(arisanId.isNotBlank() && periodId.isNotBlank()) { "Data jadwal tidak valid." }
            dao.deletePeriodById(arisanId, periodId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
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
        return try {
            require(arisanId.isNotBlank() && period.id.isNotBlank() && member.id.isNotBlank()) {
                "Data pembayaran tidak lengkap."
            }
            require(period.contributionAmount in 1L..1_000_000_000L) { "Nominal uang arisan tidak valid." }

            val now = System.currentTimeMillis()
            val safeMemberName = member.name.trim().take(50)
            val existing = dao.getPaymentById(paymentId)
            val updated = existing?.copy(
                paid = targetPaid,
                amount = period.contributionAmount,
                memberName = safeMemberName,
                updatedAtMillis = now,
            ) ?: MemberPayment(
                id = paymentId,
                arisanId = arisanId,
                periodId = period.id,
                memberId = member.id,
                memberName = safeMemberName,
                amount = period.contributionAmount,
                paid = targetPaid,
                kasAmount = period.kasAmount,
                kasPaid = false,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
            dao.upsertPayment(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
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
        return try {
            require(arisanId.isNotBlank() && period.id.isNotBlank() && member.id.isNotBlank()) {
                "Data pembayaran kas tidak lengkap."
            }
            require(period.kasAmount in 0L..1_000_000_000L) { "Nominal uang kas tidak valid." }

            val now = System.currentTimeMillis()
            val safeMemberName = member.name.trim().take(50)
            val existing = dao.getPaymentById(paymentId)
            val updated = existing?.copy(
                kasPaid = targetKasPaid,
                kasAmount = period.kasAmount,
                memberName = safeMemberName,
                updatedAtMillis = now,
            ) ?: MemberPayment(
                id = paymentId,
                arisanId = arisanId,
                periodId = period.id,
                memberId = member.id,
                memberName = safeMemberName,
                amount = period.contributionAmount,
                paid = false,
                kasAmount = period.kasAmount,
                kasPaid = targetKasPaid,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
            dao.upsertPayment(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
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
        return try {
            require(arisanId.isNotBlank()) { "ID grup tidak valid." }
            require(trimmedTitle.length in 2..80) { "Keterangan transaksi kas harus 2–80 karakter." }
            require(trimmedNote.length <= 200) { "Catatan maksimal 200 karakter." }
            require(amount in 1L..1_000_000_000L) { "Nominal transaksi kas harus lebih dari Rp 0." }
            require(dateMillis >= 0L) { "Tanggal tidak valid." }

            val now = System.currentTimeMillis()
            dao.insertKasTransaction(
                KasTransaction(
                    id = UUID.randomUUID().toString(),
                    arisanId = arisanId,
                    type = type.name,
                    title = trimmedTitle,
                    note = trimmedNote,
                    amount = amount,
                    dateMillis = dateMillis,
                    createdAtMillis = now,
                    updatedAtMillis = now,
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteKasTransaction(arisanId: String, txId: String): Result<Unit> {
        return try {
            require(arisanId.isNotBlank() && txId.isNotBlank()) { "Data transaksi tidak valid." }
            dao.deleteKasTransactionById(arisanId, txId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
