package com.yashtony.vaultline.data.local

import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.RoomDatabase
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "transactions_cache")
data class TransactionEntity(
    @PrimaryKey val id: Long,
    val accountNumber: String,
    val type:          String,
    val category:      String?,
    val description:   String?,
    val amountMinor:   Long,
    val balanceAfterMinor: Long,
    val currency:      String,
    val reference:     String?,
    val createdAt:     String
)

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions_cache WHERE accountNumber = :accountNumber ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecent(accountNumber: String, limit: Int = 50): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<TransactionEntity>)

    @Query("DELETE FROM transactions_cache WHERE accountNumber = :accountNumber")
    suspend fun clearForAccount(accountNumber: String)
}

@Database(
    entities = [TransactionEntity::class],
    version  = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
}
