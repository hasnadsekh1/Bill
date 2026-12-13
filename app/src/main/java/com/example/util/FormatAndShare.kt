package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import com.example.data.CashCountEntity
import com.example.data.ChallanWithItems
import com.example.data.ExpenseEntity
import com.example.data.ShopEntity
import com.example.ui.DailySummary
import java.net.URLEncoder
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val enSymbols = DecimalFormatSymbols(Locale.ENGLISH)
    private val intFormat = DecimalFormat("#,##0", enSymbols)
    private val decFormat = DecimalFormat("#,##0.##", enSymbols)
    private val plainFormat = DecimalFormat("0.##", enSymbols)

    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)

    private val displayDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)

    fun rupee(amount: Double): String {
        val sign = if (amount < -0.005) "-" else ""
        val absVal = abs(amount)
        val formatted = if (abs(absVal - absVal.toLong()) < 0.005) {
            intFormat.format(absVal.toLong())
        } else {
            decFormat.format(absVal)
        }
        return "${sign}₹$formatted"
    }

    fun qty(value: Double): String = plainFormat.format(value)

    fun plainNumber(value: Double): String = if (value == 0.0) "" else plainFormat.format(value)

    fun todayIso(): String = isoFormat.format(Date())

    fun isoFromMillis(millis: Long): String = isoFormat.format(Date(millis))

    fun millisFromIso(iso: String): Long {
        return try {
            isoFormat.parse(iso)?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    fun shiftDateIso(iso: String, days: Int): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millisFromIso(iso)
        cal.add(Calendar.DAY_OF_MONTH, days)
        return isoFormat.format(cal.time)
    }

    fun displayDate(iso: String): String {
        return try {
            val date = isoFormat.parse(iso) ?: return iso
            displayDateFormat.format(date)
        } catch (_: Exception) {
            iso
        }
    }

    fun displayDateWithTodayTag(iso: String): String {
        val base = displayDate(iso)
        return if (iso == todayIso()) "আজ • $base" else base
    }
}

object ShareAndPrintHelper {

