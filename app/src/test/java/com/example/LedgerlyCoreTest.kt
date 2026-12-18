package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.ExcelWorkbookGenerator
import com.example.data.export.ResendEmailService
import com.example.data.local.PinHasher
import com.example.data.local.TransactionEntity
import com.example.data.sms.SmsInboxScanner
import com.example.util.Formatters
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LedgerlyCoreTest {

  @Test
  fun `pin hasher produces deterministic salted sha256`() {
    val hash1 = PinHasher.hash("1234")
    val hash2 = PinHasher.hash("1234")
    assertEquals(hash1, hash2)
    assertEquals(64, hash1.length)
  }

  @Test
  fun `formatters formats indian currency and initials`() {
    assertEquals("₹85,000", Formatters.formatInr(85000.0))
    assertEquals("+₹3,450", Formatters.formatSignedInr(3450.0, isCredit = true))
    assertEquals("-₹1,240", Formatters.formatSignedInr(1240.0, isCredit = false))
    assertEquals("AM", Formatters.initialsFromName("Aarav Mehta"))
  }

  @Test
  fun `sms parser extracts debit and credit bank alerts and skips otp`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val scanner = SmsInboxScanner(context)

    val debit = scanner.parseTransactionSms(
      sender = "HDFCBK",
      body = "Rs.1240.00 debited from A/c XX4812 at Swiggy Instamart.",
      timestampMillis = 1766050000000L,
    )
    assertNotNull(debit)
    assertEquals("debit", debit?.type)
    assertEquals(1240.0, debit?.amount ?: 0.0, 0.01)
    assertEquals("HDFC Bank", debit?.bank)

    val credit = scanner.parseTransactionSms(
      sender = "ICICIB",
      body = "Acct XX9031 credited with INR 3,450.00. Info: ACH-DIVIDEND.",
      timestampMillis = 1766050000000L,
    )
    assertNotNull(credit)
    assertEquals("credit", credit?.type)
    assertEquals(3450.0, credit?.amount ?: 0.0, 0.01)

    val otp = scanner.parseTransactionSms(
      sender = "HDFCBK",
      body = "Your OTP is 491203 for login.",
      timestampMillis = 1766050000000L,
    )
    assertNull(otp)
    assertTrue(debit!!.signatureHash.isNotBlank())
  }

  @Test
  fun `excel generator creates valid xlsx zip with escaped xml and totals`() {
    val txs = listOf(
      TransactionEntity(
        id = "t1",
        name = "Client & Co <Design>",
        type = "credit",
        amount = 10000.0,
        date = "2026-12-18",
        time = "09:30",
        note = "Invoice #1",
      ),
      TransactionEntity(
        id = "t2",
        name = "Cloud Hosting",
        type = "debit",
        amount = 1500.5,
        date = "2026-12-18",
        time = "11:00",
        note = "Monthly plan",
      ),
    )

    val bytes = ExcelWorkbookGenerator.generateTransactionsXlsx(
      accountHolderName = "Aarav & Priya",
      periodLabel = "This Month",
      transactions = txs,
    )

    val entries = mutableMapOf<String, String>()
    ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
      var entry = zip.nextEntry
      while (entry != null) {
        entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
        zip.closeEntry()
        entry = zip.nextEntry
      }
    }

    assertTrue(entries.containsKey("[Content_Types].xml"))
    assertTrue(entries.containsKey("xl/workbook.xml"))
    assertTrue(entries.containsKey("xl/styles.xml"))
    val sheetXml = entries["xl/worksheets/sheet1.xml"]
    assertNotNull(sheetXml)
    assertTrue(sheetXml!!.contains("Aarav &amp; Priya"))
    assertTrue(sheetXml.contains("Client &amp; Co &lt;Design&gt;"))
    assertTrue(sheetXml.contains("<v>10000.00</v>"))
    assertTrue(sheetXml.contains("<v>1500.50</v>"))
    assertTrue(sheetXml.contains("<v>8499.50</v>"))
  }

  @Test
  fun `email regex validates standard emails and rejects invalid ones`() {
    assertTrue(ResendEmailService.EMAIL_REGEX.matches("aarav.mehta+ledger@example.com"))
    assertFalse(ResendEmailService.EMAIL_REGEX.matches("not-an-email"))
    assertFalse(ResendEmailService.EMAIL_REGEX.matches("aarav@"))
  }

  @Test
  fun `ledger vault json serializes and deserializes profile and transactions`() {
    val tx = TransactionEntity(
      id = "tx-10",
      userId = "uid-123",
      name = "Groceries",
      type = "debit",
      amount = 420.5,
      date = "2026-12-18",
      time = "18:30",
      note = "Fresh market",
      createdAt = 1000L,
      updatedAt = 2000L,
    )
    val vault = com.example.data.remote.LedgerVault(
      profile = com.example.data.local.UserProfileState(
        id = "uid-123",
        userId = "uid-123",
        fullName = "Aarav Mehta",
        email = "aarav@example.com",
        pinHash = PinHasher.hash("5678"),
        pinLength = 4,
        hideBalanceByDefault = true,
        seededInitialData = true,
      ),
      transactions = listOf(tx),
      smsMessages = emptyList(),
      vaultUpdatedAtMillis = 9999L,
    )

    val decoded = com.example.data.remote.LedgerVault.fromJsonString(vault.toJsonString())
    assertEquals("Aarav Mehta", decoded.profile.fullName)
    assertEquals("aarav@example.com", decoded.profile.email)
    assertTrue(decoded.profile.hideBalanceByDefault)
    assertEquals(1, decoded.transactions.size)
    assertEquals("Groceries", decoded.transactions.first().name)
    assertEquals(420.5, decoded.transactions.first().amount, 0.001)
    assertEquals(9999L, decoded.vaultUpdatedAtMillis)
  }

  @Test
  fun `resend api key store persists user key and resolves override before placeholder`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = com.example.data.local.ResendApiKeyStore(context)
    store.clearApiKey()
    assertFalse(store.hasApiKey())
    assertNull(ResendEmailService.resolveApiKey(store.getApiKey(), "YOUR_RESEND_API_KEY"))

    store.setApiKey("  re_user_custom_123456  ")
    assertTrue(store.hasApiKey())
    assertEquals("re_user_custom_123456", store.getApiKey())
    assertEquals(
      "re_user_custom_123456",
      ResendEmailService.resolveApiKey(store.getApiKey(), "re_fallback_ignored"),
    )

    store.clearApiKey()
    assertFalse(store.hasApiKey())
  }
}
