@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.IgnoredErrors
import androidx.compose.foundation.layout.size
import com.vanniktech.emoji.Emoji
import com.vanniktech.emoji.EmojiManager
import com.vanniktech.emoji.ios.IosEmojiProvider
import com.vanniktech.emoji.search.SearchEmojiManager
import com.zoffcc.applications.trifa.EmojiStrAndName
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.TAG

/*
 * The emojis of the emoji picker, sorted into categories and cut into rows.
 * They are loaded once when the app starts (load_emoji_categories) and then
 * only read, by the emoji popups of the two input fields.
 */

private const val TAG = "trifa.EmojiData"

fun load_emoji_categories()
{
    EmojiManager.install(IosEmojiProvider())
    // ------
    var emojis_cat_: List<Emoji>
    var grouped_entries: Int
    var remain: Int
    // ------
    // --- loop ---
    for (j1 in 0..(IosEmojiProvider().categories.size - 1))
    {
        Log.i(TAG, "adding emoji category: " + j1 + " : " + IosEmojiProvider().categories[j1].categoryNames.values.elementAt(0))
        val emojis_cat_gropued: ArrayList<ArrayList<EmojiStrAndName>> = ArrayList()
        emojis_cat_ = IosEmojiProvider().categories[j1].emojis
        grouped_entries = emojis_cat_.size / emojis_per_row
        remain = emojis_cat_.size - (grouped_entries * emojis_per_row)
        for (i in 0..(grouped_entries - 1))
        {
            val pos = i * emojis_per_row
            val e: ArrayList<EmojiStrAndName> = ArrayList()
            for (j in 0..(emojis_per_row - 1))
            {
                // Log.i(TAG, "emoji name(s): " + emojis_cat_[pos + j].shortcodes)
                // Log.i(TAG, "emoji: " + emojis_cat_[pos + j].unicode)
                val em = EmojiStrAndName()
                em.char = emojis_cat_[pos + j].unicode
                em.name = ""
                try
                {
                    em.name = emojis_cat_[pos + j].shortcodes[0]
                } catch (e: java.lang.Exception)
                {
                    IgnoredErrors.log("EmojiData.kt:load_emoji_categories", e)
                }
                e.add(em)
            }
            emojis_cat_gropued.add(e)
        }
        if (remain > 0)
        {
            val pos = grouped_entries * emojis_per_row
            val e: ArrayList<EmojiStrAndName> = ArrayList()
            for (j in 0..(remain - 1))
            {
                val em = EmojiStrAndName()
                em.char = emojis_cat_[pos + j].unicode
                em.name = ""
                try
                {
                    em.name = emojis_cat_[pos + j].shortcodes.get(0)
                } catch (e: java.lang.Exception)
                {
                    IgnoredErrors.log("EmojiData.kt:load_emoji_categories#2", e)
                }
                e.add(em)
            }
            emojis_cat_gropued.add(e)
        }
        emojis_cat_all_gropued.add(emojis_cat_gropued)
        val cat_name = IosEmojiProvider().categories[j1].categoryNames.values.elementAt(0)
        emojis_cat_all_cat_names.add(cat_name)
        var cat_emoji: String
        try
        {
            var search_str = "slightly_smiling_face"
            when (cat_name.lowercase())
            {
                "faces" -> search_str = "slightly_smiling_face"
                "nature" -> search_str = "panda"
                "food" -> search_str = "cup"
                "activities" -> search_str = "soccer"
                "places" -> search_str = "car"
                "objects" -> search_str = "bulb"
                "symbols" -> search_str = "abc"
                "flags" -> search_str = "flag-at"
                else ->
                {
                }
            }
            cat_emoji = SearchEmojiManager().search(query = search_str).first().emoji.unicode
            emojis_cat_all_cat_emoji.add(cat_emoji)
        } catch (e3: Exception)
        {
            cat_emoji = SearchEmojiManager().search(query = "smile").first().emoji.unicode
            emojis_cat_all_cat_emoji.add(cat_emoji)
        }
        Log.i(TAG, "emoji cat: " + cat_name + " emoji: " + cat_emoji)
    }
    // --- loop ---
}

var emojis_cat_all_gropued: ArrayList<ArrayList<ArrayList<EmojiStrAndName>>> = ArrayList()
var emojis_cat_all_cat_names: ArrayList<String> = ArrayList()
var emojis_cat_all_cat_emoji: ArrayList<String> = ArrayList()
