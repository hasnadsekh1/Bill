package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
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
 * 100% Offline A4 PDF & High-Res 2x PNG Image Generator using native Android Canvas + PdfDocument
 * and bundled Noto Sans Bengali font.
 * Renders the exact Traditional Challan Design (চালান) and Boss Daily Settlement Report with
 * permanent branding ("প্রস্তুতকারক / Prepared by: হাসনাদ সেখ (Hasnad Sekh)").
 */
object OfflineA4PdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val IMG_WIDTH = 1240
    private const val IMG_HEIGHT = 1754
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    private fun loadBengaliTypeface(context: Context): Typeface {
        return try {
            ResourcesCompat.getFont(context, R.font.noto_sans_bengali) ?: Typeface.SANS_SERIF
        } catch (_: Exception) {
            Typeface.SANS_SERIF
        }
    }

    private fun createCacheFile(context: Context, folder: String, fileName: String): File {
        val dir = File(context.cacheDir, folder)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, fileName)
    }

    // -------------------------------------------------------------------------
    // 1. TRADITIONAL CHALLAN DRAWING (Shared by A4 PDF & High-Res PNG Image)
    // -------------------------------------------------------------------------

    private fun drawTraditionalChallanOnCanvas(
        canvas: Canvas,
        tf: Typeface,
        cw: ChallanWithItems,
        existingDueBefore: Double,
        updatedTotalDue: Double,
        lang: AppLang
    ) {
        val c = cw.challan
        val validItems = cw.items.filter { it.productName.isNotBlank() && it.quantity > 0.0 }
        fun t(bn: String, en: String) = biText(bn, en, lang)

        val inkBlack = Color.parseColor("#111613")
        val darkGreen = Color.parseColor("#0F5C44")
        val mutedInk = Color.parseColor("#4D5752")
        val tableBorder = Color.parseColor("#1A221E")
        val lightHeaderBg = Color.parseColor("#ECEEEB")
        val zebraBg = Color.parseColor("#F8F9F7")
        val orangeColor = Color.parseColor("#B85B0A")
        val redColor = Color.parseColor("#C62828")
        val greenColor = Color.parseColor("#1B7A3E")
        val blueColor = Color.parseColor("#1565C0")

        // White paper background
        canvas.drawColor(Color.WHITE)

        // Subtle outer border frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            color = Color.parseColor("#C8C2B8")
        }
        canvas.drawRect(18f, 18f, PAGE_WIDTH - 18f, PAGE_HEIGHT - 18f, framePaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 24f
            color = inkBlack
            textAlign = Paint.Align.CENTER
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 12f
            color = inkBlack
        }
        val regularPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 11.5f
            color = inkBlack
        }
        val smallMutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 9.5f
            color = mutedInk
        }
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 10.5f
            color = inkBlack
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = tableBorder
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        var y = MARGIN + 22f

        // Centered bold underlined title: চালান / CHALLAN
        val mainTitle = when (lang) {
            AppLang.BN -> "চালান"
            AppLang.EN -> "CHALLAN"
            AppLang.BOTH -> "চালান / CHALLAN"
        }
        canvas.drawText(mainTitle, PAGE_WIDTH / 2f, y, titlePaint)
        val titleHalfW = titlePaint.measureText(mainTitle) / 2f
        val underlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkBlack
            strokeWidth = 1.8f
        }
        canvas.drawLine(PAGE_WIDTH / 2f - titleHalfW - 6f, y + 5f, PAGE_WIDTH / 2f + titleHalfW + 6f, y + 5f, underlinePaint)
        y += 28f

        // Header Meta: Left (Buyer Name & Date) + Right (Invoice No. ONLY if entered)
        val buyerLabel = t("ক্রেতার নাম", "Buyer Name")
        val dateLabel = t("তারিখ", "Date")
        val formattedDate = ChallanBranding.formatDateDDMMYYYY(c.dateIso)
        val shownDate = if (lang == AppLang.BN) AmountInWords.toBengaliDigits(formattedDate) else formattedDate

        canvas.drawText("$buyerLabel: ${c.shopName}", MARGIN, y, boldPaint)
        if (c.invoiceNo.isNotBlank()) {
            val invText = "${t("ইনভয়েস নং", "Invoice No.")}: ${c.invoiceNo}"
            canvas.drawText(invText, PAGE_WIDTH - MARGIN - boldPaint.measureText(invText), y, boldPaint)
        }
        y += 18f

        canvas.drawText("$dateLabel: $shownDate", MARGIN, y, regularPaint)
        if (c.shopPhone.isNotBlank()) {
            val phoneText = "${t("মোবাইল", "Mobile")}: ${c.shopPhone}"
            canvas.drawText(phoneText, PAGE_WIDTH - MARGIN - regularPaint.measureText(phoneText), y, regularPaint)
        }
        y += 16f

        // Crisp 5-column bordered table: ক্রম | বিবরণ | পরিমাণ | একক মূল্য (টাকা) | মোট মূল্য (টাকা)
        val x0 = MARGIN
        val x1 = x0 + 38f       // ক্রম
        val x2 = x1 + 224f      // বিবরণ
        val x3 = x2 + 86f       // পরিমাণ
        val x4 = x3 + 88f       // একক মূল্য (টাকা)
        val x5 = PAGE_WIDTH - MARGIN // মোট মূল্য (টাকা)

        val headerH = 30f
        fillPaint.color = lightHeaderBg
        canvas.drawRect(x0, y, x5, y + headerH, fillPaint)
        canvas.drawRect(x0, y, x5, y + headerH, borderPaint)
        canvas.drawLine(x1, y, x1, y + headerH, borderPaint)
        canvas.drawLine(x2, y, x2, y + headerH, borderPaint)
        canvas.drawLine(x3, y, x3, y + headerH, borderPaint)
        canvas.drawLine(x4, y, x4, y + headerH, borderPaint)

        val hSl = when (lang) { AppLang.BN -> "ক্রম"; AppLang.EN -> "Sl."; AppLang.BOTH -> "ক্রম" }
        val hDesc = when (lang) { AppLang.BN -> "বিবরণ"; AppLang.EN -> "Item"; AppLang.BOTH -> "বিবরণ / Item" }
        val hQty = when (lang) { AppLang.BN -> "পরিমাণ"; AppLang.EN -> "Qty"; AppLang.BOTH -> "পরিমাণ" }
        val hUnitRate = when (lang) { AppLang.BN -> "একক মূল্য (টাকা)"; AppLang.EN -> "Unit Price"; AppLang.BOTH -> "একক মূল্য" }
        val hTotal = when (lang) { AppLang.BN -> "মোট মূল্য (টাকা)"; AppLang.EN -> "Total (₹)"; AppLang.BOTH -> "মোট মূল্য" }

        drawCenteredText(canvas, hSl, (x0 + x1) / 2f, y + 19f, tableHeaderPaint)
        canvas.drawText(hDesc, x1 + 6f, y + 19f, tableHeaderPaint)
        drawCenteredText(canvas, hQty, (x2 + x3) / 2f, y + 19f, tableHeaderPaint)
        drawCenteredText(canvas, hUnitRate, (x3 + x4) / 2f, y + 19f, tableHeaderPaint)
        drawCenteredText(canvas, hTotal, (x4 + x5) / 2f, y + 19f, tableHeaderPaint)
        y += headerH

        // Dynamic Item Rows (strictly non-empty entered items)
        val maxRowsVisible = ((PAGE_HEIGHT - 270f - y) / 24f).toInt().coerceAtLeast(1)
        val displayItems = validItems.take(maxRowsVisible)
        displayItems.forEachIndexed { idx, item ->
            val hasRateCut = abs(item.challanRate - item.adjustedRate) > 0.005
            val rowH = if (hasRateCut) 30f else 24f

            if (idx % 2 == 1) {
                fillPaint.color = zebraBg
                canvas.drawRect(x0, y, x5, y + rowH, fillPaint)
            }
            canvas.drawRect(x0, y, x5, y + rowH, borderPaint)
            canvas.drawLine(x1, y, x1, y + rowH, borderPaint)
            canvas.drawLine(x2, y, x2, y + rowH, borderPaint)
            canvas.drawLine(x3, y, x3, y + rowH, borderPaint)
            canvas.drawLine(x4, y, x4, y + rowH, borderPaint)

            val slStr = if (lang == AppLang.BN) AmountInWords.toBengaliDigits("${idx + 1}") else "${idx + 1}"
            drawCenteredText(canvas, slStr, (x0 + x1) / 2f, y + 16f, regularPaint)

            val nameStr = ellipsize(item.productName, regularPaint, (x2 - x1) - 10f)
            canvas.drawText(nameStr, x1 + 6f, y + 16f, regularPaint)

            val qtyStr = ChallanBranding.formatQtyWithUnit(item.quantity, item.unit, lang)
            drawCenteredText(canvas, ellipsize(qtyStr, regularPaint, (x3 - x2) - 6f), (x2 + x3) / 2f, y + 16f, regularPaint)

            val rateStr = AmountInWords.formatTakaPlain(item.adjustedRate, lang)
            canvas.drawText(rateStr, x4 - 6f - regularPaint.measureText(rateStr), y + 16f, regularPaint)
            if (hasRateCut) {
                val origSub = "(${AmountInWords.formatTakaPlain(item.challanRate, lang)})"
                val cutSubPaint = Paint(smallMutedPaint).apply { textSize = 8f; color = orangeColor }
                canvas.drawText(origSub, x4 - 6f - cutSubPaint.measureText(origSub), y + 26f, cutSubPaint)
            }

            val totStr = AmountInWords.formatTakaPlain(item.finalTotal, lang)
            canvas.drawText(totStr, x5 - 6f - boldPaint.measureText(totStr), y + 16f, boldPaint)
            y += rowH
        }

        // Right-aligned Total & Amount in Words right below table
        y += 22f
        val grandTakaStr = AmountInWords.formatTakaPlain(c.netPayable, lang)
        val totalLine = when (lang) {
            AppLang.BN -> "মোট টাকা: $grandTakaStr টাকা"
            AppLang.EN -> "Total Amount: ₹$grandTakaStr"
            AppLang.BOTH -> "মোট টাকা / Total: $grandTakaStr টাকা"
        }
        val grandPaint = Paint(boldPaint).apply { textSize = 14f; color = inkBlack }
        canvas.drawText(totalLine, x5 - grandPaint.measureText(totalLine), y, grandPaint)
        y += 17f

        val wordsLine = AmountInWords.inWords(c.netPayable, lang)
        val wordsPaint = Paint(regularPaint).apply {
            textSize = 10.5f
            color = Color.parseColor("#2A332E")
        }
        // Wrap words line if long
        val maxWordsW = CONTENT_WIDTH
        if (wordsPaint.measureText(wordsLine) <= maxWordsW) {
            canvas.drawText(wordsLine, x5 - wordsPaint.measureText(wordsLine), y, wordsPaint)
            y += 18f
        } else {
            val mid = wordsLine.length / 2
            val splitAt = wordsLine.lastIndexOf(' ', mid).takeIf { it > 0 } ?: mid
            val p1 = wordsLine.substring(0, splitAt)
            val p2 = wordsLine.substring(splitAt).trim()
            canvas.drawText(p1, x5 - wordsPaint.measureText(p1), y, wordsPaint)
            y += 14f
            canvas.drawText(p2, x5 - wordsPaint.measureText(p2), y, wordsPaint)
            y += 18f
        }

        // Strictly NON-ZERO (> 0.005) Adjustment & Payment Lines ONLY
        val nonZeroLines = buildList {
            if (abs(c.rateCutTotal) > 0.005) {
                add(Triple(t("মোট রেট কাটা", "Rate Cut"), "- ${Formatters.rupee(c.rateCutTotal)}", orangeColor))
            }
            if (c.goodsReturn > 0.005) {
                add(Triple(t("মাল ফেরত বাদ", "Goods Return"), "- ${Formatters.rupee(c.goodsReturn)}", orangeColor))
            }
            if (c.cashPaid > 0.005) {
                add(Triple(t("নগদ ক্যাশ জমা", "Cash Paid"), Formatters.rupee(c.cashPaid), greenColor))
            }
            if (c.onlinePaid > 0.005) {
                add(Triple(t("অনলাইন / UPI জমা", "Online / UPI"), Formatters.rupee(c.onlinePaid), blueColor))
            }
            if (c.previousDuePaid > 0.005) {
                add(Triple(t("পুরনো বাকি আদায়", "Old Due Paid"), Formatters.rupee(c.previousDuePaid), greenColor))
            }
            if (c.todayDue > 0.005) {
                add(Triple(t("আজকের বাকি", "Today's Due"), Formatters.rupee(c.todayDue), redColor))
            }
            if (existingDueBefore > 0.005 && abs(updatedTotalDue - c.todayDue) > 0.005) {
                add(Triple(t("পূর্বের বাকি ছিল", "Previous Due"), Formatters.rupee(existingDueBefore), mutedInk))
            }
            if (updatedTotalDue > 0.005 && (c.todayDue <= 0.005 || abs(updatedTotalDue - c.todayDue) > 0.005)) {
                add(Triple(t("বর্তমান মোট বাকি", "Total Shop Due"), Formatters.rupee(updatedTotalDue), redColor))
            }
        }

        if (nonZeroLines.isNotEmpty()) {
            val boxW = 290f
            val boxLeft = x5 - boxW
            val boxH = nonZeroLines.size * 20f + 14f
            if (y + boxH < PAGE_HEIGHT - 84f) {
                fillPaint.color = Color.parseColor("#FAF9F6")
                canvas.drawRoundRect(RectF(boxLeft, y, x5, y + boxH), 6f, 6f, fillPaint)
                val lightBorder = Paint(borderPaint).apply { color = Color.parseColor("#CFC8BC"); strokeWidth = 0.9f }
                canvas.drawRoundRect(RectF(boxLeft, y, x5, y + boxH), 6f, 6f, lightBorder)

                var sy = y + 17f
                nonZeroLines.forEachIndexed { i, (label, value, col) ->
                    val lp = Paint(regularPaint).apply { textSize = 10.5f; color = inkBlack }
                    val vp = Paint(boldPaint).apply { textSize = 10.5f; color = col }
                    canvas.drawText(label, boxLeft + 10f, sy, lp)
                    canvas.drawText(value, x5 - 10f - vp.measureText(value), sy, vp)
                    if (i < nonZeroLines.lastIndex) {
                        val divP = Paint(lightBorder).apply { color = Color.parseColor("#E6E0D6") }
                        canvas.drawLine(boxLeft + 8f, sy + 5f, x5 - 8f, sy + 5f, divP)
                    }
                    sy += 20f
                }
            }
        }

        // Optional Note on bottom-left above signature
        if (c.note.isNotBlank()) {
            val noteText = "${t("নোট", "Note")}: ${ellipsize(c.note, regularPaint, 220f)}"
            canvas.drawText(noteText, MARGIN, PAGE_HEIGHT - 84f, regularPaint)
        }

        // Bottom Footer: Signature (Left) & Hasnad Sekh Branding (Right)
        val sigY = PAGE_HEIGHT - 54f
        val sigLabel = when (lang) {
            AppLang.BN -> "স্বাক্ষর: ______________________"
            AppLang.EN -> "Signature: ______________________"
            AppLang.BOTH -> "স্বাক্ষর / Signature: __________________"
        }
        canvas.drawText(sigLabel, MARGIN, sigY, regularPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 9.5f
            color = darkGreen
        }
        val brandLine = ChallanBranding.PREPARED_BY
        canvas.drawText(brandLine, PAGE_WIDTH - MARGIN - brandPaint.measureText(brandLine), sigY, brandPaint)

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCD6CC")
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 36f, dividerPaint)
        drawCenteredText(canvas, ChallanBranding.HEADER_FOOTER_BANNER, PAGE_WIDTH / 2f, PAGE_HEIGHT - 24f, smallMutedPaint)
    }

    fun generateChallanA4Pdf(
        context: Context,
        cw: ChallanWithItems,
        existingDueBefore: Double,
        updatedTotalDue: Double,
        lang: AppLang = AppLang.BOTH
    ): File {
        val tf = loadBengaliTypeface(context)
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
        drawTraditionalChallanOnCanvas(page.canvas, tf, cw, existingDueBefore, updatedTotalDue, lang)
        doc.finishPage(page)

        val c = cw.challan
        val safeShop = c.shopName.replace(Regex("[^a-zA-Z0-9\\u0980-\\u09FF]+"), "_").take(24).ifBlank { "Shop" }
        val outFile = createCacheFile(context, "pdfs", "Chalan_${safeShop}_${c.dateIso}.pdf")
        FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
        doc.close()
        return outFile
    }

    fun generateChallanPngImage(
        context: Context,
        cw: ChallanWithItems,
        existingDueBefore: Double,
        updatedTotalDue: Double,
        lang: AppLang = AppLang.BOTH
    ): File {
        val tf = loadBengaliTypeface(context)
        val bitmap = Bitmap.createBitmap(IMG_WIDTH, IMG_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scaleX = IMG_WIDTH.toFloat() / PAGE_WIDTH.toFloat()
        val scaleY = IMG_HEIGHT.toFloat() / PAGE_HEIGHT.toFloat()
        canvas.scale(scaleX, scaleY)
        drawTraditionalChallanOnCanvas(canvas, tf, cw, existingDueBefore, updatedTotalDue, lang)

        val c = cw.challan
        val safeShop = c.shopName.replace(Regex("[^a-zA-Z0-9\\u0980-\\u09FF]+"), "_").take(24).ifBlank { "Shop" }
        val outFile = createCacheFile(context, "images", "Chalan_${safeShop}_${c.dateIso}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()
        return outFile
    }

    // -------------------------------------------------------------------------
    // 2. BOSS DAILY SETTLEMENT REPORT (Shared by A4 PDF & High-Res PNG Image)
    // -------------------------------------------------------------------------

    private fun drawBossReportPageOnCanvas(
        canvas: Canvas,
        tf: Typeface,
        dateIso: String,
        summary: DailySummary,
        expenses: List<ExpenseEntity>,
        cashCount: CashCountEntity,
        challans: List<ChallanWithItems>,
        lang: AppLang
    ) {
        fun t(bn: String, en: String) = biText(bn, en, lang)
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

        canvas.drawColor(Color.WHITE)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 18.5f
            color = Color.WHITE
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 10.5f
            color = Color.parseColor("#E0F2EB")
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 12.5f
            color = primaryColor
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 10.8f
            color = darkInk
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 10.5f
            color = darkInk
        }
        val smallMutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = 9.2f
            color = mutedInk
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = borderColor
        }

        // Top Banner
        fillPaint.color = primaryColor
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 62f), 10f, 10f, fillPaint)
        canvas.drawText(t("মালিকের দৈনিক কালেকশন ও ক্যাশ রিপোর্ট", "Daily Boss Collection & Cash Report"), MARGIN + 14f, y + 27f, titlePaint)
        canvas.drawText(
            "${t("তারিখ", "Date")}: ${ChallanBranding.formatDateDDMMYYYY(dateIso)}  •  ${t("মোট চালান", "Challans")}: ${summary.challanCount}",
            MARGIN + 14f,
            y + 47f,
            subtitlePaint
        )
        y += 74f

        // 1. Settlement Breakdown Box
        canvas.drawText(t("১. দৈনিক কালেকশন ও নিট ক্যাশ হিসাব", "1. Daily Collection & Net Cash Breakdown"), MARGIN, y, sectionPaint)
        y += 8f
        val breakdownRows = listOf(
            Triple(t("আজকের মোট কালেকশন (ক্যাশ + UPI)", "Total Collection (Cash + UPI)"), Formatters.rupee(summary.totalCollection), primaryColor),
            Triple(t("মোট ক্যাশ আদায় (বিল + পুরনো বাকি)", "Gross Cash (Today + Old Due)"), Formatters.rupee(summary.totalCashInHand), greenColor),
            Triple(t("মোট অনলাইন / UPI জমা", "Total Online / UPI"), Formatters.rupee(summary.totalOnlineUpi), blueColor),
            Triple(t("মোট চালান বিল / রেট কাটা / বাকি", "Total Bill / Rate Cut / Due"), "${Formatters.rupee(summary.totalOriginalBill)} / ${Formatters.rupee(summary.totalRateCut)} / ${Formatters.rupee(summary.totalRemainingDue)}", darkInk),
            Triple(t("মোট খরচ বাদ (টিফিন, তেল ও অন্যান্য)", "Total Expenses Deducted"), "- ${Formatters.rupee(summary.totalExpenses)}", orangeColor),
            Triple(t("মালিককে দেওয়ার নিট ক্যাশ", "Net Cash to Handover"), Formatters.rupee(summary.netCashToHandover), primaryColor)
        )
        val bBoxH = breakdownRows.size * 24f + 14f
        fillPaint.color = softBg
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + bBoxH), 8f, 8f, fillPaint)
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + bBoxH), 8f, 8f, strokePaint)
        var by = y + 20f
        breakdownRows.forEachIndexed { idx, (lbl, valStr, col) ->
            val isHero = idx == breakdownRows.lastIndex || idx == 0
            val lp = Paint(if (isHero) bodyBoldPaint else bodyPaint).apply { color = if (isHero) col else darkInk }
            val vp = Paint(bodyBoldPaint).apply { color = col; textSize = if (isHero) 12.2f else 10.8f }
            canvas.drawText(ellipsize(lbl, lp, CONTENT_WIDTH - 155f), MARGIN + 10f, by, lp)
            canvas.drawText(valStr, PAGE_WIDTH - MARGIN - 10f - vp.measureText(valStr), by, vp)
            if (idx < breakdownRows.lastIndex) {
                canvas.drawLine(MARGIN + 8f, by + 6f, PAGE_WIDTH - MARGIN - 8f, by + 6f, strokePaint)
            }
            by += 24f
        }
        y += bBoxH + 16f

        // 2. Two columns: Expenses (Left) + Physical Notes (Right)
        val colGap = 12f
        val halfW = (CONTENT_WIDTH - colGap) / 2f
        val leftX = MARGIN
        val rightX = MARGIN + halfW + colGap
        val splitTopY = y

        canvas.drawText("${t("২. খরচের বিবরণ", "2. Expenses")} (${expenses.size})", leftX, splitTopY, sectionPaint)
        var ey = splitTopY + 10f
        val visibleExp = expenses.take(7)
        val expBoxH = (visibleExp.size.coerceAtLeast(1) * 21f) + 36f
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(RectF(leftX, ey, leftX + halfW, ey + expBoxH), 8f, 8f, fillPaint)
        canvas.drawRoundRect(RectF(leftX, ey, leftX + halfW, ey + expBoxH), 8f, 8f, strokePaint)
        ey += 18f
        if (visibleExp.isEmpty()) {
            canvas.drawText(t("আজ কোনো খরচ নেই", "No expenses today"), leftX + 10f, ey, smallMutedPaint)
            ey += 21f
        } else {
            visibleExp.forEach { e ->
                val txt = if (e.note.isNotBlank()) "${e.category} (${e.note})" else e.category
                canvas.drawText(ellipsize(txt, bodyPaint, halfW - 76f), leftX + 10f, ey, bodyPaint)
                val amtStr = Formatters.rupee(e.amount)
                val ep = Paint(bodyBoldPaint).apply { color = orangeColor }
                canvas.drawText(amtStr, leftX + halfW - 10f - ep.measureText(amtStr), ey, ep)
                ey += 21f
            }
        }
        canvas.drawLine(leftX + 8f, ey - 9f, leftX + halfW - 8f, ey - 9f, strokePaint)
        canvas.drawText(t("মোট খরচ", "Total Expense"), leftX + 10f, ey + 6f, bodyBoldPaint)
        val totExpStr = Formatters.rupee(summary.totalExpenses)
        val epTot = Paint(bodyBoldPaint).apply { color = orangeColor }
        canvas.drawText(totExpStr, leftX + halfW - 10f - epTot.measureText(totExpStr), ey + 6f, epTot)

        canvas.drawText(t("৩. নোটের হিসাব", "3. Note Counter"), rightX, splitTopY, sectionPaint)
        var ny = splitTopY + 10f
        val noteLines = listOf(
            "₹500 × ${cashCount.n500}" to Formatters.rupee(cashCount.n500 * 500.0),
            "₹200 × ${cashCount.n200}" to Formatters.rupee(cashCount.n200 * 200.0),
            "₹100 × ${cashCount.n100}" to Formatters.rupee(cashCount.n100 * 100.0),
            "₹50 × ${cashCount.n50}" to Formatters.rupee(cashCount.n50 * 50.0),
            "₹20 × ${cashCount.n20}" to Formatters.rupee(cashCount.n20 * 20.0),
            "₹10 × ${cashCount.n10}" to Formatters.rupee(cashCount.n10 * 10.0),
            t("কয়েন / খুচরো", "Coins") to Formatters.rupee(cashCount.coinsAmount)
        )
        val noteBoxH = noteLines.size * 20f + 50f
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(RectF(rightX, ny, rightX + halfW, ny + noteBoxH), 8f, 8f, fillPaint)
        canvas.drawRoundRect(RectF(rightX, ny, rightX + halfW, ny + noteBoxH), 8f, 8f, strokePaint)
        ny += 18f
        noteLines.forEach { (denom, totalStr) ->
            canvas.drawText(denom, rightX + 10f, ny, bodyPaint)
            canvas.drawText(totalStr, rightX + halfW - 10f - bodyBoldPaint.measureText(totalStr), ny, bodyBoldPaint)
            ny += 20f
        }
        canvas.drawLine(rightX + 8f, ny - 8f, rightX + halfW - 8f, ny - 8f, strokePaint)
        canvas.drawText(t("পকেটে মোট নগদ", "Counted Cash"), rightX + 10f, ny + 6f, bodyBoldPaint)
        val grandStr = Formatters.rupee(cashCount.grandTotal)
        val gp = Paint(bodyBoldPaint).apply { color = primaryColor }
        canvas.drawText(grandStr, rightX + halfW - 10f - gp.measureText(grandStr), ny + 6f, gp)

        val diff = cashCount.grandTotal - summary.netCashToHandover
        val statusText = when {
            abs(diff) < 0.01 -> t("হিসাব একদম মিলে গেছে!", "Cash Matched!")
            diff < 0 -> t("${Formatters.rupee(abs(diff))} কম আছে", "Short by ${Formatters.rupee(abs(diff))}")
            else -> t("${Formatters.rupee(diff)} বেশি আছে", "Excess by ${Formatters.rupee(diff)}")
        }
        val statusPaint = Paint(bodyBoldPaint).apply {
            color = when {
                abs(diff) < 0.01 -> greenColor
                diff < 0 -> redColor
                else -> orangeColor
            }
            textSize = 10f
        }
        canvas.drawText(statusText, rightX + 10f, ny + 24f, statusPaint)

        y = splitTopY + 10f + maxOf(expBoxH, noteBoxH) + 18f

        // 4. Shop-wise Challan Table
        if (challans.isNotEmpty() && y < PAGE_HEIGHT - 110f) {
            canvas.drawText("${t("৪. দোকানভিত্তিক চালান তালিকা", "4. Shop-wise Challan List")} (${challans.size})", MARGIN, y, sectionPaint)
            y += 8f
            fillPaint.color = primaryColor
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 23f, fillPaint)
            val th = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(tf, Typeface.BOLD)
                textSize = 9.5f
                color = Color.WHITE
            }
            canvas.drawText(t("দোকান", "Shop"), MARGIN + 6f, y + 15f, th)
            canvas.drawText(t("নিট বিল", "Net Bill"), MARGIN + 190f, y + 15f, th)
            canvas.drawText(t("নগদ", "Cash"), MARGIN + 260f, y + 15f, th)
            canvas.drawText("UPI", MARGIN + 330f, y + 15f, th)
            canvas.drawText(t("পুরনো", "Old"), MARGIN + 395f, y + 15f, th)
            val dueHdr = t("বাকি", "Due")
            canvas.drawText(dueHdr, PAGE_WIDTH - MARGIN - 6f - th.measureText(dueHdr), y + 15f, th)
            y += 23f

            val maxShopRows = ((PAGE_HEIGHT - 74f - y) / 21f).toInt().coerceAtLeast(1)
            challans.take(maxShopRows).forEachIndexed { idx, cw ->
                val c = cw.challan
                val rh = 21f
                if (idx % 2 == 1) {
                    fillPaint.color = Color.parseColor("#FAF8F4")
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rh, fillPaint)
                }
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rh, strokePaint)
                canvas.drawText(ellipsize("${idx + 1}. ${c.shopName}", bodyPaint, 176f), MARGIN + 6f, y + 14f, bodyPaint)
                canvas.drawText(Formatters.rupee(c.netPayable), MARGIN + 190f, y + 14f, bodyBoldPaint)
                canvas.drawText(Formatters.rupee(c.cashPaid), MARGIN + 260f, y + 14f, bodyPaint)
                canvas.drawText(Formatters.rupee(c.onlinePaid), MARGIN + 330f, y + 14f, bodyPaint)
                canvas.drawText(Formatters.rupee(c.previousDuePaid), MARGIN + 395f, y + 14f, bodyPaint)
                val dueStr = Formatters.rupee(c.todayDue)
                val dp = Paint(bodyBoldPaint).apply { color = if (c.todayDue > 0) redColor else greenColor }
                canvas.drawText(dueStr, PAGE_WIDTH - MARGIN - 6f - dp.measureText(dueStr), y + 14f, dp)
                y += rh
            }
        }

        // Permanent Hasnad Sekh Footer
        val brandY = PAGE_HEIGHT - 40f
        canvas.drawLine(MARGIN, brandY - 14f, PAGE_WIDTH - MARGIN, brandY - 14f, strokePaint)
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(tf, Typeface.BOLD)
            textSize = 9.5f
            color = primaryColor
        }
        canvas.drawText(ChallanBranding.PREPARED_BY, MARGIN, brandY, brandPaint)
        drawCenteredText(canvas, ChallanBranding.HEADER_FOOTER_BANNER, PAGE_WIDTH / 2f, PAGE_HEIGHT - 22f, smallMutedPaint)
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
        val tf = loadBengaliTypeface(context)
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
        drawBossReportPageOnCanvas(page.canvas, tf, dateIso, summary, expenses, cashCount, challans, lang)
        doc.finishPage(page)

        val outFile = createCacheFile(context, "pdfs", "Boss_Daily_Report_${dateIso}.pdf")
        FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
        doc.close()
        return outFile
    }

    fun generateBossDailyPngImage(
        context: Context,
        dateIso: String,
        summary: DailySummary,
        expenses: List<ExpenseEntity>,
        cashCount: CashCountEntity,
        challans: List<ChallanWithItems>,
        lang: AppLang = AppLang.BOTH
    ): File {
        val tf = loadBengaliTypeface(context)
        val bitmap = Bitmap.createBitmap(IMG_WIDTH, IMG_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(IMG_WIDTH.toFloat() / PAGE_WIDTH.toFloat(), IMG_HEIGHT.toFloat() / PAGE_HEIGHT.toFloat())
        drawBossReportPageOnCanvas(canvas, tf, dateIso, summary, expenses, cashCount, challans, lang)

        val outFile = createCacheFile(context, "images", "Boss_Daily_Report_${dateIso}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()
        return outFile
    }

    // -------------------------------------------------------------------------
    // 3. FILE SHARING (PDF & PNG IMAGE via FileProvider)
    // -------------------------------------------------------------------------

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
                putExtra(Intent.EXTRA_TEXT, "$title\n${ChallanBranding.PREPARED_BY}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "A4 PDF শেয়ার করুন / Share PDF"))
        } catch (_: Exception) {
            Toast.makeText(context, "PDF ফাইল শেয়ার করা যায়নি", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareImageFile(context: Context, imageFile: File, title: String) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, "$title\n${ChallanBranding.PREPARED_BY}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "ছবি শেয়ার করুন / Share Image"))
        } catch (_: Exception) {
            Toast.makeText(context, "ছবি শেয়ার করা যায়নি", Toast.LENGTH_SHORT).show()
        }
    }

    private fun drawCenteredText(canvas: Canvas, text: String, centerX: Float, y: Float, paint: Paint) {
        val w = paint.measureText(text)
        canvas.drawText(text, centerX - w / 2f, y, paint)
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
