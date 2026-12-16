package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.ArisanGroup
import com.example.data.model.ArisanMember
import com.example.data.model.KasTransaction
import com.example.data.model.MemberPayment
import com.example.data.model.PaymentPeriod
import kotlinx.coroutines.flow.Flow

@Dao
interface KsjzaDao {
    @Query("SELECT * FROM arisan_groups ORDER BY createdAtMillis DESC")
    fun observeArisans(): Flow<List<ArisanGroup>>

    @Query("SELECT * FROM arisan_groups WHERE id = :arisanId LIMIT 1")
    suspend fun getArisanById(arisanId: String): ArisanGroup?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArisan(group: ArisanGroup)

    @Update
    suspend fun updateArisan(group: ArisanGroup)

    @Query("DELETE FROM arisan_groups WHERE id = :arisanId")
    suspend fun deleteArisanById(arisanId: String)

    @Query("SELECT * FROM arisan_members WHERE arisanId = :arisanId ORDER BY LOWER(name) ASC")
    fun observeMembers(arisanId: String): Flow<List<ArisanMember>>

    @Query("SELECT * FROM arisan_members WHERE id = :memberId LIMIT 1")
    suspend fun getMemberById(memberId: String): ArisanMember?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: ArisanMember)

    @Update
    suspend fun updateMember(member: ArisanMember)

    @Query("DELETE FROM arisan_members WHERE id = :memberId AND arisanId = :arisanId")
    suspend fun deleteMemberById(arisanId: String, memberId: String)

    @Query("SELECT * FROM payment_periods WHERE arisanId = :arisanId ORDER BY periodNumber DESC")
    fun observePeriods(arisanId: String): Flow<List<PaymentPeriod>>

    @Query("SELECT * FROM payment_periods WHERE id = :periodId LIMIT 1")
    suspend fun getPeriodById(periodId: String): PaymentPeriod?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeriod(period: PaymentPeriod)

    @Update
    suspend fun updatePeriod(period: PaymentPeriod)

    @Query("DELETE FROM payment_periods WHERE id = :periodId AND arisanId = :arisanId")
    suspend fun deletePeriodById(arisanId: String, periodId: String)

    @Query("SELECT * FROM member_payments WHERE arisanId = :arisanId")
    fun observePayments(arisanId: String): Flow<List<MemberPayment>>

    @Query("SELECT * FROM member_payments WHERE id = :paymentId LIMIT 1")
    suspend fun getPaymentById(paymentId: String): MemberPayment?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayment(payment: MemberPayment)

    @Query("SELECT * FROM kas_transactions WHERE arisanId = :arisanId ORDER BY dateMillis DESC, createdAtMillis DESC")
    fun observeKasTransactions(arisanId: String): Flow<List<KasTransaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKasTransaction(tx: KasTransaction)

    @Query("DELETE FROM kas_transactions WHERE id = :txId AND arisanId = :arisanId")
    suspend fun deleteKasTransactionById(arisanId: String, txId: String)

    @Transaction
    suspend fun createGroupWithFirstPeriod(group: ArisanGroup, period: PaymentPeriod) {
        insertArisan(group)
        insertPeriod(period)
    }

    @Transaction
    suspend fun insertPeriodAndAdvanceGroup(period: PaymentPeriod) {
        insertPeriod(period)
        val group = getArisanById(period.arisanId)
        if (group != null && period.periodNumber > group.currentPeriod) {
            updateArisan(
                group.copy(
                    currentPeriod = period.periodNumber,
                    updatedAtMillis = System.currentTimeMillis(),
                )
            )
        }
    }
}
