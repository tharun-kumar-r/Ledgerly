package com.example.data.local

import java.security.MessageDigest

object PinHasher {
  fun hash(pin: String): String {
    val salted = "ledgerly-salt:$pin".toByteArray(Charsets.UTF_8)
    val digest = MessageDigest.getInstance("SHA-256").digest(salted)
    return digest.joinToString("") { "%02x".format(it) }
  }
}

data class UserProfileState(
  val id: String = "",
  val userId: String = "",
  val fullName: String = "Ledgerly User",
  val email: String = "",
  val pinHash: String = PinHasher.hash("1234"),
  val pinLength: Int = 4,
  val hideBalanceByDefault: Boolean = false,
  val seededInitialData: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)
