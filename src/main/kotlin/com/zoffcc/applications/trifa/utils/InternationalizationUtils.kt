/*
 * Briar Desktop
 * Copyright (C) 2021-2022 The Briar Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.zoffcc.applications.trifa.utils

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zoffcc.applications.trifa.Log
import java.text.MessageFormat
import java.util.Locale
import java.util.MissingResourceException
import java.util.ResourceBundle

/**
 * Helper functions around internationalization.
 *
 * Instead of using the default Locale, one can also use, e.g., `Locale("ar")` instead
 * or call `Locale.setDefault()`.
 */
object InternationalizationUtils {

    private const val TAG = "trifa.i18nUtl"

    /**
     * The current [Locale] to be used for translations.
     * Will be set during startup according to the user settings.
     *
     * HINT: it is kept in a Compose state. Every part of the UI that
     *       calls i18n() while it is drawn reads this state, so it is
     *       drawn again when the language changes (see AppLanguage.kt)
     */
    var locale: Locale by mutableStateOf(Locale.getDefault())

    /**
     * Returns the translated text of the string identified with `key`
     */
    fun i18n(key: String): String =
        try {
            val resourceBundle = createResourceBundle()
            resourceBundle.getString(key)
        } catch (e: MissingResourceException) {
            key
        }

    /**
     * Returns the translated text of a string with plurals identified with `key`
     *
     * Example key:
     * {0, plural, one {You have {0} message} other {You have {0} messages}}
     *
     */
    fun i18nP(key: String, amount: Int): String =
        try {
            val pattern: String = i18n(key)
            val messageFormat = MessageFormat(pattern, locale)
            messageFormat.format(arrayOf(amount))
        } catch (e: IllegalArgumentException) {
            Log.i(TAG, "Pattern does not match arguments for resource '$key' and locale '$locale")
            key
        }

    /**
     * Returns the translated text of a formatted string with
     */
    fun i18nF(key: String, vararg params: Any): String =
        try {
            val pattern: String = i18n(key)
            java.text.MessageFormat.format(pattern, *params)
        } catch (e: IllegalArgumentException) {
            Log.i(TAG, "Pattern does not match arguments for resource '$key'")
            key
        }

    /**
     * Returns the resource bundle used for i18n at Briar Desktop
     */
    private fun createResourceBundle() =
        ResourceBundle.getBundle(
            "strings.trifa_material",
            if (locale.toLanguageTag() == "en") Locale.ROOT // NON-NLS
            else locale
        )
}
