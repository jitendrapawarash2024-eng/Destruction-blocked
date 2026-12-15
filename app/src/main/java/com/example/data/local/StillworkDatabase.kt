package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.model.AppCategory
import com.example.data.model.AppControlRule
import com.example.data.model.BlockMode
import com.example.data.model.DailyFocusStats
import com.example.data.model.WorkSchedule

class StillworkConverters {
    @TypeConverter
    fun fromBlockMode(value: BlockMode): String = value.name

    @TypeConverter
    fun toBlockMode(value: String): BlockMode =
        runCatching { BlockMode.valueOf(value) }.getOrDefault(BlockMode.ALLOW)

    @TypeConverter
    fun fromAppCategory(value: AppCategory): String = value.name

    @TypeConverter
    fun toAppCategory(value: String): AppCategory =
        runCatching { AppCategory.valueOf(value) }.getOrDefault(AppCategory.OTHER)
}

@Database(
    entities = [AppControlRule::class, WorkSchedule::class, DailyFocusStats::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(StillworkConverters::class)
abstract class StillworkDatabase : RoomDatabase() {
    abstract fun stillworkDao(): StillworkDao

    companion object {
        @Volatile
        private var INSTANCE: StillworkDatabase? = null

        fun getInstance(context: Context): StillworkDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StillworkDatabase::class.java,
                    "stillwork.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
