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
            // Graceful fallback to standard Android Share Sheet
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
        fun t(bn: String, en: String) = biText(bn, en, lang)
        return buildString {
            appendLine("🧾 *${t("চালান ও পেমেন্ট রসিদ", "Challan & Payment Receipt")}*")
            appendLine("━━━━━━━━━━━━━━━")
            if (c.invoiceNo.isNotBlank()) appendLine("🔢 ${t("ইনভয়েস নং", "Invoice No.")}: *${c.invoiceNo}*")
            appendLine("🏪 ${t("দোকান", "Shop")}: *${c.shopName}*")
            if (c.shopPhone.isNotBlank()) appendLine("📞 ${t("ফোন", "Phone")}: ${c.shopPhone}")
            appendLine("📅 ${t("তারিখ", "Date")}: ${Formatters.displayDate(c.dateIso)}")
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("📦 *${t("মালের বিবরণ", "Items")}:*")
            cw.items.forEachIndexed { idx, item ->
                val rateInfo = if (abs(item.challanRate - item.adjustedRate) > 0.005) {
                    "${Formatters.qty(item.quantity)} × ${Formatters.rupee(item.adjustedRate)} (${t("চালান রেট", "Orig")}: ${Formatters.rupee(item.challanRate)})"
                } else {
                    "${Formatters.qty(item.quantity)} × ${Formatters.rupee(item.adjustedRate)}"
                }
                appendLine("${idx + 1}. ${item.productName}: $rateInfo = *${Formatters.rupee(item.finalTotal)}*")
            }
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("${t("মোট চালান বিল", "Original Bill")}: ${Formatters.rupee(c.originalBill)}")
            if (abs(c.rateCutTotal) > 0.005) {
                appendLine("${t("রেট কাটা ছাড়", "Rate Cut")}: -${Formatters.rupee(c.rateCutTotal)}")
            }
            if (c.goodsReturn > 0.0) {
                appendLine("${t("মাল ফেরত বাদ", "Goods Return")}: -${Formatters.rupee(c.goodsReturn)}")
            }
            appendLine("*${t("নিট বিল", "Net Payable")}: ${Formatters.rupee(c.netPayable)}*")
            appendLine("💵 ${t("নগদ ক্যাশ জমা", "Cash Paid")}: ${Formatters.rupee(c.cashPaid)}")
            if (c.onlinePaid > 0.0) {
                appendLine("📱 ${t("অনলাইন / UPI জমা", "Online / UPI")}: ${Formatters.rupee(c.onlinePaid)}")
            }
            if (c.previousDuePaid > 0.0) {
                appendLine("🔄 ${t("পুরনো বাকি আদায়", "Old Due Paid")}: ${Formatters.rupee(c.previousDuePaid)}")
            }
            appendLine("📌 ${t("আজকের বাকি", "Today Due")}: ${Formatters.rupee(c.todayDue)}")
            appendLine("📒 ${t("পূর্বের বাকি ছিল", "Previous Due")}: ${Formatters.rupee(existingDueBefore)}")
            appendLine("🔴 *${t("বর্তমান মোট বাকি", "Total Shop Due")}: ${Formatters.rupee(updatedTotalDue)}*")
            if (c.note.isNotBlank()) {
                appendLine("📝 ${t("নোট", "Note")}: ${c.note}")
            }
            appendLine("━━━━━━━━━━━━━━━")
            append(t("ধন্যবাদ! 🙏", "Thank you! 🙏"))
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
            appendLine("📅 তারিখ: ${Formatters.displayDate(Formatters.todayIso())}")
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("শুরুর পুরনো বাকি: ${Formatters.rupee(shop.openingDue)}")
            if (challans.isNotEmpty()) {
                appendLine("")
                appendLine("সাম্প্রতিক চালানসমূহ:")
                challans.take(10).forEach { cw ->
                    val c = cw.challan
                    val paid = c.cashPaid + c.onlinePaid
                    appendLine("• ${Formatters.displayDate(c.dateIso)} | বিল: ${Formatters.rupee(c.netPayable)} | জমা: ${Formatters.rupee(paid)} | পুরনো আদায়: ${Formatters.rupee(c.previousDuePaid)} | বাকি: ${Formatters.rupee(c.todayDue)}")
                }
            }
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("🔴 *বর্তমান মোট বাকি: ${Formatters.rupee(totalDue)}*")
            append("ধন্যবাদ! 🙏")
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
            appendLine("📅 ${t("তারিখ", "Date")}: ${Formatters.displayDate(dateIso)}")
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("💰 *${t("আজকের মোট কালেকশন", "Total Collection Today")}: ${Formatters.rupee(summary.totalCollection)}*")
            appendLine("💵 *${t("মোট ক্যাশ আদায় (বিল + পুরনো বাকি)", "Gross Cash (Today + Old Due)")}: ${Formatters.rupee(summary.totalCashInHand)}*")
            appendLine("   • ${t("আজকের বিল ক্যাশ", "Today Bill Cash")}: ${Formatters.rupee(summary.todayBillCash)}")
            appendLine("   • ${t("পুরনো বাকি ক্যাশ", "Old Due Cash")}: ${Formatters.rupee(summary.previousDueCash)}")
            appendLine("📱 *${t("মোট অনলাইন / UPI জমা", "Total Online / UPI")}: ${Formatters.rupee(summary.totalOnlineUpi)}*")
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("☕ *${t("মোট খরচ বাদ", "Total Expenses Deducted")}: - ${Formatters.rupee(summary.totalExpenses)}*")
            if (expenses.isNotEmpty()) {
                expenses.forEach { e ->
                    val notePart = if (e.note.isNotBlank()) " (${e.note})" else ""
                    appendLine("  - ${e.category}$notePart: ${Formatters.rupee(e.amount)}")
                }
            } else {
                appendLine("  - ${t("কোনো খরচ নেই", "No expenses")}")
            }
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("🤝 *${t("মালিককে দেওয়ার নিট ক্যাশ", "Net Cash to Handover")}: ${Formatters.rupee(summary.netCashToHandover)}*")
            appendLine("━━━━━━━━━━━━━━━")
            appendLine("💵 *${t("নোটের হিসাব (পকেটে নগদ)", "Cash Note Counter")}:*")
            if (cashCount.n500 > 0) appendLine("• ₹500 × ${cashCount.n500} = ${Formatters.rupee(cashCount.n500 * 500.0)}")
            if (cashCount.n200 > 0) appendLine("• ₹200 × ${cashCount.n200} = ${Formatters.rupee(cashCount.n200 * 200.0)}")
            if (cashCount.n100 > 0) appendLine("• ₹100 × ${cashCount.n100} = ${Formatters.rupee(cashCount.n100 * 100.0)}")
            if (cashCount.n50 > 0) appendLine("• ₹50 × ${cashCount.n50} = ${Formatters.rupee(cashCount.n50 * 50.0)}")
            if (cashCount.n20 > 0) appendLine("• ₹20 × ${cashCount.n20} = ${Formatters.rupee(cashCount.n20 * 20.0)}")
            if (cashCount.n10 > 0) appendLine("• ₹10 × ${cashCount.n10} = ${Formatters.rupee(cashCount.n10 * 10.0)}")
            if (cashCount.coinsAmount > 0.0) appendLine("• ${t("কয়েন / খুচরো", "Coins")} = ${Formatters.rupee(cashCount.coinsAmount)}")
            appendLine("*${t("পকেটে মোট নগদ টাকা", "Grand Counted Cash")}: ${Formatters.rupee(cashCount.grandTotal)}*")
            appendLine(statusLine)
        }
    }

    // Hold a reference until printing starts so WebView isn't garbage collected prematurely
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
        updatedTotalDue: Double
    ) {
        val c = cw.challan
        val itemsHtml = buildString {
            cw.items.forEachIndexed { idx, item ->
                val cutCell = if (abs(item.rateCutDiff) > 0.005) "-${Formatters.rupee(item.rateCutDiff)}" else "—"
                append(
                    """
                    <tr>
                        <td>${idx + 1}</td>
                        <td class='bold'>${escapeHtml(item.productName)}</td>
                        <td class='num'>${Formatters.qty(item.quantity)}</td>
                        <td class='num'>${Formatters.rupee(item.challanRate)}</td>
                        <td class='num'>${Formatters.rupee(item.adjustedRate)}</td>
                        <td class='num cut'>$cutCell</td>
                        <td class='num bold'>${Formatters.rupee(item.finalTotal)}</td>
                    </tr>
                    """.trimIndent()
                )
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
                body { font-family: system-ui, -apple-system, "Noto Sans Bengali", sans-serif; color: #1A221E; margin: 0; padding: 0; font-size: 14px; width: 100%; }
                .header { background: #0F5C44; color: #fff; padding: 18px 20px; border-radius: 10px; display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
                .header h1 { margin: 0; font-size: 24px; }
                .header p { margin: 4px 0 0; font-size: 13px; opacity: 0.9; }
                .meta { display: flex; justify-content: space-between; background: #F6F3EC; border: 1px solid #D4CCC0; padding: 14px 16px; border-radius: 8px; margin-bottom: 16px; font-size: 14px; }
                table { width: 100%; border-collapse: collapse; margin-bottom: 18px; }
                th { background: #0F5C44; color: #fff; text-align: left; padding: 10px 8px; font-size: 13px; border: 1px solid #0F5C44; }
                td { border: 1px solid #D4CCC0; padding: 10px 8px; font-size: 13.5px; }
                tr:nth-child(even) td { background: #FAF8F4; }
                .num { text-align: right; white-space: nowrap; }
                .bold { font-weight: 700; }
                .cut { color: #C86D14; font-weight: 700; }
                .summary-wrap { display: flex; justify-content: space-between; align-items: flex-end; gap: 20px; }
                .summary { width: 340px; border: 1.5px solid #D4CCC0; border-radius: 8px; padding: 12px 14px; background: #FAF8F4; }
                .row { display: flex; justify-content: space-between; padding: 6px 0; border-bottom: 1px solid #EAE4D9; font-size: 14px; }
                .row:last-child { border-bottom: none; }
                .row.highlight { font-weight: 800; font-size: 16px; color: #0F5C44; }
                .row.due { color: #C62828; font-weight: 800; font-size: 16px; }
                .footer { margin-top: 28px; text-align: center; font-size: 12px; color: #666; border-top: 1px dashed #BDB5A8; padding-top: 10px; }
              </style>
            </head>
            <body>
              <div class="header">
                <div>
                  <h1>চালান ও পেমেন্ট রসিদ / Challan Receipt</h1>
                  <p>${if (c.invoiceNo.isNotBlank()) "ইনভয়েস নং / Invoice No.: ${escapeHtml(c.invoiceNo)} • " else ""}চালান #${c.id}</p>
                </div>
                <div class="num bold">তারিখ / Date: ${Formatters.displayDate(c.dateIso)}</div>
              </div>
              <div class="meta">
                <div>
                  <div class="bold" style="font-size:16px;">দোকান: ${escapeHtml(c.shopName)}</div>
                  ${if (c.shopPhone.isNotBlank()) "<div>মোবাইল: ${escapeHtml(c.shopPhone)}</div>" else ""}
                </div>
                <div class="num">
                  <div class="bold" style="color:#C62828;font-size:16px;">বর্তমান মোট বাকি: ${Formatters.rupee(updatedTotalDue)}</div>
                </div>
              </div>
              <table>
                <thead>
                  <tr>
                    <th>#</th>
                    <th>মালের নাম</th>
                    <th class="num">পরিমাণ</th>
                    <th class="num">চালান রেট</th>
                    <th class="num">সংশোধিত রেট</th>
                    <th class="num">রেট কাটা</th>
                    <th class="num">মোট</th>
                  </tr>
                </thead>
                <tbody>$itemsHtml</tbody>
              </table>
              <div class="summary-wrap">
                <div style="flex:1;">
                  ${if (c.note.isNotBlank()) "<p><b>নোট:</b> ${escapeHtml(c.note)}</p>" else ""}
                  <p style="margin-top:40px;color:#555;">দোকানদারের স্বাক্ষর: _____________________</p>
                </div>
                <div class="summary">
                  <div class="row"><span>মোট চালান বিল</span><span>${Formatters.rupee(c.originalBill)}</span></div>
                  ${if (abs(c.rateCutTotal) > 0.005) "<div class='row cut'><span>মোট রেট কাটা</span><span>-${Formatters.rupee(c.rateCutTotal)}</span></div>" else ""}
                  ${if (c.goodsReturn > 0.0) "<div class='row cut'><span>মাল ফেরত বাদ</span><span>-${Formatters.rupee(c.goodsReturn)}</span></div>" else ""}
                  <div class="row highlight"><span>নিট বিল</span><span>${Formatters.rupee(c.netPayable)}</span></div>
                  <div class="row"><span>নগদ ক্যাশ জমা</span><span>${Formatters.rupee(c.cashPaid)}</span></div>
                  <div class="row"><span>অনলাইন / UPI জমা</span><span>${Formatters.rupee(c.onlinePaid)}</span></div>
                  ${if (c.previousDuePaid > 0.0) "<div class='row'><span>পুরনো বাকি আদায়</span><span>${Formatters.rupee(c.previousDuePaid)}</span></div>" else ""}
                  <div class="row"><span>আজকের বাকি</span><span>${Formatters.rupee(c.todayDue)}</span></div>
                  <div class="row"><span>পূর্বের বাকি ছিল</span><span>${Formatters.rupee(existingDueBefore)}</span></div>
                  <div class="row due"><span>বর্তমান মোট বাকি</span><span>${Formatters.rupee(updatedTotalDue)}</span></div>
                </div>
              </div>
              <div class="footer">চালান হিসাব অ্যাপ দ্বারা তৈরি ১০০% অফলাইন A4 রসিদ • ধন্যবাদ!</div>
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
              </style>
            </head>
            <body>
              <div class="header">
                <h1>মালিকের দৈনিক কালেকশন ও ক্যাশ রিপোর্ট</h1>
                <p>তারিখ: ${Formatters.displayDate(dateIso)} • মোট চালান: ${summary.challanCount}টি</p>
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
