@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.DatabasePassword
import com.zoffcc.applications.trifa.HelperFriend
import com.zoffcc.applications.trifa.IgnoredErrors
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

/*
 * Counts how often the user has picked each emoji, so that the emojis
 * used most can be suggested first.
 *
 * The counts are saved in the database and not in the preferences,
 * because the database is encrypted and they tell something about the
 * messages of the user.
 */

// the name of the entry in the database
private const val EMOJI_USAGE_DB_KEY = "emoji_usage"
// only this many emojis are saved, the ones used most
private const val EMOJI_USAGE_SAVE_MAX = 60
// HINT: the entry looks like this: "emoji=3;emoji=1"
private const val ENTRY_SEPARATOR = ";"
private const val COUNT_SEPARATOR = "="

object EmojiUsage
{
    private val counts = HashMap<String, Int>()
    private var loaded = false
    // HINT: one after the other, so an older save can not overwrite a newer one
    private val save_dispatcher = Dispatchers.IO.limitedParallelism(1)

    /**
     * Returns how often [emoji] was picked. 0 if it never was.
     */
    @Synchronized
    fun count(emoji: String): Int
    {
        load_once()
        return counts[emoji] ?: 0
    }

    /**
     * Has to be called when the user has picked [emoji]. The database is
     * written in the background, so typing does not have to wait.
     */
    // HINT: GlobalScope is wanted here, it must be saved also when the chat is closed
    @OptIn(DelicateCoroutinesApi::class)
    @Synchronized
    fun picked(emoji: String)
    {
        load_once()
        val old_count = counts[emoji] ?: 0
        if (old_count < Int.MAX_VALUE)
        {
            counts[emoji] = old_count + 1
        }
        if (loaded)
        {
            // HINT: the text is made here, only the slow part is done in the
            //       background
            val text = counts_as_text()
            GlobalScope.launch(save_dispatcher) {
                save(text)
            }
        }
    }

    private fun load_once()
    {
        // HINT: before the password is entered there is nothing to load
        if (loaded || (!DatabasePassword.is_database_open()))
        {
            return
        }
        loaded = true
        try
        {
            val saved = HelperFriend.get_g_opts(EMOJI_USAGE_DB_KEY) ?: ""
            for (entry in saved.split(ENTRY_SEPARATOR))
            {
                val emoji = entry.substringBefore(COUNT_SEPARATOR, "")
                val count = entry.substringAfter(COUNT_SEPARATOR, "").toIntOrNull()
                // HINT: a broken entry is just left out
                if (emoji.isNotEmpty() && (count != null) && (count > 0))
                {
                    counts[emoji] = count
                }
            }
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("EmojiUsage.kt:load_once", e)
        }
    }

    private fun counts_as_text(): String
    {
        return counts.entries
            .sortedByDescending { it.value }
            .take(EMOJI_USAGE_SAVE_MAX)
            .joinToString(ENTRY_SEPARATOR) { it.key + COUNT_SEPARATOR + it.value }
    }

    private fun save(text: String)
    {
        try
        {
            HelperFriend.set_g_opts(EMOJI_USAGE_DB_KEY, text)
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("EmojiUsage.kt:save", e)
        }
    }
}
