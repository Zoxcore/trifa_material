@file:Suppress("FunctionName", "LocalVariableName", "PackageDirectoryMismatch")

import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.trifa.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import com.zoffcc.applications.trifa.HelperFriend

/*
 * The persistent peer list of groups: it also shows members that are
 * offline, but others can prove that the user was in a group.
 */

private const val PREF_PERSISTENT_PEERLIST = "tox.settings.persistent_peerlist"
// HINT: this one is in the encrypted database
private const val DB_OPTION_PEERLIST_QUESTION_ANSWERED = "persistent_peerlist_question_answered"

/**
 * True if the switch for the persistent peer list is on.
 */
fun is_persistent_peerlist_on(): Boolean
{
    try
    {
        return global_prefs.getBoolean(PREF_PERSISTENT_PEERLIST, MainActivity.PERSISTENT_PEERLIST_DEFAULT)
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("PersistentPeerlist.kt:is_persistent_peerlist_on", e)
    }
    return MainActivity.PERSISTENT_PEERLIST_DEFAULT
}

/**
 * Saves the setting and tells it to Tox.
 */
fun set_persistent_peerlist(is_on: Boolean)
{
    global_prefs.putBoolean(PREF_PERSISTENT_PEERLIST, is_on)
    MainActivity.PREF__ngc_mid_active = is_on
    if (is_on)
    {
        MainActivity.ngcmidenable(1)
    }
    else
    {
        MainActivity.ngcmidenable(0)
    }
}

/**
 * The dialog that tells every user once about the persistent peer list,
 * also users who had the app before this dialog existed.
 */
object PeerlistQuestion
{
    // true while the dialog is shown
    val is_open = MutableStateFlow(false)

    /**
     * True until the user has pressed OK in the dialog.
     */
    fun must_ask(): Boolean
    {
        // HINT: in a UI test nobody is there to answer
        if (UI_TEST_AUTOMATION_ENABLED)
        {
            return false
        }
        return HelperFriend.get_g_opts(DB_OPTION_PEERLIST_QUESTION_ANSWERED) != "true"
    }

    /**
     * Call this when Tox went online.
     */
    fun on_tox_online()
    {
        if (must_ask())
        {
            is_open.value = true
        }
    }

    /**
     * The user has pressed OK. The dialog is never shown again.
     */
    fun answer(use_persistent_peerlist: Boolean)
    {
        is_open.value = false
        HelperFriend.set_g_opts(DB_OPTION_PEERLIST_QUESTION_ANSWERED, "true")
        set_persistent_peerlist(use_persistent_peerlist)
    }
}
