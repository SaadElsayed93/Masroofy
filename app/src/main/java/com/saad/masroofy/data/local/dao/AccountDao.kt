package com.saad.masroofy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.saad.masroofy.data.local.entities.FinancialAccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM financial_accounts WHERE isArchived = 0 ORDER BY createdAt ASC")
    fun observeActiveAccounts(): Flow<List<FinancialAccountEntity>>

    @Query("SELECT * FROM financial_accounts WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<FinancialAccountEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: FinancialAccountEntity)

    @Update
    suspend fun update(account: FinancialAccountEntity)

    @Query("UPDATE financial_accounts SET isArchived = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun archive(id: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM financial_accounts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM financial_accounts")
    suspend fun deleteAll()
}
