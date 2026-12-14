package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.model.Booking
import com.example.data.model.ClientRecord
import com.example.data.model.EquipmentItem
import com.example.data.model.FinanceTransaction
import com.example.data.model.StudioRoom

@Database(
    entities = [
        Booking::class,
        StudioRoom::class,
        EquipmentItem::class,
        ClientRecord::class,
        FinanceTransaction::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(StudioTypeConverters::class)
abstract class StudioDatabase : RoomDatabase() {
    abstract fun studioDao(): StudioDao

    companion object {
        @Volatile
        private var INSTANCE: StudioDatabase? = null

        fun getInstance(context: Context): StudioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudioDatabase::class.java,
                    "studioflow.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
