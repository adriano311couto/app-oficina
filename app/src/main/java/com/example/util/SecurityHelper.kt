package com.example.util

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

object SecurityHelper {
  private val random = SecureRandom()

  fun generateSalt(): String {
    val bytes = ByteArray(16)
    random.nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
  }

  fun hashPassword(password: String, salt: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val input = "$salt:$password".toByteArray(Charsets.UTF_8)
    val hashed = digest.digest(input)
    return Base64.encodeToString(hashed, Base64.NO_WRAP)
  }

  fun verifyPassword(password: String, salt: String, expectedHash: String): Boolean {
    val computed = hashPassword(password, salt)
    return MessageDigest.isEqual(
      computed.toByteArray(Charsets.UTF_8),
      expectedHash.toByteArray(Charsets.UTF_8)
    )
  }

  fun generateTempPassword(length: Int = 8): String {
    val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    val lower = "abcdefghjkmnpqrstuvwxyz"
    val digits = "23456789"
    val symbols = "@#!"
    val all = upper + lower + digits
    val chars = mutableListOf(
      upper[random.nextInt(upper.length)],
      lower[random.nextInt(lower.length)],
      digits[random.nextInt(digits.length)],
      symbols[random.nextInt(symbols.length)]
    )
    while (chars.size < length.coerceAtLeast(6)) {
      chars.add(all[random.nextInt(all.length)])
    }
    chars.shuffle(random)
    return chars.joinToString("")
  }

  fun deviceDisplayName(): String {
    val manufacturer = android.os.Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }
    val model = android.os.Build.MODEL.orEmpty()
    val os = "Android ${android.os.Build.VERSION.RELEASE ?: ""}".trim()
    return "$manufacturer $model ($os)".trim()
  }
}
