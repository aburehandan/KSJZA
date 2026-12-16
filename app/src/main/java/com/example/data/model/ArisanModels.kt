package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ArisanFrequency(val label: String, val daysInterval: Int) {
    MINGGUAN("Mingguan", 7),
    DUA_MINGGUAN("2 Mingguan", 14),
    BULANAN("Bulanan", 30);

    companion object {
        fun fromRaw(raw: String): ArisanFrequency =
            entries.firstOrNull { it.name == raw } ?: BULANAN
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

@Entity(tableName = "arisan_groups")
data class ArisanGroup(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val contributionAmount: Long = 0L,
    val kasAmount: Long = 0L,
    val frequency: String = ArisanFrequency.BULANAN.name,
    val currentPeriod: Long = 1L,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    fun frequencyEnum(): ArisanFrequency = ArisanFrequency.fromRaw(frequency)
}

@Entity(
    tableName = "arisan_members",
    foreignKeys = [
        ForeignKey(
            entity = ArisanGroup::class,
            parentColumns = ["id"],
            childColumns = ["arisanId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["arisanId"])],
)
data class ArisanMember(
    @PrimaryKey val id: String,
    val arisanId: String,
    val name: String,
    val phone: String = "",
    val active: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "payment_periods",
    foreignKeys = [
        ForeignKey(
            entity = ArisanGroup::class,
            parentColumns = ["id"],
            childColumns = ["arisanId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["arisanId"])],
)
data class PaymentPeriod(
    @PrimaryKey val id: String,
    val arisanId: String,
    val periodNumber: Long = 1L,
    val title: String,
    val eventLocation: String = "",
    val dueDateMillis: Long = 0L,
    val contributionAmount: Long = 0L,
    val kasAmount: Long = 0L,
    val completed: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    fun statusLabel(): String = if (completed) "Selesai" else "Terjadwal"
}

@Entity(
    tableName = "member_payments",
    foreignKeys = [
        ForeignKey(
            entity = ArisanGroup::class,
            parentColumns = ["id"],
            childColumns = ["arisanId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PaymentPeriod::class,
            parentColumns = ["id"],
            childColumns = ["periodId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ArisanMember::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["arisanId"]),
        Index(value = ["periodId"]),
        Index(value = ["memberId"]),
    ],
)
data class MemberPayment(
    @PrimaryKey val id: String,
    val arisanId: String,
    val periodId: String,
    val memberId: String,
    val memberName: String,
    val amount: Long = 0L,
    val paid: Boolean = false,
    val kasAmount: Long = 0L,
    val kasPaid: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "kas_transactions",
    foreignKeys = [
        ForeignKey(
            entity = ArisanGroup::class,
            parentColumns = ["id"],
            childColumns = ["arisanId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["arisanId"])],
)
data class KasTransaction(
    @PrimaryKey val id: String,
    val arisanId: String,
    val type: String = KasTransactionType.INCOME.name,
    val title: String,
    val note: String = "",
    val amount: Long = 0L,
    val dateMillis: Long = System.currentTimeMillis(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    fun typeEnum(): KasTransactionType = KasTransactionType.fromRaw(type)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
