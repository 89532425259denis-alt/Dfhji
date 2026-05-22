package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_kv")
data class KeyValueEntity(
    @PrimaryKey val key: String,
    val value: String,
    val isPendingSync: Boolean = false
)

@Dao
interface KeyValueDao {
    @Query("SELECT * FROM local_kv WHERE `key` = :key")
    suspend fun getByKey(key: String): KeyValueEntity?

    @Query("SELECT * FROM local_kv")
    fun getAllFlow(): Flow<List<KeyValueEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: KeyValueEntity)

    @Query("UPDATE local_kv SET isPendingSync = :isPending WHERE `key` = :key")
    suspend fun setPendingSync(key: String, isPending: Boolean)

    @Query("DELETE FROM local_kv WHERE `key` = :key")
    suspend fun deleteByKey(key: String)

    @Query("DELETE FROM local_kv")
    suspend fun clearAll()
}

@Database(entities = [KeyValueEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun keyValueDao(): KeyValueDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "devo_works_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
