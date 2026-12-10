package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.CashCountEntity
import com.example.data.ChallanWithItems
import com.example.data.ExpenseEntity
import com.example.ui.DailySummary
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

/**
 * 100% Offline A4 PDF Generator using native Android PdfDocument + bundled Noto Sans Bengali font.
 * Generates crisp full-page A4 (595 x 842 pt) PDFs for both shop challan receipts and daily boss reports
 * and shares them directly as real .pdf files via FileProvider to WhatsApp or Android Share Sheet.
 */
object OfflineA4PdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 34f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    private fun loadBengaliTypeface(context: Context): Typeface {
        return try {
            ResourcesCompat.getFont(context, R.font.noto_sans_bengali) ?: Typeface.SANS_SERIF
        } catch (_: Exception) {
            Typeface.SANS_SERIF
        }
    }

    private fun createPdfFile(context: Context, fileName: String): File {
        val dir = File(context.cacheDir, "pdfs")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, fileName)
    }

    fun generateChallanA4Pdf(
        context: Context,
        cw: ChallanWithItems,
        existingDueBefore: Double,
        updatedTotalDue: Double,
        lang: AppLang = AppLang.BOTH
    ): File {
        val c = cw.challan
        fun t(bn: String, en: String) = biText(bn, en, lang)
        val tf = loadBengaliTypeface(context)
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = MARGIN

        val primaryColor = Color.parseColor("#0F5C44")
        val darkInk = Color.parseColor("#1A221E")
        val mutedInk = Color.parseColor("#55605A")
        val borderColor = Color.parseColor("#D4CCC0")
        val softBg = Color.parseColor("#F5F2EB")
        val orangeColor = Color.parseColor("#C86D14")
        val redColor = Color.parseColor("#C62828")
        val greenColor = Color.parseColor("#1B7A3E")
        val blueColor = Color.parseColor("#1565C0")

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 18f
            color = Color.WHITE
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 11f
            color = Color.parseColor("#E0F2EB")
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 13f
            color = primaryColor
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 11.5f
            color = darkInk
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 11f
            color = darkInk
        }
        val smallMutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 9.5f
            color = mutedInk
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = borderColor
        }

        // Top A4 Header Banner
        fillPaint.color = primaryColor
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f), 10f, 10f, fillPaint)
        canvas.drawText(t("চালান ও পেমেন্ট রসিদ", "Challan & Payment Receipt"), MARGIN + 16f, y + 29f, titlePaint)
        val invPart = if (c.invoiceNo.isNotBlank()) "${t("ইনভয়েস নং", "Invoice No.")}: ${c.invoiceNo}  •  " else ""
        canvas.drawText(
            "$invPart#${c.id}",
            MARGIN + 16f,
            y + 50f,
            subtitlePaint
        )
        val dateText = "${t("তারিখ", "Date")}: ${Formatters.displayDate(c.dateIso)}"
        val dateWidth = subtitlePaint.measureText(dateText)
        canvas.drawText(dateText, PAGE_WIDTH - MARGIN - 16f - dateWidth, y + 36f, subtitlePaint)
        y += 80f

        // Shop Info Box
        fillPaint.color = softBg
        val shopBoxRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 58f)
        canvas.drawRoundRect(shopBoxRect, 8f, 8f, fillPaint)
        canvas.drawRoundRect(shopBoxRect, 8f, 8f, strokePaint)
        canvas.drawText("${t("দোকানের নাম", "Shop Name")}: ${c.shopName}", MARGIN + 14f, y + 23f, bodyBoldPaint)
        val phoneLine = "${t("মোবাইল", "Mobile")}: ${c.shopPhone.ifBlank { "—" }}"
        canvas.drawText(phoneLine, MARGIN + 14f, y + 43f, bodyPaint)
        val dueHeaderPaint = Paint(bodyBoldPaint).apply { color = if (updatedTotalDue > 0) redColor else greenColor }
        val dueTopText = "${t("মোট বাকি", "Total Due")}: ${Formatters.rupee(updatedTotalDue)}"
        canvas.drawText(dueTopText, PAGE_WIDTH - MARGIN - 14f - dueHeaderPaint.measureText(dueTopText), y + 34f, dueHeaderPaint)
        y += 74f

        // Table Header
        val colSl = MARGIN
        val colName = MARGIN + 28f
        val colQty = MARGIN + 240f
        val colCRate = MARGIN + 300f
        val colARate = MARGIN + 375f
        val colCut = MARGIN + 445f
        val colTotalEnd = PAGE_WIDTH - MARGIN - 8f

        fun drawTableHeader() {
            fillPaint.color = primaryColor
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 28f, fillPaint)
            val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(tf, Typeface.BOLD)
                textSize = 10.5f
                color = Color.WHITE
            }
            canvas.drawText("#", colSl + 8f, y + 18f, thPaint)
            canvas.drawText("মালের বিবরণ", colName, y + 18f, thPaint)
            canvas.drawText("পরিমাণ", colQty, y + 18f, thPaint)
            canvas.drawText("চালান রেট", colCRate, y + 18f, thPaint)
            canvas.drawText("সংশোধিত", colARate, y + 18f, thPaint)
            canvas.drawText("রেট কাটা", colCut, y + 18f, thPaint)
            val totLabel = "মোট (₹)"
            canvas.drawText(totLabel, colTotalEnd - thPaint.measureText(totLabel), y + 18f, thPaint)
            y += 28f
        }

        drawTableHeader()

        // Item Rows
        cw.items.forEachIndexed { idx, item ->
            if (y > PAGE_HEIGHT - 190f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = MARGIN
                drawTableHeader()
            }

            val rowHeight = 28f
            if (idx % 2 == 1) {
                fillPaint.color = Color.parseColor("#FAF8F4")
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, fillPaint)
            }
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, strokePaint)

            val trimmedName = ellipsize(item.productName, bodyPaint, 200f)
            canvas.drawText("${idx + 1}", colSl + 8f, y + 18f, bodyPaint)
            canvas.drawText(trimmedName, colName, y + 18f, bodyBoldPaint)
            canvas.drawText(Formatters.qty(item.quantity), colQty, y + 18f, bodyPaint)
            canvas.drawText(Formatters.rupee(item.challanRate), colCRate, y + 18f, bodyPaint)
            canvas.drawText(Formatters.rupee(item.adjustedRate), colARate, y + 18f, bodyPaint)

            val cutPaint = Paint(bodyPaint).apply {
                color = if (abs(item.rateCutDiff) > 0.005) orangeColor else mutedInk
            }
            val cutTxt = if (abs(item.rateCutDiff) > 0.005) "-${Formatters.rupee(item.rateCutDiff)}" else "—"
            canvas.drawText(cutTxt, colCut, y + 18f, cutPaint)

            val rowTot = Formatters.rupee(item.finalTotal)
            canvas.drawText(rowTot, colTotalEnd - bodyBoldPaint.measureText(rowTot), y + 18f, bodyBoldPaint)
            y += rowHeight
        }

        y += 18f
        if (y > PAGE_HEIGHT - 240f) {
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            y = MARGIN
        }

        // Right-aligned Summary Box + Left Notes
        val summaryLeft = MARGIN + 220f
        val summaryRight = PAGE_WIDTH - MARGIN
        val summaryTop = y

        val summaryRows = buildList {
            add(Triple("মোট চালান বিল (Original Bill)", Formatters.rupee(c.originalBill), darkInk))
            if (abs(c.rateCutTotal) > 0.005) {
                add(Triple("মোট রেট কাটা (Rate Cut)", "- ${Formatters.rupee(c.rateCutTotal)}", orangeColor))
            }
            if (c.goodsReturn > 0.0) {
                add(Triple("মাল ফেরত বাদ (Goods Return)", "- ${Formatters.rupee(c.goodsReturn)}", orangeColor))
            }
            add(Triple("নিট বিল (Net Payable)", Formatters.rupee(c.netPayable), primaryColor))
            add(Triple("নগদ ক্যাশ জমা (Cash Paid)", Formatters.rupee(c.cashPaid), greenColor))
            add(Triple("অনলাইন / UPI জমা (Online)", Formatters.rupee(c.onlinePaid), blueColor))
            if (c.previousDuePaid > 0.0) {
                add(Triple("পুরনো বাকি আদায় (Old Due Paid)", Formatters.rupee(c.previousDuePaid), greenColor))
            }
            add(Triple("আজকের বাকি (Today's Due)", Formatters.rupee(c.todayDue), if (c.todayDue > 0) redColor else greenColor))
            add(Triple("পূর্বের বাকি ছিল (Previous Due)", Formatters.rupee(existingDueBefore), darkInk))
            add(Triple("বর্তমান মোট বাকি (Total Shop Due)", Formatters.rupee(updatedTotalDue), if (updatedTotalDue > 0) redColor else greenColor))
        }

        val boxHeight = summaryRows.size * 24f + 22f
        fillPaint.color = softBg
        canvas.drawRoundRect(RectF(summaryLeft, summaryTop, summaryRight, summaryTop + boxHeight), 8f, 8f, fillPaint)
        canvas.drawRoundRect(RectF(summaryLeft, summaryTop, summaryRight, summaryTop + boxHeight), 8f, 8f, strokePaint)

        var sy = summaryTop + 20f
        summaryRows.forEachIndexed { idx, (label, value, color) ->
            val isBold = idx == summaryRows.lastIndex || label.startsWith("নিট বিল")
            val lp = Paint(if (isBold) bodyBoldPaint else bodyPaint).apply {
                this.color = if (isBold) color else darkInk
            }
            val vp = Paint(bodyBoldPaint).apply { this.color = color }
            canvas.drawText(label, summaryLeft + 12f, sy, lp)
            canvas.drawText(value, summaryRight - 12f - vp.measureText(value), sy, vp)
            if (idx < summaryRows.lastIndex) {
                canvas.drawLine(summaryLeft + 10f, sy + 6f, summaryRight - 10f, sy + 6f, strokePaint)
            }
            sy += 24f
        }

        // Left side notes / signature box
        if (c.note.isNotBlank()) {
            canvas.drawText("নোট / মন্তব্য:", MARGIN, summaryTop + 18f, headingPaint)
            canvas.drawText(ellipsize(c.note, bodyPaint, 200f), MARGIN, summaryTop + 38f, bodyPaint)
        }
        canvas.drawText("দোকানদারের স্বাক্ষর: ________________", MARGIN, summaryTop + boxHeight - 8f, smallMutedPaint)

        // Footer
        val footerY = PAGE_HEIGHT - 24f
        canvas.drawLine(MARGIN, footerY - 14f, PAGE_WIDTH - MARGIN, footerY - 14f, strokePaint)
        canvas.drawText("চালান হিসাব — ১০০% অফলাইন A4 রসিদ", MARGIN, footerY, smallMutedPaint)
        val pageLabel = "পৃষ্ঠা $pageNum"
        canvas.drawText(pageLabel, PAGE_WIDTH - MARGIN - smallMutedPaint.measureText(pageLabel), footerY, smallMutedPaint)

        doc.finishPage(page)

        val safeShop = c.shopName.replace(Regex("[^a-zA-Z0-9\\u0980-\\u09FF]+"), "_").take(24).ifBlank { "Shop" }
        val outFile = createPdfFile(context, "Chalan_${safeShop}_${c.dateIso}.pdf")
        FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
        doc.close()
        return outFile
    }

    fun generateBossDailyA4Pdf(
        context: Context,
        dateIso: String,
        summary: DailySummary,
        expenses: List<ExpenseEntity>,
        cashCount: CashCountEntity,
        challans: List<ChallanWithItems>,
        lang: AppLang = AppLang.BOTH
    ): File {
        fun t(bn: String, en: String) = biText(bn, en, lang)
        val tf = loadBengaliTypeface(context)
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = MARGIN

        val primaryColor = Color.parseColor("#0F5C44")
        val darkInk = Color.parseColor("#1A221E")
        val mutedInk = Color.parseColor("#55605A")
        val borderColor = Color.parseColor("#D4CCC0")
        val softBg = Color.parseColor("#F5F2EB")
        val orangeColor = Color.parseColor("#C86D14")
        val redColor = Color.parseColor("#C62828")
        val greenColor = Color.parseColor("#1B7A3E")
        val blueColor = Color.parseColor("#1565C0")

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 21f
            color = Color.WHITE
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 11.5f
            color = Color.parseColor("#E0F2EB")
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 13.5f
            color = primaryColor
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 11.5f
            color = darkInk
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 11f
            color = darkInk
        }
        val smallMutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 9.5f
            color = mutedInk
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = borderColor
        }

        // Top A4 Header
        fillPaint.color = primaryColor
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f), 10f, 10f, fillPaint)
        canvas.drawText("মালিকের দৈনিক কালেকশন ও ক্যাশ রিপোর্ট", MARGIN + 16f, y + 30f, titlePaint)
        canvas.drawText(
            "তারিখ: ${Formatters.displayDate(dateIso)}  •  মোট চালান: ${summary.challanCount}টি",
            MARGIN + 16f,
            y + 50f,
            subtitlePaint
        )
        y += 80f

        // 1. Boss Settlement Breakdown Box
        canvas.drawText("১. দৈনিক কালেকশন ও নিট ক্যাশ হিসাব", MARGIN, y, sectionPaint)
        y += 10f
        val breakdownRows = listOf(
            Triple("আজকের মোট কালেকশন (ক্যাশ + UPI)", Formatters.rupee(summary.totalCollection), primaryColor),
            Triple("আজকের মোট ক্যাশ আদায় (বিল ${Formatters.rupee(summary.todayBillCash)} + পুরনো বাকি ${Formatters.rupee(summary.previousDueCash)})", Formatters.rupee(summary.totalCashInHand), greenColor),
            Triple("আজকের মোট অনলাইন / UPI জমা", Formatters.rupee(summary.totalOnlineUpi), blueColor),
            Triple("মোট চালান বিল / রেট কাটা / আজকের বাকি", "${Formatters.rupee(summary.totalOriginalBill)} / ${Formatters.rupee(summary.totalRateCut)} / ${Formatters.rupee(summary.totalRemainingDue)}", darkInk),
            Triple("মোট খরচ বাদ (টিফিন, তেল ও অন্যান্য)", "- ${Formatters.rupee(summary.totalExpenses)}", orangeColor),
            Triple("মালিককে দেওয়ার নিট ক্যাশ (Net Cash to Handover)", Formatters.rupee(summary.netCashToHandover), primaryColor)
        )
        val bBoxH = breakdownRows.size * 26f + 16f
        fillPaint.color = softBg
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + bBoxH), 8f, 8f, fillPaint)
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + bBoxH), 8f, 8f, strokePaint)
        var by = y + 22f
        breakdownRows.forEachIndexed { idx, (lbl, valStr, col) ->
            val isHero = idx == breakdownRows.lastIndex || idx == 0
            val lp = Paint(if (isHero) bodyBoldPaint else bodyPaint).apply { color = if (isHero) col else darkInk }
            val vp = Paint(bodyBoldPaint).apply { color = col; textSize = if (isHero) 13f else 11.5f }
            canvas.drawText(lbl, MARGIN + 12f, by, lp)
            canvas.drawText(valStr, PAGE_WIDTH - MARGIN - 12f - vp.measureText(valStr), by, vp)
            if (idx < breakdownRows.lastIndex) {
                canvas.drawLine(MARGIN + 10f, by + 7f, PAGE_WIDTH - MARGIN - 10f, by + 7f, strokePaint)
            }
            by += 26f
        }
        y += bBoxH + 18f

        // 2. Two-column side-by-side: Expenses Breakdown (Left) + Physical Note Counter (Right)
        val colGap = 14f
        val halfW = (CONTENT_WIDTH - colGap) / 2f
        val leftX = MARGIN
        val rightX = MARGIN + halfW + colGap
        val splitTopY = y

        // Left: Expenses list
        canvas.drawText("২. দৈনিক খরচের বিবরণ (${expenses.size}টি)", leftX, splitTopY, sectionPaint)
        var ey = splitTopY + 12f
        val expBoxH = (expenses.size.coerceAtLeast(1) * 24f) + 38f
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(RectF(leftX, ey, leftX + halfW, ey + expBoxH), 8f, 8f, fillPaint)
        canvas.drawRoundRect(RectF(leftX, ey, leftX + halfW, ey + expBoxH), 8f, 8f, strokePaint)
        ey += 20f
        if (expenses.isEmpty()) {
            canvas.drawText("আজ কোনো খরচ নেই", leftX + 10f, ey, smallMutedPaint)
            ey += 24f
        } else {
            expenses.forEach { e ->
                val txt = if (e.note.isNotBlank()) "${e.category} (${e.note})" else e.category
                canvas.drawText(ellipsize(txt, bodyPaint, halfW - 84f), leftX + 10f, ey, bodyPaint)
                val amtStr = Formatters.rupee(e.amount)
                val ep = Paint(bodyBoldPaint).apply { color = orangeColor }
                canvas.drawText(amtStr, leftX + halfW - 10f - ep.measureText(amtStr), ey, ep)
                ey += 24f
            }
        }
        canvas.drawLine(leftX + 8f, ey - 10f, leftX + halfW - 8f, ey - 10f, strokePaint)
        canvas.drawText("মোট খরচ", leftX + 10f, ey + 6f, bodyBoldPaint)
        val totExpStr = Formatters.rupee(summary.totalExpenses)
        val epTot = Paint(bodyBoldPaint).apply { color = orangeColor }
        canvas.drawText(totExpStr, leftX + halfW - 10f - epTot.measureText(totExpStr), ey + 6f, epTot)

        // Right: Note Counter Table
        canvas.drawText("৩. নোটের হিসাব (ক্যাশ মিলান)", rightX, splitTopY, sectionPaint)
        var ny = splitTopY + 12f
        val noteLines = listOf(
            "₹500 × ${cashCount.n500}" to Formatters.rupee(cashCount.n500 * 500.0),
            "₹200 × ${cashCount.n200}" to Formatters.rupee(cashCount.n200 * 200.0),
            "₹100 × ${cashCount.n100}" to Formatters.rupee(cashCount.n100 * 100.0),
            "₹50 × ${cashCount.n50}" to Formatters.rupee(cashCount.n50 * 50.0),
            "₹20 × ${cashCount.n20}" to Formatters.rupee(cashCount.n20 * 20.0),
            "₹10 × ${cashCount.n10}" to Formatters.rupee(cashCount.n10 * 10.0),
            "কয়েন / খুচরো" to Formatters.rupee(cashCount.coinsAmount)
        )
        val noteBoxH = noteLines.size * 22f + 54f
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(RectF(rightX, ny, rightX + halfW, ny + noteBoxH), 8f, 8f, fillPaint)
        canvas.drawRoundRect(RectF(rightX, ny, rightX + halfW, ny + noteBoxH), 8f, 8f, strokePaint)
        ny += 20f
        noteLines.forEach { (denom, totalStr) ->
            canvas.drawText(denom, rightX + 10f, ny, bodyPaint)
            canvas.drawText(totalStr, rightX + halfW - 10f - bodyBoldPaint.measureText(totalStr), ny, bodyBoldPaint)
            ny += 22f
        }
        canvas.drawLine(rightX + 8f, ny - 10f, rightX + halfW - 8f, ny - 10f, strokePaint)
        canvas.drawText("পকেটে মোট নগদ", rightX + 10f, ny + 6f, bodyBoldPaint)
        val grandStr = Formatters.rupee(cashCount.grandTotal)
        val gp = Paint(bodyBoldPaint).apply { color = primaryColor }
        canvas.drawText(grandStr, rightX + halfW - 10f - gp.measureText(grandStr), ny + 6f, gp)

        val diff = cashCount.grandTotal - summary.netCashToHandover
        val statusText = when {
            abs(diff) < 0.01 -> "হিসাব একদম মিলে গেছে!"
            diff < 0 -> "${Formatters.rupee(abs(diff))} কম আছে"
            else -> "${Formatters.rupee(diff)} বেশি আছে"
        }
        val statusPaint = Paint(bodyBoldPaint).apply {
            color = when {
                abs(diff) < 0.01 -> greenColor
                diff < 0 -> redColor
                else -> orangeColor
            }
            textSize = 10.5f
        }
        canvas.drawText(statusText, rightX + 10f, ny + 26f, statusPaint)

        y = splitTopY + 12f + maxOf(expBoxH, noteBoxH) + 22f

        // 4. Shop-wise Challan Summary Table for the Date
        if (challans.isNotEmpty()) {
            if (y > PAGE_HEIGHT - 120f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = MARGIN
            }
            canvas.drawText("৪. আজকের দোকানভিত্তিক চালান তালিকা (${challans.size}টি)", MARGIN, y, sectionPaint)
            y += 10f

            fun drawChallanHeader() {
                fillPaint.color = primaryColor
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 25f, fillPaint)
                val th = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.create(tf, Typeface.BOLD)
                    textSize = 10f
                    color = Color.WHITE
                }
                canvas.drawText("দোকানের নাম", MARGIN + 8f, y + 16f, th)
                canvas.drawText("নিট বিল", MARGIN + 195f, y + 16f, th)
                canvas.drawText("নগদ জমা", MARGIN + 265f, y + 16f, th)
                canvas.drawText("UPI জমা", MARGIN + 335f, y + 16f, th)
                canvas.drawText("পুরনো আদায়", MARGIN + 400f, y + 16f, th)
                val dueHdr = "বাকি"
                canvas.drawText(dueHdr, PAGE_WIDTH - MARGIN - 8f - th.measureText(dueHdr), y + 16f, th)
                y += 25f
            }

            drawChallanHeader()
            challans.forEachIndexed { idx, cw ->
                if (y > PAGE_HEIGHT - 60f) {
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                    canvas = page.canvas
                    y = MARGIN
                    drawChallanHeader()
                }
                val c = cw.challan
                val rh = 24f
                if (idx % 2 == 1) {
                    fillPaint.color = Color.parseColor("#FAF8F4")
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rh, fillPaint)
                }
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rh, strokePaint)
                canvas.drawText(ellipsize("${idx + 1}. ${c.shopName}", bodyPaint, 180f), MARGIN + 8f, y + 16f, bodyPaint)
                canvas.drawText(Formatters.rupee(c.netPayable), MARGIN + 195f, y + 16f, bodyBoldPaint)
                canvas.drawText(Formatters.rupee(c.cashPaid), MARGIN + 265f, y + 16f, bodyPaint)
                canvas.drawText(Formatters.rupee(c.onlinePaid), MARGIN + 335f, y + 16f, bodyPaint)
                canvas.drawText(Formatters.rupee(c.previousDuePaid), MARGIN + 400f, y + 16f, bodyPaint)
                val dueStr = Formatters.rupee(c.todayDue)
                val dp = Paint(bodyBoldPaint).apply { color = if (c.todayDue > 0) redColor else greenColor }
                canvas.drawText(dueStr, PAGE_WIDTH - MARGIN - 8f - dp.measureText(dueStr), y + 16f, dp)
                y += rh
            }
        }

        // Footer
        val footerY = PAGE_HEIGHT - 24f
        canvas.drawLine(MARGIN, footerY - 14f, PAGE_WIDTH - MARGIN, footerY - 14f, strokePaint)
        canvas.drawText("চালান হিসাব — ১০০% অফলাইন A4 দৈনিক রিপোর্ট", MARGIN, footerY, smallMutedPaint)
        val pageLabel = "পৃষ্ঠা $pageNum"
        canvas.drawText(pageLabel, PAGE_WIDTH - MARGIN - smallMutedPaint.measureText(pageLabel), footerY, smallMutedPaint)

        doc.finishPage(page)

        val outFile = createPdfFile(context, "Boss_Daily_Report_${dateIso}.pdf")
        FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
        doc.close()
        return outFile
    }

    fun sharePdfFile(context: Context, pdfFile: File, title: String) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "PDF ফাইল শেয়ার করুন (WhatsApp)"))
        } catch (_: Exception) {
            Toast.makeText(context, "PDF ফাইল শেয়ার করা যায়নি", Toast.LENGTH_SHORT).show()
        }
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }
}
