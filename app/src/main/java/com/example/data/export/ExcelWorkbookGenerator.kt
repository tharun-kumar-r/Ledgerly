package com.example.data.export

import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.util.Formatters
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ExcelWorkbookGenerator {

  fun generateTransactionsXlsx(
    accountHolderName: String,
    periodLabel: String,
    transactions: List<TransactionEntity>,
    currencyCode: String = "INR",
  ): ByteArray {
    val totalCredit = transactions
      .filter { TransactionType.fromString(it.type) == TransactionType.CREDIT }
      .sumOf { it.amount }
    val totalDebit = transactions
      .filter { TransactionType.fromString(it.type) == TransactionType.DEBIT }
      .sumOf { it.amount }
    val netBalance = totalCredit - totalDebit

    val sheetXml = buildSheetXml(
      accountHolderName = accountHolderName,
      periodLabel = periodLabel,
      currencyCode = currencyCode,
      totalCredit = totalCredit,
      totalDebit = totalDebit,
      netBalance = netBalance,
      transactions = transactions,
    )

    val out = ByteArrayOutputStream()
    ZipOutputStream(out).use { zip ->
      writeZipEntry(zip, "[Content_Types].xml", CONTENT_TYPES_XML)
      writeZipEntry(zip, "_rels/.rels", RELS_XML)
      writeZipEntry(zip, "xl/workbook.xml", WORKBOOK_XML)
      writeZipEntry(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
      writeZipEntry(zip, "xl/styles.xml", STYLES_XML)
      writeZipEntry(zip, "xl/worksheets/sheet1.xml", sheetXml)
    }
    return out.toByteArray()
  }

  private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
    zip.putNextEntry(ZipEntry(name))
    zip.write(content.toByteArray(Charsets.UTF_8))
    zip.closeEntry()
  }

  private fun buildSheetXml(
    accountHolderName: String,
    periodLabel: String,
    currencyCode: String,
    totalCredit: Double,
    totalDebit: Double,
    netBalance: Double,
    transactions: List<TransactionEntity>,
  ): String {
    val sb = StringBuilder(4096)
    sb.append(
      """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <cols>
    <col min="1" max="1" width="14" customWidth="1"/>
    <col min="2" max="2" width="10" customWidth="1"/>
    <col min="3" max="3" width="28" customWidth="1"/>
    <col min="4" max="4" width="12" customWidth="1"/>
    <col min="5" max="5" width="16" customWidth="1"/>
    <col min="6" max="6" width="32" customWidth="1"/>
  </cols>
  <sheetData>
""",
    )

    // Row 1: Title
    sb.append("""    <row r="1">""")
    sb.append(inlineStringCell("A1", "Ledgerly Transaction Report", style = 1))
    sb.append("</row>\n")

    // Row 2: Metadata
    sb.append("""    <row r="2">""")
    sb.append(inlineStringCell("A2", "Account Holder", style = 1))
    sb.append(inlineStringCell("B2", accountHolderName))
    sb.append(inlineStringCell("C2", "Period: $periodLabel"))
    sb.append(inlineStringCell("D2", "Currency: $currencyCode"))
    sb.append(inlineStringCell("E2", "Generated: ${Formatters.todayDateString()}"))
    sb.append("</row>\n")

    // Row 3: Summary
    sb.append("""    <row r="3">""")
    sb.append(inlineStringCell("A3", "Total Credit", style = 1))
    sb.append(numberCell("B3", totalCredit, style = 3))
    sb.append(inlineStringCell("C3", "Total Debit", style = 1))
    sb.append(numberCell("D3", totalDebit, style = 3))
    sb.append(inlineStringCell("E3", "Net Balance", style = 1))
    sb.append(numberCell("F3", netBalance, style = 3))
    sb.append("</row>\n")

    // Row 5: Table Header
    sb.append("""    <row r="5">""")
    sb.append(inlineStringCell("A5", "Date", style = 2))
    sb.append(inlineStringCell("B5", "Time", style = 2))
    sb.append(inlineStringCell("C5", "Transaction Name", style = 2))
    sb.append(inlineStringCell("D5", "Type", style = 2))
    sb.append(inlineStringCell("E5", "Amount ($currencyCode)", style = 2))
    sb.append(inlineStringCell("F5", "Note", style = 2))
    sb.append("</row>\n")

    transactions.forEachIndexed { index, tx ->
      val rowNum = 6 + index
      val typeLabel = if (TransactionType.fromString(tx.type) == TransactionType.CREDIT) "Credit" else "Debit"
      sb.append("""    <row r="$rowNum">""")
      sb.append(inlineStringCell("A$rowNum", tx.date))
      sb.append(inlineStringCell("B$rowNum", tx.time))
      sb.append(inlineStringCell("C$rowNum", tx.name))
      sb.append(inlineStringCell("D$rowNum", typeLabel))
      sb.append(numberCell("E$rowNum", tx.amount, style = 3))
      sb.append(inlineStringCell("F$rowNum", tx.note))
      sb.append("</row>\n")
    }

    sb.append("  </sheetData>\n</worksheet>")
    return sb.toString()
  }

  private fun inlineStringCell(ref: String, value: String, style: Int = 0): String {
    val escaped = escapeXml(value)
    return """<c r="$ref" s="$style" t="inlineStr"><is><t>$escaped</t></is></c>"""
  }

  private fun numberCell(ref: String, value: Double, style: Int = 0): String {
    val formatted = String.format(Locale.US, "%.2f", value)
    return """<c r="$ref" s="$style" t="n"><v>$formatted</v></c>"""
  }

  private fun escapeXml(input: String): String {
    return buildString(input.length) {
      for (ch in input) {
        when (ch) {
          '&' -> append("&amp;")
          '<' -> append("&lt;")
          '>' -> append("&gt;")
          '"' -> append("&quot;")
          '\'' -> append("&apos;")
          else -> if (ch.code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') append(ch)
        }
      }
    }
  }

  private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

  private const val RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

  private const val WORKBOOK_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Transactions" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

  private const val WORKBOOK_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

  private const val STYLES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="1">
    <numFmt numFmtId="164" formatCode="#,##0.00"/>
  </numFmts>
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF9CE800"/></patternFill></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/><diagonal/></border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="4">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>
  </cellXfs>
</styleSheet>"""
}
