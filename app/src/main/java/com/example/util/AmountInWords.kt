package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object ChallanBranding {
    const val HEADER_FOOTER_BANNER = "তৈরি ও পরিচালনায়: হাসনাদ সেখ | Developed by Hasnad Sekh"
    const val PREPARED_BY = "প্রস্তুতকারক / Prepared by: হাসনাদ সেখ (Hasnad Sekh)"
    val UNIT_OPTIONS = listOf("টি", "কেজি", "পিস", "চেইন", "বস্তা", "কার্টন", "লিটার")

    private val unitEnMap = mapOf(
        "টি" to "pcs",
        "কেজি" to "kg",
        "পিস" to "pcs",
        "চেইন" to "chain",
        "বস্তা" to "bag",
        "কার্টন" to "ctn",
        "লিটার" to "L",
        "টিন" to "tin"
    )

    fun displayUnit(unit: String, lang: AppLang): String {
        val clean = unit.trim().ifBlank { "টি" }
        return when (lang) {
            AppLang.BN -> clean
            AppLang.EN -> unitEnMap[clean] ?: clean
            AppLang.BOTH -> clean
        }
    }

    fun formatQtyWithUnit(qty: Double, unit: String, lang: AppLang): String {
        val qStr = Formatters.qty(qty)
        val uStr = displayUnit(unit, lang)
        return if (lang == AppLang.BN) "${AmountInWords.toBengaliDigits(qStr)} $uStr" else "$qStr $uStr"
    }

    fun formatDateDDMMYYYY(iso: String): String {
        val parts = iso.split("-")
        return if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else iso
    }
}

object AmountInWords {

    private val enSymbols = DecimalFormatSymbols(Locale.ENGLISH)
    private val plainTwoDec = DecimalFormat("0.##", enSymbols)
    private val fixedTwoDec = DecimalFormat("0.00", enSymbols)

