@file:Suppress("FunctionName", "LocalVariableName", "PackageDirectoryMismatch")

import com.zoffcc.applications.trifa.DatabasePassword
import com.zoffcc.applications.trifa.HelperFriend
import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.trifa.MainActivity

/*
 * The persistent peer list of groups: it also shows members that are
 * offline, but others can prove that the user was in a group.
 */

private const val PREF_PERSISTENT_PEERLIST = "tox.settings.persistent_peerlist"
// HINT: this one is in the encrypted database
private const val DB_OPTION_PEERLIST_QUESTION_ANSWERED = "persistent_peerlist_question_answered"
// HINT: the CI sets this to "1" when it makes screenshots of a normal build or package
private const val ENV_SKIP_PEERLIST_QUESTION = "TRIFA_SKIP_PEERLIST_QUESTION"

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
 * Only saves the setting. Tox reads it when it starts.
 */
fun save_persistent_peerlist(is_on: Boolean)
{
    global_prefs.putBoolean(PREF_PERSISTENT_PEERLIST, is_on)
    try
    {
        // HINT: Java writes the file later, but this answer must not get lost if the PC goes off
        global_prefs.flush()
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("PersistentPeerlist.kt:save_persistent_peerlist", e)
    }
}

/**
 * Saves the setting and tells it to the running Tox.
 */
fun set_persistent_peerlist(is_on: Boolean)
{
    save_persistent_peerlist(is_on)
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
 * also users who had the app before this dialog existed. It is shown before
 * Tox starts, because Tox reads the switch while it starts:
 *
 *     must_ask()             the password is known, Tox does not run yet
 *     answer()               the user has pressed OK, now Tox can start
 *     save_answered_mark()   Tox has opened the database
 */
object PeerlistQuestion
{
    // true after OK, until the mark is in the database
    @Volatile
    private var must_save_answered_mark = false

    /**
     * True until the user has pressed OK in the dialog.
     */
    fun must_ask(db_password: String): Boolean
    {
        // HINT: in a UI test nobody is there to answer, and it must not be on the screenshots
        if (UI_TEST_AUTOMATION_ENABLED)
        {
            return false
        }
        if (System.getenv(ENV_SKIP_PEERLIST_QUESTION) == "1")
        {
            return false
        }
        val mark = DatabasePassword.read_global_option(DB_OPTION_PEERLIST_QUESTION_ANSWERED, db_password)
        return (mark != "true")
    }

    /**
     * The user has pressed OK. Only the switch is saved here, the database is not open yet.
     */
    fun answer(use_persistent_peerlist: Boolean)
    {
        save_persistent_peerlist(use_persistent_peerlist)
        must_save_answered_mark = true
    }

    /**
     * Call this when the database is open. After this the dialog is never shown again.
     */
    fun save_answered_mark()
    {
        if (must_save_answered_mark)
        {
            must_save_answered_mark = false
            HelperFriend.set_g_opts(DB_OPTION_PEERLIST_QUESTION_ANSWERED, "true")
        }
    }
}
