package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.ExcelWorkbookGenerator
import com.example.data.export.ResendEmailService
import com.example.data.local.AppCurrency
import com.example.data.local.PinHasher
import com.example.data.local.SmsMessageEntity
import com.example.data.local.TransactionEntity
import com.example.data.sms.SmsInboxScanner
import com.example.util.Formatters
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LedgerlyTheme
import com.example.ui.viewmodel.TransactionDraft
import com.example.ui.viewmodel.TransactionsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LedgerlyCoreTest {

  @get:Rule
  val composeRule = createComposeRule()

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
  fun `formatters supports multiple currencies and masked symbols`() {
    assertEquals("$1,250.5", Formatters.formatCurrency(1250.5, AppCurrency.USD, includeDecimalsIfNeeded = true))
    assertEquals("$1,251", Formatters.formatCurrency(1250.5, AppCurrency.USD))
    assertEquals("+$45.25", Formatters.formatSignedCurrency(45.25, isCredit = true, currency = AppCurrency.USD))
    assertEquals("-¥12,500", Formatters.formatSignedCurrency(12500.0, isCredit = false, currency = AppCurrency.JPY))
    assertEquals("$ ••••••", Formatters.maskedBalance(AppCurrency.USD))
    assertEquals("€ ••••••", Formatters.maskedBalance(AppCurrency.EUR))
    assertEquals(AppCurrency.AED, AppCurrency.fromCode("aed"))
    assertEquals(AppCurrency.INR, AppCurrency.fromCode("UNKNOWN"))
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

    val usdDebit = scanner.parseTransactionSms(
      sender = "CHASE",
      body = "Chase Alert: $45.50 debited at Blue Bottle Coffee from card ending 4421.",
      timestampMillis = 1766050000000L,
    )
    assertNotNull(usdDebit)
    assertEquals("debit", usdDebit?.type)
    assertEquals(45.5, usdDebit?.amount ?: 0.0, 0.01)

    val eurCredit = scanner.parseTransactionSms(
      sender = "REVOLUT",
      body = "€320.00 credited to your account from Acme GmbH.",
      timestampMillis = 1766050000000L,
    )
    assertNotNull(eurCredit)
    assertEquals("credit", eurCredit?.type)
    assertEquals(320.0, eurCredit?.amount ?: 0.0, 0.01)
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
        currencyCode = "USD",
      ),
      transactions = listOf(tx),
      smsMessages = emptyList(),
      vaultUpdatedAtMillis = 9999L,
    )

    val decoded = com.example.data.remote.LedgerVault.fromJsonString(vault.toJsonString())
    assertEquals("Aarav Mehta", decoded.profile.fullName)
    assertEquals("aarav@example.com", decoded.profile.email)
    assertEquals("USD", decoded.profile.currencyCode)
    assertTrue(decoded.profile.hideBalanceByDefault)
    assertEquals(1, decoded.transactions.size)
    assertEquals("Groceries", decoded.transactions.first().name)
    assertEquals(420.5, decoded.transactions.first().amount, 0.001)
    assertEquals(9999L, decoded.vaultUpdatedAtMillis)
  }

  @Test
  fun `resend api key store persists user key cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = com.example.data.local.ResendApiKeyStore(context)
    store.clearApiKey()
    assertFalse(store.hasApiKey())
    assertNull(ResendEmailService.resolveApiKey(store.getApiKey()))

    store.setApiKey("  re_user_custom_123456  ")
    assertTrue(store.hasApiKey())
    assertEquals("re_user_custom_123456", store.getApiKey())
    assertEquals("re_user_custom_123456", ResendEmailService.resolveApiKey(store.getApiKey()))

    store.clearApiKey()
    assertFalse(store.hasApiKey())
  }

  @Test
  fun `monthly comparison 4 cards have identical width and height`() {
    composeRule.setContent {
      LedgerlyTheme {
        androidx.compose.foundation.layout.Box(
          modifier = androidx.compose.ui.Modifier.size(
            width = androidx.compose.ui.unit.Dp(412f),
            height = androidx.compose.ui.unit.Dp(915f),
          ),
        ) {
          com.example.ui.screens.TransactionsScreen(
            uiState = TransactionsUiState(
              thisMonthCredit = 85000.0,
              thisMonthDebit = 32400.0,
              lastMonthCredit = 72000.0,
              lastMonthDebit = 28500.0,
              creditDeltaPercent = 18,
              debitDeltaPercent = 14,
              currency = AppCurrency.USD,
            ),
            onPeriodFilterSelected = {},
            onCustomRangeChanged = { _, _ -> },
            onEditTransactionClick = {},
            onExportClick = {},
          )
        }
      }
    }

    val s1 = composeRule.onNodeWithTag("card_this_month_credit").fetchSemanticsNode().size
    val s2 = composeRule.onNodeWithTag("card_this_month_debit").fetchSemanticsNode().size
    val s3 = composeRule.onNodeWithTag("card_last_month_credit").fetchSemanticsNode().size
    val s4 = composeRule.onNodeWithTag("card_last_month_debit").fetchSemanticsNode().size

    assertTrue(s1.width > 0 && s1.height > 0)
    assertEquals(s1.width, s2.width)
    assertEquals(s1.width, s3.width)
    assertEquals(s1.width, s4.width)
    assertEquals(s1.height, s2.height)
    assertEquals(s1.height, s3.height)
    assertEquals(s1.height, s4.height)
  }

  @Test
  fun `transaction form shows per-field error message and info icon when invalid`() {
    composeRule.setContent {
      LedgerlyTheme {
        Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
          com.example.ui.screens.AddEditTransactionScreen(
            draft = TransactionDraft(amountText = "", name = ""),
            currency = AppCurrency.USD,
            onSwitchMode = {},
            onSave = { _, _, _, _, _, _, _, _, _, _ -> },
            onDelete = null,
            onBack = {},
          )
        }
      }
    }

    composeRule.onNodeWithTag("tx_submit_btn").performClick()

    composeRule.onNodeWithText("Enter a valid amount greater than 0.").assertIsDisplayed()
    composeRule.onNodeWithText("Please enter a transaction name.")
      .performScrollTo()
      .assertIsDisplayed()
    composeRule.onAllNodesWithTag("field_error_info_icon", useUnmergedTree = true).assertCountEquals(2)
  }

  @Test
  fun `sms import card buttons are compact and right aligned`() {
    val sampleSms = SmsMessageEntity(
      id = "1",
      name = "Swiggy",
      bank = "HDFC",
      amount = 420.0,
      type = "DEBIT",
      date = "18 Dec",
      time = "10:15 AM",
      rawBody = "INR 420.00 debited from HDFC A/c XX1234 to Swiggy",
      signatureHash = "hash1",
    )
    composeRule.setContent {
      LedgerlyTheme {
        Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
          com.example.ui.screens.ImportSmsScreen(
            pendingSms = listOf(sampleSms),
            currency = AppCurrency.INR,
            hasReadSmsPermission = true,
            onPermissionResult = {},
            onScanClick = {},
            onIgnoreSms = {},
            onEditSms = {},
            onConfirmSms = {},
          )
        }
      }
    }

    val cardNode = composeRule.onNodeWithTag("sms_card_1").fetchSemanticsNode()
    val ignoreNode = composeRule.onNodeWithTag("sms_ignore_1").fetchSemanticsNode()
    val confirmNode = composeRule.onNodeWithTag("sms_confirm_1").fetchSemanticsNode()

    val cardBounds = cardNode.boundsInRoot
    val ignoreBounds = ignoreNode.boundsInRoot
    val confirmBounds = confirmNode.boundsInRoot

    // Buttons should stay compact and tucked toward the right half of the card
    assertTrue(ignoreBounds.left > cardBounds.left + (cardBounds.width * 0.25f))
    assertTrue(confirmBounds.right <= cardBounds.right)
    assertTrue(confirmBounds.width < cardBounds.width * 0.30f)
  }

  @Test
  fun `ledgerly toast displays at bottom of screen`() {
    composeRule.setContent {
      LedgerlyTheme {
        Box(
          modifier = Modifier
            .size(width = 412.dp, height = 915.dp)
            .testTag("toast_container"),
        ) {
          com.example.ui.components.LedgerlyToast(
            message = "Transaction saved",
            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
          )
        }
      }
    }

    val containerBounds = composeRule.onNodeWithTag("toast_container").fetchSemanticsNode().boundsInRoot
    val toastBounds = composeRule.onNodeWithTag("ledgerly_toast").fetchSemanticsNode().boundsInRoot
    assertTrue(toastBounds.top > containerBounds.top + (containerBounds.height * 0.7f))
  }
}
