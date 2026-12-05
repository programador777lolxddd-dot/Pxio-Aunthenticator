package com.example.data

import com.example.totp.Base32Codec
import com.example.totp.OtpAuthParseResult
import com.example.totp.OtpAuthUriParser
import com.example.totp.TotpAlgorithm
import kotlin.math.abs
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class TotpBackupAccount(
  val issuer: String,
  val accountName: String,
  val secret: String,
  val algorithm: String = "SHA1",
  val digits: Int = 6,
  val period: Int = 30,
  val colorIndex: Int = 0,
  val isPinned: Boolean = false,
)

@Serializable
data class TotpBackupPayload(
  val app: String = "Pxio Auntenticator",
  val version: Int = 1,
  val exportedAt: Long = System.currentTimeMillis(),
  val accounts: List<TotpBackupAccount>,
)

class TotpRepository(private val dao: TotpAccountDao) {
  private val json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
  }

  val accounts: Flow<List<TotpAccountEntity>> = dao.observeAllAccounts()

  suspend fun addAccount(
    issuer: String,
    accountName: String,
    secret: String,
    algorithm: TotpAlgorithm = TotpAlgorithm.SHA1,
    digits: Int = 6,
    period: Int = 30,
    colorIndex: Int = defaultColorIndex(issuer),
  ): Long {
    val cleanIssuer = issuer.trim().ifBlank { "Servicio" }
    val cleanAccount = accountName.trim().ifBlank { "Cuenta" }
    val normalizedSecret = Base32Codec.normalize(secret)
    val entity = TotpAccountEntity(
      issuer = cleanIssuer,
      accountName = cleanAccount,
      secret = normalizedSecret,
      algorithm = algorithm.uriParam,
      digits = digits.coerceIn(6, 8),
      period = period.coerceIn(10, 120),
      colorIndex = colorIndex,
    )
    return dao.insertAccount(entity)
  }

  suspend fun updateAccount(account: TotpAccountEntity) {
    dao.updateAccount(
      account.copy(
        issuer = account.issuer.trim().ifBlank { "Servicio" },
        accountName = account.accountName.trim().ifBlank { "Cuenta" },
        secret = Base32Codec.normalize(account.secret),
      )
    )
  }

  suspend fun togglePinned(id: Long, currentPinned: Boolean) {
    dao.setPinned(id, !currentPinned)
  }

  suspend fun deleteAccount(id: Long) {
    dao.deleteById(id)
  }

  suspend fun exportAsJson(): String {
    val list = dao.getAllAccountsOnce()
    val payload = TotpBackupPayload(
      accounts = list.map { entity ->
        TotpBackupAccount(
          issuer = entity.issuer,
          accountName = entity.accountName,
          secret = entity.secret,
          algorithm = entity.algorithm,
          digits = entity.digits,
          period = entity.period,
          colorIndex = entity.colorIndex,
          isPinned = entity.isPinned,
        )
      }
    )
    return json.encodeToString(payload)
  }

  suspend fun importFromText(rawContent: String): Result<Int> = runCatching {
    val trimmed = rawContent.trim()
    require(trimmed.isNotEmpty()) { "El archivo de respaldo está vacío." }

    val existingKeys = dao.getAllAccountsOnce()
      .map { "${it.issuer.lowercase()}|${it.accountName.lowercase()}|${it.secret}" }
      .toMutableSet()

    val toInsert = mutableListOf<TotpAccountEntity>()

    if (trimmed.startsWith("{")) {
      val payload = json.decodeFromString<TotpBackupPayload>(trimmed)
      for (item in payload.accounts) {
        if (!Base32Codec.isValid(item.secret)) continue
        val normSecret = Base32Codec.normalize(item.secret)
        val key = "${item.issuer.trim().lowercase()}|${item.accountName.trim().lowercase()}|$normSecret"
        if (existingKeys.add(key)) {
          toInsert.add(
            TotpAccountEntity(
              issuer = item.issuer.trim().ifBlank { "Servicio" },
              accountName = item.accountName.trim().ifBlank { "Cuenta" },
              secret = normSecret,
              algorithm = TotpAlgorithm.fromString(item.algorithm).uriParam,
              digits = item.digits.coerceIn(6, 8),
              period = item.period.coerceIn(10, 120),
              colorIndex = item.colorIndex,
              isPinned = item.isPinned,
            )
          )
        }
      }
    } else {
      val lines = trimmed.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }
      for (line in lines) {
        when (val parsed = OtpAuthUriParser.parse(line)) {
          is OtpAuthParseResult.Success -> {
            val d = parsed.data
            val key = "${d.issuer.lowercase()}|${d.accountName.lowercase()}|${d.secret}"
            if (existingKeys.add(key)) {
              toInsert.add(
                TotpAccountEntity(
                  issuer = d.issuer,
                  accountName = d.accountName,
                  secret = d.secret,
                  algorithm = d.algorithm.uriParam,
                  digits = d.digits,
                  period = d.period,
                  colorIndex = defaultColorIndex(d.issuer),
                )
              )
            }
          }
          is OtpAuthParseResult.Error -> Unit
        }
      }
    }

    require(toInsert.isNotEmpty()) { "No se encontraron cuentas nuevas válidas en el archivo." }
    dao.insertAll(toInsert)
    toInsert.size
  }

  companion object {
    fun defaultColorIndex(issuer: String): Int {
      return abs(issuer.trim().lowercase().hashCode()) % 6
    }
  }
}
