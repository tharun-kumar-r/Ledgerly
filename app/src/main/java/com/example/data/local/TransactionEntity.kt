package com.example.data.local

enum class TransactionType(val value: String) {
  CREDIT("credit"),
  DEBIT("debit");

  companion object {
    fun fromString(raw: String): TransactionType =
      if (raw.equals("credit", ignoreCase = true)) CREDIT else DEBIT
  }
}

data class TransactionEntity(
  val id: String = "",
  val userId: String = "",
  val name: String = "",
  val type: String = TransactionType.DEBIT.value,
  val amount: Double = 0.0,
  val date: String = "",
  val time: String = "",
  val note: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)