    private val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toBengaliDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '0'..'9') sb.append(bnDigits[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun formatTakaPlain(amount: Double, lang: AppLang): String {
        val absVal = abs(amount)
        val raw = if (abs(absVal - absVal.toLong()) < 0.005) {
            plainTwoDec.format(absVal.roundToLong())
        } else {
            fixedTwoDec.format(absVal)
        }
        val sign = if (amount < -0.005) "-" else ""
        return if (lang == AppLang.BN) "$sign${toBengaliDigits(raw)}" else "$sign$raw"
    }

    private val bn0to99 = arrayOf(
        "শূন্য", "এক", "দুই", "তিন", "চার", "পাঁচ", "ছয়", "সাত", "আট", "নয়",
        "দশ", "এগারো", "বারো", "তেরো", "চৌদ্দ", "পনেরো", "ষোল", "সতেরো", "আঠারো", "উনিশ",
        "বিশ", "একুশ", "বাইশ", "তেইশ", "চব্বিশ", "পঁচিশ", "ছাব্বিশ", "সাতাশ", "আটাশ", "ঊনত্রিশ",
        "ত্রিশ", "একত্রিশ", "বত্রিশ", "তেত্রিশ", "চৌত্রিশ", "পঁয়ত্রিশ", "ছত্রিশ", "সাঁইত্রিশ", "আটত্রিশ", "ঊনচল্লিশ",
        "চল্লিশ", "একচল্লিশ", "বিয়াল্লিশ", "তেতাল্লিশ", "চুয়াল্লিশ", "পঁয়তাল্লিশ", "ছেচল্লিশ", "সাতচল্লিশ", "আটচল্লিশ", "ঊনপঞ্চাশ",
        "পঞ্চাশ", "একান্ন", "বাহান্ন", "তিপ্পান্ন", "চুয়ান্ন", "পঞ্চান্ন", "ছাপ্পান্ন", "সাতান্ন", "আটান্ন", "ঊনষাট",
        "ষাট", "একষট্টি", "বাষট্টি", "তেষট্টি", "চৌষট্টি", "পঁয়ষট্টি", "ছেষট্টি", "সাতষট্টি", "আটষট্টি", "ঊনসত্তর",
        "সত্তর", "একাত্তর", "বাহাত্তর", "তিয়াত্তর", "চুয়াত্তর", "পঁচাত্তর", "ছিয়াত্তর", "সাতাত্তর", "আটাত্তর", "ঊনআশি",
        "আশি", "একাশি", "বিরাশি", "তিরাশি", "চুরাশি", "পঁচাশি", "ছিয়াশি", "সাতাশি", "আটাশি", "ঊননব্বই",
        "নব্বই", "একানব্বই", "বিরানব্বই", "তিরানব্বই", "চুরানব্বই", "পঁচানব্বই", "ছিয়ানব্বই", "সাতানব্বই", "আটানব্বই", "নিরানব্বই"
    )

    private val enOnes = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"
    )

    private val enTens = arrayOf(
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    )

    fun intToBengaliWords(number: Long): String {
        if (number <= 0L) return bn0to99[0]
        var n = number
        val parts = mutableListOf<String>()
        if (n >= 10_000_000L) {
            parts.add("${intToBengaliWords(n / 10_000_000L)} কোটি")
            n %= 10_000_000L
        }
        if (n >= 100_000L) {
            parts.add("${bn0to99[(n / 100_000L).toInt()]} লক্ষ")
            n %= 100_000L
        }
        if (n >= 1_000L) {
            parts.add("${bn0to99[(n / 1_000L).toInt()]} হাজার")
            n %= 1_000L
        }
        if (n >= 100L) {
            parts.add("${bn0to99[(n / 100L).toInt()]}শত")
            n %= 100L
        }
        if (n > 0L) {
            parts.add(bn0to99[n.toInt()])
        }
        return parts.joinToString(" ")
    }

    private fun enUnder100(n: Int): String {
        return when {
            n < 20 -> enOnes[n]
            n % 10 == 0 -> enTens[n / 10]
            else -> "${enTens[n / 10]} ${enOnes[n % 10]}"
        }
    }

    fun intToEnglishWords(number: Long): String {
        if (number <= 0L) return "Zero"
        var n = number
        val parts = mutableListOf<String>()
        if (n >= 10_000_000L) {
            parts.add("${intToEnglishWords(n / 10_000_000L)} Crore")
            n %= 10_000_000L
        }
        if (n >= 100_000L) {
            parts.add("${enUnder100((n / 100_000L).toInt())} Lakh")
            n %= 100_000L
        }
        if (n >= 1_000L) {
            parts.add("${enUnder100((n / 1_000L).toInt())} Thousand")
            n %= 1_000L
        }
        if (n >= 100L) {
            parts.add("${enOnes[(n / 100L).toInt()]} Hundred")
            n %= 100L
        }
        if (n > 0L) {
            parts.add(enUnder100(n.toInt()))
        }
        return parts.joinToString(" ")
    }

    fun amountInBengaliWords(amount: Double): String {
        val totalPaisa = (abs(amount) * 100.0).roundToLong()
        val taka = totalPaisa / 100L
        val paisa = (totalPaisa % 100L).toInt()
        val takaStr = "${intToBengaliWords(taka)} টাকা"
        return if (paisa > 0) {
            "($takaStr ${bn0to99[paisa]} পয়সা মাত্র)"
        } else {
            "($takaStr মাত্র)"
        }
    }

    fun amountInEnglishWords(amount: Double): String {
        val totalPaisa = (abs(amount) * 100.0).roundToLong()
        val rupees = totalPaisa / 100L
        val paisa = (totalPaisa % 100L).toInt()
        val rupeeStr = "${intToEnglishWords(rupees)} Rupees"
        return if (paisa > 0) {
            "($rupeeStr and ${enUnder100(paisa)} Paise Only)"
        } else {
            "($rupeeStr Only)"
        }
    }

    fun inWords(amount: Double, lang: AppLang): String {
        return when (lang) {
            AppLang.BN -> amountInBengaliWords(amount)
            AppLang.EN -> amountInEnglishWords(amount)
            AppLang.BOTH -> amountInBengaliWords(amount)
        }
    }
}
