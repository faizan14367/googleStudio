package com.example.data.local

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorite_names")
data class BabyNameEntity(
    @PrimaryKey val name: String,
    val meaning: String,
    val gender: String,
    val origin: String,
    val religion: String,
    val style: String,
    val rashi: String,
    val nakshatra: String,
    val numerology: Int,
    val pronunciation: String,
    val notes: String? = null,
    val savedAt: Long = System.currentTimeMillis()
)

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorite_names ORDER BY savedAt DESC")
    fun getAllFavorites(): Flow<List<BabyNameEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(nameObj: BabyNameEntity)

    @Delete
    suspend fun deleteFavorite(nameObj: BabyNameEntity)

    @Query("SELECT EXISTS(SELECT * FROM favorite_names WHERE name = :name)")
    suspend fun isFavorite(name: String): Boolean

    @Query("DELETE FROM favorite_names WHERE name = :name")
    suspend fun deleteByName(name: String)
}

@Database(entities = [BabyNameEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
}

object DatabaseProvider {
    @Volatile
    private var instance: AppDatabase? = null

    fun getDatabase(context: Context): AppDatabase {
        return instance ?: synchronized(this) {
            val db = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "namkaran_db"
            )
            .fallbackToDestructiveMigration()
            .build()
            instance = db
            db
        }
    }
}
