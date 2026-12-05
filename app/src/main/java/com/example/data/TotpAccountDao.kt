package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TotpAccountDao {
  @Query("SELECT * FROM totp_accounts ORDER BY isPinned DESC, issuer COLLATE NOCASE ASC, createdAt DESC")
  fun observeAllAccounts(): Flow<List<TotpAccountEntity>>

  @Query("SELECT * FROM totp_accounts ORDER BY isPinned DESC, issuer COLLATE NOCASE ASC")
  suspend fun getAllAccountsOnce(): List<TotpAccountEntity>

  @Query("SELECT * FROM totp_accounts WHERE id = :id LIMIT 1")
  suspend fun getAccountById(id: Long): TotpAccountEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAccount(account: TotpAccountEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(accounts: List<TotpAccountEntity>)

  @Update
  suspend fun updateAccount(account: TotpAccountEntity)

  @Query("UPDATE totp_accounts SET isPinned = :pinned WHERE id = :id")
  suspend fun setPinned(id: Long, pinned: Boolean)

  @Query("DELETE FROM totp_accounts WHERE id = :id")
  suspend fun deleteById(id: Long)
}
