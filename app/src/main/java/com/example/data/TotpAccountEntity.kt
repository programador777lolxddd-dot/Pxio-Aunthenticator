package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.totp.TotpAlgorithm

@Entity(tableName = "totp_accounts")
data class TotpAccountEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val issuer: String,
  val accountName: String,
  val secret: String,
  val algorithm: String = TotpAlgorithm.SHA1.uriParam,
  val digits: Int = 6,
  val period: Int = 30,
  val colorIndex: Int = 0,
  val isPinned: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
) {
  val totpAlgorithm: TotpAlgorithm
    get() = TotpAlgorithm.fromString(algorithm)
}