    fun dialPhone(context: Context, phone: String) {
        val digits = phone.filter { it.isDigit() }
        if (digits.isBlank()) {
            Toast.makeText(context, "মোবাইল নম্বর সেভ করা নেই", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits"))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "কল অ্যাপ খোলা যায়নি", Toast.LENGTH_SHORT).show()
        }
    }

    fun openWhatsApp(context: Context, phone: String?, message: String) {
        val encoded = URLEncoder.encode(message, "UTF-8")
        val cleanDigits = phone?.filter { it.isDigit() }?.takeLast(10).orEmpty()
        val url = if (cleanDigits.length == 10) {
            "https://wa.me/91$cleanDigits?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                }
                context.startActivity(Intent.createChooser(shareIntent, "শেয়ার করুন"))
            } catch (_: Exception) {
                Toast.makeText(context, "শেয়ার করা যায়নি", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun buildChallanWhatsAppText(
        cw: ChallanWithItems,
        existingDueBefore: Double,
        updatedTotalDue: Double,
        lang: AppLang = AppLang.BOTH
    ): String {
        val c = cw.challan
        val validItems = cw.items.filter { it.productName.isNotBlank() && it.quantity > 0.0 }
        fun t(bn: String, en: String) = biText(bn, en, lang)
        val dateStr = ChallanBranding.formatDateDDMMYYYY(c.dateIso)
        return buildString {
            appendLine("🧾 *${t("চালান", "CHALLAN")}*")
            appendLine("━━━━━━━━━━━━━━━")
            if (c.invoiceNo.isNotBlank()) appendLine("🔢 ${t("ইনভয়েস নং", "Invoice No.")}: *${c.invoiceNo}*")
            appendLine("🏪 ${t("ক্রেতার নাম", "Buyer")}: *${c.shopName}*")
            if (c.shopPhone.isNotBlank()) appendLine("📞 ${t("মোবাইল", "Mobile")}: ${c.shopPhone}")
            appendLine("📅 ${t("তারিখ", "Date")}: $dateStr")
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("📦 *${t("বিবরণ", "Items")}:*")
            validItems.forEachIndexed { idx, item ->
                val qtyUnit = ChallanBranding.formatQtyWithUnit(item.quantity, item.unit, lang)
                val rateInfo = if (abs(item.challanRate - item.adjustedRate) > 0.005) {
                    "$qtyUnit × ${Formatters.rupee(item.adjustedRate)} (${t("চালান রেট", "Orig")}: ${Formatters.rupee(item.challanRate)})"
                } else {
                    "$qtyUnit × ${Formatters.rupee(item.adjustedRate)}"
                }
                appendLine("${idx + 1}. ${item.productName}: $rateInfo = *${Formatters.rupee(item.finalTotal)}*")
            }
            appendLine("━━━━━━━━━━━━━━━")
            if (abs(c.rateCutTotal) > 0.005) {
                appendLine("${t("মোট রেট কাটা", "Rate Cut")}: -${Formatters.rupee(c.rateCutTotal)}")
            }
            if (c.goodsReturn > 0.005) {
                appendLine("${t("মাল ফেরত বাদ", "Goods Return")}: -${Formatters.rupee(c.goodsReturn)}")
            }
            appendLine("*${t("মোট টাকা", "Total Amount")}: ${Formatters.rupee(c.netPayable)}*")
            appendLine(AmountInWords.inWords(c.netPayable, lang))
            if (c.cashPaid > 0.005) {
                appendLine("💵 ${t("নগদ ক্যাশ জমা", "Cash Paid")}: ${Formatters.rupee(c.cashPaid)}")
            }
            if (c.onlinePaid > 0.005) {
                appendLine("📱 ${t("অনলাইন / UPI জমা", "Online / UPI")}: ${Formatters.rupee(c.onlinePaid)}")
            }
            if (c.previousDuePaid > 0.005) {
                appendLine("🔄 ${t("পুরনো বাকি আদায়", "Old Due Paid")}: ${Formatters.rupee(c.previousDuePaid)}")
            }
            if (c.todayDue > 0.005) {
                appendLine("📌 ${t("আজকের বাকি", "Today Due")}: ${Formatters.rupee(c.todayDue)}")
            }
            if (existingDueBefore > 0.005) {
                appendLine("📒 ${t("পূর্বের বাকি ছিল", "Previous Due")}: ${Formatters.rupee(existingDueBefore)}")
            }
            if (updatedTotalDue > 0.005) {
                appendLine("🔴 *${t("বর্তমান মোট বাকি", "Total Shop Due")}: ${Formatters.rupee(updatedTotalDue)}*")
            }
            if (c.note.isNotBlank()) {
                appendLine("📝 ${t("নোট", "Note")}: ${c.note}")
            }
            appendLine("━━━━━━━━━━━━━━━")
            append(ChallanBranding.PREPARED_BY)
        }
    }

    fun buildShopLedgerWhatsAppText(
        shop: ShopEntity,
        challans: List<ChallanWithItems>,
        totalDue: Double
    ): String {
        return buildString {
            appendLine("📒 *দোকানের বাকি হিসাব (Customer Ledger)*")
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("🏪 দোকান: *${shop.name}*")
            if (shop.area.isNotBlank()) appendLine("📍 এলাকা: ${shop.area}")
            if (shop.phone.isNotBlank()) appendLine("📞 ফোন: ${shop.phone}")
            appendLine("📅 তারিখ: ${ChallanBranding.formatDateDDMMYYYY(Formatters.todayIso())}")
            appendLine("━━━━━━━━━━━━━━━")
            if (shop.openingDue > 0.005) {
                appendLine("শুরুর পুরনো বাকি: ${Formatters.rupee(shop.openingDue)}")
            }
            if (challans.isNotEmpty()) {
                appendLine("সাম্প্রতিক চালানসমূহ:")
                challans.take(10).forEach { cw ->
                    val c = cw.challan
                    val paid = c.cashPaid + c.onlinePaid
                    appendLine("• ${ChallanBranding.formatDateDDMMYYYY(c.dateIso)} | বিল: ${Formatters.rupee(c.netPayable)} | জমা: ${Formatters.rupee(paid)} | বাকি: ${Formatters.rupee(c.todayDue)}")
                }
            }
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("🔴 *বর্তমান মোট বাকি: ${Formatters.rupee(totalDue)}*")
            append(ChallanBranding.PREPARED_BY)
        }
    }

    fun buildBossSettlementWhatsAppText(
        dateIso: String,
        summary: DailySummary,
        expenses: List<ExpenseEntity>,
        cashCount: CashCountEntity,
        lang: AppLang = AppLang.BOTH
    ): String {
        fun t(bn: String, en: String) = biText(bn, en, lang)
        val diff = cashCount.grandTotal - summary.netCashToHandover
        val statusLine = when {
            abs(diff) < 0.01 -> t("✅ হিসাব একদম মিলে গেছে!", "✅ Cash Matched Perfectly!")
            diff < 0 -> t("⚠️ ${Formatters.rupee(abs(diff))} কম আছে", "⚠️ Short by ${Formatters.rupee(abs(diff))}")
            else -> t("⚠️ ${Formatters.rupee(diff)} বেশি আছে", "⚠️ Excess by ${Formatters.rupee(diff)}")
        }
        return buildString {
            appendLine("📊 *${t("মালিকের দৈনিক কালেকশন ও ক্যাশ রিপোর্ট", "Daily Boss Collection & Cash Report")}*")
            appendLine("📅 ${t("তারিখ", "Date")}: ${ChallanBranding.formatDateDDMMYYYY(dateIso)}")
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("💰 *${t("আজকের মোট কালেকশন", "Total Collection Today")}: ${Formatters.rupee(summary.totalCollection)}*")
            appendLine("💵 *${t("মোট ক্যাশ আদায়", "Gross Cash Collected")}: ${Formatters.rupee(summary.totalCashInHand)}*")
            if (summary.todayBillCash > 0.005) {
                appendLine("   • ${t("আজকের বিল ক্যাশ", "Today Bill Cash")}: ${Formatters.rupee(summary.todayBillCash)}")
            }
            if (summary.previousDueCash > 0.005) {
                appendLine("   • ${t("পুরনো বাকি ক্যাশ", "Old Due Cash")}: ${Formatters.rupee(summary.previousDueCash)}")
            }
            if (summary.totalOnlineUpi > 0.005) {
                appendLine("📱 *${t("মোট অনলাইন / UPI জমা", "Total Online / UPI")}: ${Formatters.rupee(summary.totalOnlineUpi)}*")
            }
            if (summary.totalExpenses > 0.005 || expenses.isNotEmpty()) {
                appendLine("━━━━━━━━━━━━━━━")
                appendLine("☕ *${t("মোট খরচ বাদ", "Total Expenses Deducted")}: - ${Formatters.rupee(summary.totalExpenses)}*")
                expenses.forEach { e ->
                    val notePart = if (e.note.isNotBlank()) " (${e.note})" else ""
                    appendLine("  - ${e.category}$notePart: ${Formatters.rupee(e.amount)}")
                }
            }
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("🤝 *${t("মালিককে দেওয়ার নিট ক্যাশ", "Net Cash to Handover")}: ${Formatters.rupee(summary.netCashToHandover)}*")
            if (cashCount.grandTotal > 0.005) {
                appendLine("━━━━━━━━━━━━━━━")
                appendLine("💵 *${t("নোটের হিসাব (পকেটে নগদ)", "Cash Note Counter")}:*")
                if (cashCount.n500 > 0) appendLine("• ₹500 × ${cashCount.n500} = ${Formatters.rupee(cashCount.n500 * 500.0)}")
                if (cashCount.n200 > 0) appendLine("• ₹200 × ${cashCount.n200} = ${Formatters.rupee(cashCount.n200 * 200.0)}")
                if (cashCount.n100 > 0) appendLine("• ₹100 × ${cashCount.n100} = ${Formatters.rupee(cashCount.n100 * 100.0)}")
                if (cashCount.n50 > 0) appendLine("• ₹50 × ${cashCount.n50} = ${Formatters.rupee(cashCount.n50 * 50.0)}")
                if (cashCount.n20 > 0) appendLine("• ₹20 × ${cashCount.n20} = ${Formatters.rupee(cashCount.n20 * 20.0)}")
                if (cashCount.n10 > 0) appendLine("• ₹10 × ${cashCount.n10} = ${Formatters.rupee(cashCount.n10 * 10.0)}")
                if (cashCount.coinsAmount > 0.005) appendLine("• ${t("কয়েন / খুচরো", "Coins")} = ${Formatters.rupee(cashCount.coinsAmount)}")
                appendLine("*${t("পকেটে মোট নগদ টাকা", "Grand Counted Cash")}: ${Formatters.rupee(cashCount.grandTotal)}*")
                appendLine(statusLine)
            }
            appendLine("━━━━━━━━━━━━━━━")
            append(ChallanBranding.PREPARED_BY)
        }
    }

    private var activePrintWebView: WebView? = null

    private fun triggerHtmlA4Print(context: Context, jobName: String, html: String) {
        try {
            val webView = WebView(context)
            webView.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false

                override fun onPageFinished(view: WebView?, url: String?) {
                    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                    if (printManager != null && view != null) {
                        val adapter = view.createPrintDocumentAdapter(jobName)
                        printManager.print(
                            jobName,
                            adapter,
                            PrintAttributes.Builder()
                                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                                .build()
                        )
                    } else {
                        Toast.makeText(context, "প্রিন্ট সার্ভিস পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
                    }
                    activePrintWebView = null
                }
            }
            activePrintWebView = webView
            webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        } catch (_: Exception) {
            Toast.makeText(context, "রসিদ প্রিন্ট শুরু করা যায়নি", Toast.LENGTH_SHORT).show()
        }
    }

    fun printChallanReceipt(
        context: Context,
        cw: ChallanWithItems,
        existingDueBefore: Double,
        updatedTotalDue: Double,
        lang: AppLang = AppLang.BOTH
    ) {
        val c = cw.challan
        val validItems = cw.items.filter { it.productName.isNotBlank() && it.quantity > 0.0 }
        fun t(bn: String, en: String) = biText(bn, en, lang)
        val itemsHtml = buildString {
            validItems.forEachIndexed { idx, item ->
                val sl = if (lang == AppLang.BN) AmountInWords.toBengaliDigits("${idx + 1}") else "${idx + 1}"
                val qtyUnit = ChallanBranding.formatQtyWithUnit(item.quantity, item.unit, lang)
                val unitPrice = AmountInWords.formatTakaPlain(item.adjustedRate, lang)
                val rowTot = AmountInWords.formatTakaPlain(item.finalTotal, lang)
                append(
                    """
                    <tr>
                        <td class='center'>$sl</td>
                        <td class='bold'>${escapeHtml(item.productName)}</td>
                        <td class='center'>$qtyUnit</td>
                        <td class='num'>$unitPrice</td>
                        <td class='num bold'>$rowTot</td>
                    </tr>
                    """.trimIndent()
                )
            }
        }

        val nonZeroRowsHtml = buildString {
            if (abs(c.rateCutTotal) > 0.005) append("<div class='row cut'><span>${t("মোট রেট কাটা", "Rate Cut")}</span><span>-${Formatters.rupee(c.rateCutTotal)}</span></div>")
            if (c.goodsReturn > 0.005) append("<div class='row cut'><span>${t("মাল ফেরত বাদ", "Goods Return")}</span><span>-${Formatters.rupee(c.goodsReturn)}</span></div>")
            if (c.cashPaid > 0.005) append("<div class='row'><span>${t("নগদ ক্যাশ জমা", "Cash Paid")}</span><span class='bold'>${Formatters.rupee(c.cashPaid)}</span></div>")
            if (c.onlinePaid > 0.005) append("<div class='row'><span>${t("অনলাইন / UPI জমা", "Online / UPI")}</span><span class='bold'>${Formatters.rupee(c.onlinePaid)}</span></div>")
            if (c.previousDuePaid > 0.005) append("<div class='row'><span>${t("পুরনো বাকি আদায়", "Old Due Paid")}</span><span class='bold'>${Formatters.rupee(c.previousDuePaid)}</span></div>")
            if (c.todayDue > 0.005) append("<div class='row due'><span>${t("আজকের বাকি", "Today Due")}</span><span>${Formatters.rupee(c.todayDue)}</span></div>")
            if (existingDueBefore > 0.005) append("<div class='row'><span>${t("পূর্বের বাকি ছিল", "Previous Due")}</span><span>${Formatters.rupee(existingDueBefore)}</span></div>")
            if (updatedTotalDue > 0.005) append("<div class='row due'><span>${t("বর্তমান মোট বাকি", "Total Shop Due")}</span><span>${Formatters.rupee(updatedTotalDue)}</span></div>")
        }

        val dateStr = ChallanBranding.formatDateDDMMYYYY(c.dateIso)
        val shownDate = if (lang == AppLang.BN) AmountInWords.toBengaliDigits(dateStr) else dateStr
        val totalTaka = AmountInWords.formatTakaPlain(c.netPayable, lang)
        val words = AmountInWords.inWords(c.netPayable, lang)

        val html = """
            <!DOCTYPE html>
            <html lang="bn">
            <head>
              <meta charset="UTF-8" />
              <style>
                @page { size: A4 portrait; margin: 12mm; }
                * { box-sizing: border-box; }
                body { font-family: system-ui, -apple-system, "Noto Sans Bengali", sans-serif; color: #111613; margin: 0; padding: 14px; border: 1px solid #C8C2B8; font-size: 14px; }
                .title { text-align: center; font-size: 26px; font-weight: 800; text-decoration: underline; margin: 0 0 18px; }
                .meta { display: flex; justify-content: space-between; margin-bottom: 14px; font-size: 14.5px; line-height: 1.6; }
                table { width: 100%; border-collapse: collapse; margin-bottom: 16px; }
                th, td { border: 1.2px solid #1A221E; padding: 9px 8px; font-size: 14px; }
                th { background: #ECEEEB; font-weight: 700; text-align: center; }
                .center { text-align: center; }
                .num { text-align: right; white-space: nowrap; }
                .bold { font-weight: 700; }
                .total-block { text-align: right; margin-bottom: 16px; }
                .total-main { font-size: 18px; font-weight: 800; }
                .total-words { font-size: 13.5px; color: #2A332E; margin-top: 4px; }
                .summary { width: 320px; margin-left: auto; border: 1px solid #CFC8BC; border-radius: 6px; padding: 10px 14px; background: #FAF9F6; }
                .row { display: flex; justify-content: space-between; padding: 5px 0; border-bottom: 1px solid #E6E0D6; font-size: 13.5px; }
                .row:last-child { border-bottom: none; }
                .cut { color: #B85B0A; font-weight: 700; }
                .due { color: #C62828; font-weight: 800; }
                .bottom-sign { display: flex; justify-content: space-between; align-items: flex-end; margin-top: 48px; padding-top: 10px; }
                .brand { color: #0F5C44; font-weight: 700; font-size: 12.5px; }
                .footer { margin-top: 14px; text-align: center; font-size: 11.5px; color: #55605A; border-top: 1px solid #DCD6CC; padding-top: 8px; }
              </style>
            </head>
            <body>
              <div class="title">${when (lang) { AppLang.BN -> "চালান"; AppLang.EN -> "CHALLAN"; AppLang.BOTH -> "চালান / CHALLAN" }}</div>
              <div class="meta">
                <div>
                  <div class="bold">${t("ক্রেতার নাম", "Buyer Name")}: ${escapeHtml(c.shopName)}</div>
                  <div>${t("তারিখ", "Date")}: $shownDate</div>
                </div>
                <div class="num">
                  ${if (c.invoiceNo.isNotBlank()) "<div class='bold'>${t("ইনভয়েস নং", "Invoice No.")}: ${escapeHtml(c.invoiceNo)}</div>" else ""}
                  ${if (c.shopPhone.isNotBlank()) "<div>${t("মোবাইল", "Mobile")}: ${escapeHtml(c.shopPhone)}</div>" else ""}
                </div>
              </div>
              <table>
                <thead>
                  <tr>
                    <th style="width:48px;">${t("ক্রম", "Sl.")}</th>
                    <th>${t("বিবরণ", "Item")}</th>
                    <th style="width:110px;">${t("পরিমাণ", "Qty")}</th>
                    <th style="width:115px;">${t("একক মূল্য (টাকা)", "Unit Price")}</th>
                    <th style="width:120px;">${t("মোট মূল্য (টাকা)", "Total (₹)")}</th>
                  </tr>
                </thead>
                <tbody>$itemsHtml</tbody>
              </table>
              <div class="total-block">
                <div class="total-main">${t("মোট টাকা", "Total Amount")}: $totalTaka ${if (lang == AppLang.EN) "" else "টাকা"}</div>
                <div class="total-words">$words</div>
              </div>
              ${if (nonZeroRowsHtml.isNotBlank()) "<div class='summary'>$nonZeroRowsHtml</div>" else ""}
              ${if (c.note.isNotBlank()) "<p style='margin-top:16px;'><b>${t("নোট", "Note")}:</b> ${escapeHtml(c.note)}</p>" else ""}
              <div class="bottom-sign">
                <div>${t("স্বাক্ষর", "Signature")}: ______________________</div>
                <div class="brand">${ChallanBranding.PREPARED_BY}</div>
              </div>
              <div class="footer">${ChallanBranding.HEADER_FOOTER_BANNER}</div>
            </body>
            </html>
        """.trimIndent()

        triggerHtmlA4Print(context, "Chalan_${c.shopName}_${c.dateIso}", html)
    }

    fun printBossDailyReport(
        context: Context,
        dateIso: String,
        summary: DailySummary,
        expenses: List<ExpenseEntity>,
        cashCount: CashCountEntity
    ) {
        val diff = cashCount.grandTotal - summary.netCashToHandover
        val statusText = when {
            abs(diff) < 0.01 -> "✅ হিসাব একদম মিলে গেছে!"
            diff < 0 -> "⚠️ ${Formatters.rupee(abs(diff))} কম আছে"
            else -> "⚠️ ${Formatters.rupee(diff)} বেশি আছে"
        }
        val expenseRows = if (expenses.isEmpty()) {
            "<tr><td colspan='2'>কোনো খরচ নেই</td></tr>"
        } else {
            expenses.joinToString("") { e ->
                val note = if (e.note.isNotBlank()) " (${escapeHtml(e.note)})" else ""
                "<tr><td>${escapeHtml(e.category)}$note</td><td class='num bold'>${Formatters.rupee(e.amount)}</td></tr>"
            }
        }

        val html = """
            <!DOCTYPE html>
            <html lang="bn">
            <head>
              <meta charset="UTF-8" />
              <style>
                @page { size: A4 portrait; margin: 12mm; }
                * { box-sizing: border-box; }
                body { font-family: system-ui, -apple-system, "Noto Sans Bengali", sans-serif; color: #1A221E; margin: 0; font-size: 14px; }
                .header { background: #0F5C44; color: #fff; padding: 18px 20px; border-radius: 10px; margin-bottom: 16px; }
                .header h1 { margin: 0; font-size: 23px; }
                .header p { margin: 4px 0 0; opacity: 0.9; }
                .box { border: 1.5px solid #D4CCC0; border-radius: 8px; padding: 14px; margin-bottom: 16px; background: #FAF8F4; }
                .row { display: flex; justify-content: space-between; padding: 7px 0; border-bottom: 1px solid #E4DDD2; font-size: 14.5px; }
                .row:last-child { border-bottom: none; }
                .hero { font-size: 17px; font-weight: 800; color: #0F5C44; }
                .grid { display: flex; gap: 16px; }
                .col { flex: 1; }
                table { width: 100%; border-collapse: collapse; }
                th { background: #0F5C44; color: #fff; padding: 8px; text-align: left; border: 1px solid #0F5C44; }
                td { padding: 8px; border: 1px solid #D4CCC0; }
                .num { text-align: right; white-space: nowrap; }
                .bold { font-weight: 700; }
                .footer { margin-top: 28px; border-top: 1px solid #D4CCC0; padding-top: 10px; display: flex; justify-content: space-between; font-size: 12px; color: #0F5C44; font-weight: 700; }
              </style>
            </head>
            <body>
              <div class="header">
                <h1>মালিকের দৈনিক কালেকশন ও ক্যাশ রিপোর্ট</h1>
                <p>তারিখ: ${ChallanBranding.formatDateDDMMYYYY(dateIso)} • মোট চালান: ${summary.challanCount}টি</p>
              </div>
              <div class="box">
                <div class="row bold"><span>আজকের মোট কালেকশন</span><span>${Formatters.rupee(summary.totalCollection)}</span></div>
                <div class="row"><span>আজকের মোট ক্যাশ আদায় (বিল + পুরনো বাকি)</span><span class="bold">${Formatters.rupee(summary.totalCashInHand)}</span></div>
                <div class="row"><span>আজকের মোট অনলাইন / UPI জমা</span><span class="bold">${Formatters.rupee(summary.totalOnlineUpi)}</span></div>
                <div class="row"><span>মোট খরচ বাদ (টিফিন, তেল ও অন্যান্য)</span><span class="bold">- ${Formatters.rupee(summary.totalExpenses)}</span></div>
                <div class="row hero"><span>মালিককে দেওয়ার নিট ক্যাশ</span><span>${Formatters.rupee(summary.netCashToHandover)}</span></div>
              </div>
              <div class="grid">
                <div class="col">
                  <table>
                    <thead><tr><th>খরচের বিবরণ</th><th class="num">টাকা</th></tr></thead>
                    <tbody>$expenseRows</tbody>
                  </table>
                </div>
                <div class="col">
                  <table>
                    <thead><tr><th>নোটের হিসাব</th><th class="num">মোট</th></tr></thead>
                    <tbody>
                      <tr><td>₹500 × ${cashCount.n500}</td><td class="num">${Formatters.rupee(cashCount.n500 * 500.0)}</td></tr>
                      <tr><td>₹200 × ${cashCount.n200}</td><td class="num">${Formatters.rupee(cashCount.n200 * 200.0)}</td></tr>
                      <tr><td>₹100 × ${cashCount.n100}</td><td class="num">${Formatters.rupee(cashCount.n100 * 100.0)}</td></tr>
                      <tr><td>₹50 × ${cashCount.n50}</td><td class="num">${Formatters.rupee(cashCount.n50 * 50.0)}</td></tr>
                      <tr><td>₹20 × ${cashCount.n20}</td><td class="num">${Formatters.rupee(cashCount.n20 * 20.0)}</td></tr>
                      <tr><td>₹10 × ${cashCount.n10}</td><td class="num">${Formatters.rupee(cashCount.n10 * 10.0)}</td></tr>
                      <tr><td>কয়েন / খুচরো</td><td class="num">${Formatters.rupee(cashCount.coinsAmount)}</td></tr>
                      <tr><td class="bold">পকেটে মোট নগদ টাকা</td><td class="num bold">${Formatters.rupee(cashCount.grandTotal)}</td></tr>
                    </tbody>
                  </table>
                  <p class="bold" style="margin-top:10px;">$statusText</p>
                </div>
              </div>
              <div class="footer">
                <span>${ChallanBranding.PREPARED_BY}</span>
                <span>${ChallanBranding.HEADER_FOOTER_BANNER}</span>
              </div>
            </body>
            </html>
        """.trimIndent()

        triggerHtmlA4Print(context, "Boss_Daily_Report_$dateIso", html)
    }

    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
