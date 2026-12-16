package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ArisanGroup
import com.example.data.model.ArisanMember
import com.example.data.model.KasTransaction
import com.example.data.model.MemberPayment
import com.example.data.model.PaymentPeriod

@Database(
    entities = [
        ArisanGroup::class,
        ArisanMember::class,
        PaymentPeriod::class,
        MemberPayment::class,
        KasTransaction::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class KsjzaDatabase : RoomDatabase() {
    abstract fun ksjzaDao(): KsjzaDao

    companion object {
        @Volatile
        private var INSTANCE: KsjzaDatabase? = null

        fun getInstance(context: Context): KsjzaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KsjzaDatabase::class.java,
                    "ksjza_offline.db",
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
