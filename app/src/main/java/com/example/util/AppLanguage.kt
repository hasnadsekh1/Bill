package com.example.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

enum class AppLang(val prefValue: String, val chipLabel: String) {
    BN("bn", "বাংলা"),
    EN("en", "EN"),
    BOTH("both", "বাংলা+EN");

    companion object {
        fun fromPref(value: String?): AppLang = entries.find { it.prefValue == value } ?: BOTH
    }
}

val LocalAppLang = compositionLocalOf { AppLang.BOTH }

/**
 * Formats bilingual labels dynamically based on selected AppLang mode:
 * - BN: Bengali only
 * - EN: English only
 * - BOTH: "Bengali / English"
 */
fun biText(bn: String, en: String, lang: AppLang): String = when (lang) {
    AppLang.BN -> bn
    AppLang.EN -> en
    AppLang.BOTH -> "$bn / $en"
}

@Composable
fun tr(bn: String, en: String): String = biText(bn, en, LocalAppLang.current)
