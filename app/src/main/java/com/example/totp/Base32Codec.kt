package com.example.totp

object Base32Codec {
  private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

  fun normalize(input: String): String =
    input.trim()
      .replace(" ", "")
      .replace("-", "")
      .uppercase()

  fun isValid(input: String): Boolean {
    val clean = normalize(input).trimEnd('=')
    if (clean.isEmpty()) return false
    return clean.all { it in ALPHABET } && runCatching { decode(input) }.isSuccess
  }

  fun decode(input: String): ByteArray {
    val clean = normalize(input).trimEnd('=')
    require(clean.isNotEmpty()) { "La clave secreta Base32 está vacía." }

    val output = ArrayList<Byte>((clean.length * 5) / 8)
    var buffer = 0
    var bitsLeft = 0

    for (ch in clean) {
      val value = ALPHABET.indexOf(ch)
      require(value >= 0) { "Carácter Base32 inválido: '$ch'" }
      buffer = (buffer shl 5) or value
      bitsLeft += 5
      if (bitsLeft >= 8) {
        bitsLeft -= 8
        output.add(((buffer ushr bitsLeft) and 0xFF).toByte())
      }
    }

    require(output.isNotEmpty()) { "La clave secreta es demasiado corta." }
    return output.toByteArray()
  }
}
