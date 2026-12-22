package com.gunturaa.pocketcare.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.gunturaa.pocketcare.data.AppLanguage

val LocalAppLang = staticCompositionLocalOf { AppLanguage.ID }

@Composable
fun tr(id: String, en: String): String {
    return if (LocalAppLang.current == AppLanguage.EN) en else id
}
