package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FamilyMemberEntity::class,
        MedicineEntity::class,
        DoseLogEntity::class,
        DoctorAppointmentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DoseyDatabase : RoomDatabase() {
    abstract fun doseyDao(): DoseyDao

    companion object {
        @Volatile
        private var INSTANCE: DoseyDatabase? = null

        fun getInstance(context: Context): DoseyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DoseyDatabase::class.java,
                    "dosey_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
