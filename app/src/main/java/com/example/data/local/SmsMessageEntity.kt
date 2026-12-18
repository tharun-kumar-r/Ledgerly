package com.example.data.local

enum class SmsStatus(val value: String) {
  PENDING("PENDING"),
  CONFIRMED("CONFIRMED"),
  IGNORED("IGNORED"),
}

data class SmsMessageEntity(
  val id: String = "",
  val userId: String = "",
  val bank: String = "",
  val name: String = "",
  val type: String = TransactionType.DEBIT.value,
  val amount: Double = 0.0,
  val date: String = "",
  val time: String = "",
  val rawBody: String = "",
  val status: String = SmsStatus.PENDING.value,
  val signatureHash: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)
