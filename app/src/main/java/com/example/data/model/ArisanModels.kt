package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ArisanFrequency(val label: String, val daysInterval: Int) {
    MINGGUAN("Mingguan", 7),
    DUA_MINGGUAN("2 Mingguan", 14),
    BULANAN("Bulanan", 30);

    companion object {
        fun fromRaw(raw: String): ArisanFrequency =
            entries.firstOrNull { it.name == raw } ?: BULANAN
    }
}

enum class PeriodStatus(val label: String) {
    OPEN("Menunggu Undian"),
    DRAWN("Sudah Diundi");

    companion object {
        fun fromRaw(raw: String): PeriodStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class KasTransactionType(val label: String) {
    INCOME("Pemasukan Kas"),
    EXPENSE("Pengeluaran Kas");

    companion object {
        fun fromRaw(raw: String): KasTransactionType =
            entries.firstOrNull { it.name == raw } ?: INCOME
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ArisanGroup(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val contributionAmount: Long = 0L,
    val kasAmount: Long = 0L,
    val frequency: String = ArisanFrequency.BULANAN.name,
    val currentCycle: Long = 1L,
    val currentPeriod: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun frequencyEnum(): ArisanFrequency = ArisanFrequency.fromRaw(frequency)
}

@Keep
@IgnoreExtraProperties
data class ArisanMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val arisanId: String = "",
    val name: String = "",
    val phone: String = "",
    val hasWonInCycle: Boolean = false,
    val wonPeriod: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PaymentPeriod(
    @DocumentId val id: String = "",
    val userId: String = "",
    val arisanId: String = "",
    val periodNumber: Long = 1L,
    val cycleNumber: Long = 1L,
    val title: String = "",
    val dueDateMillis: Long = 0L,
    val contributionAmount: Long = 0L,
    val kasAmount: Long = 0L,
    val status: String = PeriodStatus.OPEN.name,
    val winnerMemberId: String = "",
    val winnerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun statusEnum(): PeriodStatus = PeriodStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class MemberPayment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val arisanId: String = "",
    val periodId: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val amount: Long = 0L,
    val paid: Boolean = false,
    val kasAmount: Long = 0L,
    val kasPaid: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class KasTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val arisanId: String = "",
    val type: String = KasTransactionType.INCOME.name,
    val title: String = "",
    val note: String = "",
    val amount: Long = 0L,
    val dateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun typeEnum(): KasTransactionType = KasTransactionType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class DrawHistory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val arisanId: String = "",
    val periodId: String = "",
    val periodNumber: Long = 1L,
    val cycleNumber: Long = 1L,
    val winnerMemberId: String = "",
    val winnerName: String = "",
    val prizeAmount: Long = 0L,
    val eligibleCount: Long = 1L,
    val candidateSummary: String = "",
    val auditHash: String = "",
    @ServerTimestamp val drawnAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
