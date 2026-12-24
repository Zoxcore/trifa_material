@file:Suppress("LocalVariableName", "FunctionName", "PropertyName")

package com.zoffcc.applications.trifa.utils

import global_prefs
import java.util.Locale

/*
 * The language of the app.
 *
 * Normally the app uses the language of the operating system. In the
 * settings the user can pick another one from APP_LANGUAGES. The choice
 * is saved as "main.language" and is used at once and at every start.
 *
 * To add a language: add its file trifa_material_xx.properties to
 * src/main/resources/strings/ and one line to APP_LANGUAGES below.
 * (Letters that are not ASCII are written as \uXXXX here, because a CI
 * job does not allow other letters in source files.)
 */

const val PREF_LANGUAGE_NAME = "main.language"

// HINT: the language of the operating system, as it was when the app started
val SYSTEM_LOCALE: Locale = Locale.getDefault()

/**
 * One language that the user can choose.
 *
 * @param name     what is saved in the settings, for example "pt_BR"
 * @param own_name the name of the language in that language. It is shown
 *                 in the list, so that everybody finds the own language
 * @param locale   what Java needs to find the texts
 */
class AppLanguage(
    val name: String,
    val own_name: String,
    val locale: Locale
)

/**
 * The languages that have a file in src/main/resources/strings/
 */
val APP_LANGUAGES: List<AppLanguage> = listOf(
    AppLanguage(name = "en", own_name = "English", locale = Locale("en", "")),
    AppLanguage(name = "bg", own_name = "\u0411\u044A\u043B\u0433\u0430\u0440\u0441\u043A\u0438", locale = Locale("bg", "")),
    AppLanguage(name = "de", own_name = "Deutsch", locale = Locale("de", "")),
    AppLanguage(name = "es", own_name = "Espa\u00F1ol", locale = Locale("es", "")),
    AppLanguage(name = "fr", own_name = "Fran\u00E7ais", locale = Locale("fr", "")),
    AppLanguage(name = "it", own_name = "Italiano", locale = Locale("it", "")),
    AppLanguage(name = "ja", own_name = "\u65E5\u672C\u8A9E", locale = Locale("ja", "")),
    AppLanguage(name = "nb_NO", own_name = "Norsk bokm\u00E5l", locale = Locale("nb", "NO")),
    AppLanguage(name = "pl", own_name = "Polski", locale = Locale("pl", "")),
    AppLanguage(name = "pt_BR", own_name = "Portugu\u00EAs (Brasil)", locale = Locale("pt", "BR")),
    AppLanguage(name = "ta", own_name = "\u0BA4\u0BAE\u0BBF\u0BB4\u0BCD", locale = Locale("ta", "")),
    AppLanguage(name = "zh_CN", own_name = "\u7B80\u4F53\u4E2D\u6587", locale = Locale("zh", "CN"))
)

/**
 * The language that is saved in the settings, or null when the app
 * follows the operating system (nothing saved, or the saved language
 * does not exist any more). Never throws.
 */
fun chosen_language(): AppLanguage?
{
    var saved_name = ""
    try
    {
        saved_name = global_prefs.get(PREF_LANGUAGE_NAME, "")
    }
    catch (_: Exception)
    {
        // HINT: the settings can not be read, the system language is used
    }
    for (language in APP_LANGUAGES)
    {
        if (language.name == saved_name)
        {
            return language
        }
    }
    return null
}

/**
 * Saves the choice and switches the texts of the app at once.
 * [language] null means: follow the operating system again.
 */
fun choose_language(language: AppLanguage?)
{
    try
    {
        if (language == null)
        {
            global_prefs.remove(PREF_LANGUAGE_NAME)
        }
        else
        {
            global_prefs.put(PREF_LANGUAGE_NAME, language.name)
        }
    }
    catch (_: Exception)
    {
        // HINT: the language is still switched, it is only not remembered
    }
    use_language(language)
}

/**
 * Switches the texts to the language that is saved in the settings.
 * Call it once when the app starts.
 */
fun use_chosen_language()
{
    use_language(chosen_language())
}

private fun use_language(language: AppLanguage?)
{
    if (language == null)
    {
        InternationalizationUtils.locale = SYSTEM_LOCALE
    }
    else
    {
        InternationalizationUtils.locale = language.locale
    }
}
