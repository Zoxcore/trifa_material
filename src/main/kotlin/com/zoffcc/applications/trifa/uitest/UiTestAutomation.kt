@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection", "KotlinConstantConditions")

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import com.zoffcc.applications.trifa.HelperGeneric
import com.zoffcc.applications.trifa.HelperOSFile
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.swing.SwingUtilities

/*
 * Remote control of the UI for automated tests (CI). NEVER active in normal builds.
 *
 * It is switched on only by changing the constant below before compiling.
 * The CI does that with:
 *
 *   sed -i -e 's#UI_TEST_AUTOMATION_ENABLED = false#UI_TEST_AUTOMATION_ENABLED = true#' \
 *       src/main/kotlin/com/zoffcc/applications/trifa/uitest/UiTestAutomation.kt
 *
 * There is no setting, no command line option and no file that can switch
 * it on in a finished build. With "false" nothing in this file runs: no
 * thread is started and no file is read.
 *
 * How a test uses it (when switched on):
 *
 *   echo "click tox_start_stop"            >> ui_test_commands.txt
 *   echo "type set_password_new passW3rd?" >> ui_test_commands.txt
 *
 * The app takes ui_test_commands.txt from the folder it was started in,
 * runs every line in order, and appends one line per command to
 * ui_test_results.txt:   "OK click tox_start_stop"   or   "ERROR ..."
 *
 * Commands:
 *   click <name>          press the button with that name
 *   type <name> <text>    put the text into the text field with that name
 *   list                  write the names that exist right now to the results file
 *
 * A name only exists while its button or text field is on screen. A
 * command waits up to UI_TEST_TARGET_WAIT_MS for the name to appear.
 *
 * To give a button a name:      onClick = ui_test_clickable("my_name") { ... }
 * To give a text field a name:  UiTestTextTarget("my_name") { new_text -> ... }
 */

// !! must be "false" in the repository. Only test builds change it (see above) !!
const val UI_TEST_AUTOMATION_ENABLED = false

const val UI_TEST_COMMAND_FILE = "ui_test_commands.txt"
const val UI_TEST_RESULT_FILE = "ui_test_results.txt"
// how often the app looks for the command file
const val UI_TEST_POLL_INTERVAL_MS = 250L
// the command file is only read when nobody wrote to it for this long, so a half written file is never read
const val UI_TEST_COMMAND_FILE_MIN_AGE_MS = 300L
// how long a command waits for its button or text field to appear on screen
const val UI_TEST_TARGET_WAIT_MS = 30000L
const val UI_TEST_TARGET_WAIT_STEP_MS = 200L

/**
 * An action throws this when it can not work yet (for example the friend
 * list is still empty). The command is then tried again a little later.
 */
class UiTestNotReady : Exception()

object UiTestAutomation
{
    private val click_targets = ConcurrentHashMap<String, () -> Unit>()
    private val text_targets = ConcurrentHashMap<String, (String) -> Unit>()
    @Volatile
    private var started = false

    fun register_click(name: String, action: () -> Unit)
    {
        if (!UI_TEST_AUTOMATION_ENABLED)
        {
            return
        }
        click_targets[name] = action
    }

    fun register_text(name: String, action: (String) -> Unit)
    {
        if (!UI_TEST_AUTOMATION_ENABLED)
        {
            return
        }
        text_targets[name] = action
    }

    fun unregister(name: String)
    {
        click_targets.remove(name)
        text_targets.remove(name)
    }

    /**
     * Starts the thread that reads the command file. Does nothing in normal builds.
     */
    fun start()
    {
        if (!UI_TEST_AUTOMATION_ENABLED)
        {
            return
        }
        if (started)
        {
            return
        }
        started = true
        println("!!!! UI TEST AUTOMATION IS ENABLED. THIS IS A TEST BUILD !!!!")
        // HINT: a test click that lands on a file or a link must not open
        //       the file explorer or a browser on top of the app
        HelperOSFile.external_programs_allowed = false
        register_actions_without_a_button()
        val reader_thread = Thread {
            while (true)
            {
                try
                {
                    Thread.sleep(UI_TEST_POLL_INTERVAL_MS)
                    run_command_file()
                }
                catch (e: Exception)
                {
                    e.printStackTrace()
                }
            }
        }
        reader_thread.isDaemon = true
        reader_thread.name = "t_ui_test"
        reader_thread.start()
    }

    /**
     * Things a test needs that have no single button in the UI.
     */
    private fun register_actions_without_a_button()
    {
        register_click("select_first_contact") {
            val contacts = contactstore.state.contacts
            if (contacts.isEmpty())
            {
                // HINT: the friend list is not loaded yet, the command is tried again
                throw UiTestNotReady()
            }
            contactstore.select(contacts[0].pubkey)
        }
        register_click("select_first_group") {
            val groups = groupstore.state.groups
            if (groups.isEmpty())
            {
                // HINT: the group list is not loaded yet, the command is tried again
                throw UiTestNotReady()
            }
            groupstore.select(groups[0].groupId)
        }
        // HINT: in the UI this is the right click menu of a friend. A test can not open that menu by name
        register_click("invite_first_contact_to_first_group") {
            val contacts = contactstore.state.contacts
            val groups = groupstore.state.groups
            if (contacts.isEmpty() || groups.isEmpty())
            {
                throw UiTestNotReady()
            }
            GroupActions.invite_friend(groups[0].groupId, contacts[0].pubkey)
        }
        // HINT: in the UI this is "start private chat" in the right click menu of a peer
        register_click("group_private_chat_with_first_peer") {
            val group_id = groupstore.state.selectedGroupId
            if (group_id == null)
            {
                throw UiTestNotReady()
            }
            var locked = false
            for (peer in grouppeerstore.state.grouppeers)
            {
                val is_other_online_peer = (peer.groupID.lowercase() == group_id.lowercase())
                        && (peer.connectionStatus != 0)
                        && (!HelperGeneric.is_peer_self(peer.groupID, peer.pubkey))
                if (is_other_online_peer && (!locked))
                {
                    GroupPrivateLock.lock(peer.groupID, peer.pubkey)
                    locked = true
                }
            }
            if (!locked)
            {
                // HINT: no other peer is online yet, the command is tried again
                throw UiTestNotReady()
            }
        }
    }

    private fun run_command_file()
    {
        val command_file = File(UI_TEST_COMMAND_FILE)
        if (!command_file.exists())
        {
            return
        }
        if ((System.currentTimeMillis() - command_file.lastModified()) < UI_TEST_COMMAND_FILE_MIN_AGE_MS)
        {
            return
        }
        // HINT: take the file away first, so a test can add ("echo ... >>") more commands at any time without losing one
        val taken_file = File(UI_TEST_COMMAND_FILE + ".running")
        taken_file.delete()
        if (!command_file.renameTo(taken_file))
        {
            return
        }
        val lines = taken_file.readLines()
        taken_file.delete()
        for (line in lines)
        {
            val command = line.trim()
            if (command.isNotEmpty())
            {
                val result = run_command(command)
                File(UI_TEST_RESULT_FILE).appendText(result + "\n")
                println("ui_test: " + result)
            }
        }
    }

    /**
     * Runs one command line and returns the line for the results file.
     */
    private fun run_command(command: String): String
    {
        val parts = command.split(" ", limit = 3)
        val verb = parts[0]
        if (verb == "list")
        {
            return "OK list click=" + click_targets.keys.sorted() + " type=" + text_targets.keys.sorted()
        }
        if (parts.size < 2)
        {
            return "ERROR " + command + " : name is missing"
        }
        val name = parts[1]
        var text = ""
        if (parts.size > 2)
        {
            text = parts[2]
        }

        if ((verb != "click") && (verb != "type"))
        {
            return "ERROR " + command + " : unknown command"
        }

        // HINT: try again and again until the button or text field is on screen
        //       and ready, or until the waiting time is over
        var last_problem = "nothing with this name on screen"
        var waited_ms = 0L
        while (waited_ms < UI_TEST_TARGET_WAIT_MS)
        {
            val click_action = click_targets[name]
            val text_action = text_targets[name]
            val target_exists = ((verb == "click") && (click_action != null)) || ((verb == "type") && (text_action != null))
            if (target_exists)
            {
                var error_text: String? = null
                var not_ready = false
                // HINT: the UI may only be changed from the UI thread
                SwingUtilities.invokeAndWait {
                    try
                    {
                        if (verb == "click")
                        {
                            click_action!!()
                        }
                        else
                        {
                            text_action!!(text)
                        }
                    }
                    catch (_: UiTestNotReady)
                    {
                        not_ready = true
                    }
                    catch (e: Exception)
                    {
                        error_text = "" + e
                    }
                }
                if (error_text != null)
                {
                    return "ERROR " + command + " : " + error_text
                }
                if (!not_ready)
                {
                    return "OK " + command
                }
                last_problem = "not ready"
            }
            Thread.sleep(UI_TEST_TARGET_WAIT_STEP_MS)
            waited_ms = waited_ms + UI_TEST_TARGET_WAIT_STEP_MS
        }
        return "ERROR " + command + " : " + last_problem
    }
}

/**
 * Gives a click action a name for automated tests and returns the same
 * action. In normal builds this only returns [onClick].
 */
@Composable
fun ui_test_clickable(name: String, onClick: () -> Unit): () -> Unit
{
    if (UI_TEST_AUTOMATION_ENABLED)
    {
        val current_action = rememberUpdatedState(onClick)
        DisposableEffect(name) {
            UiTestAutomation.register_click(name) { current_action.value() }
            onDispose {
                UiTestAutomation.unregister(name)
            }
        }
    }
    return onClick
}

/**
 * Gives a text field a name for automated tests. [onText] gets the text
 * that the test wants to put into the field. Does nothing in normal builds.
 */
@Composable
fun UiTestTextTarget(name: String, onText: (String) -> Unit)
{
    if (UI_TEST_AUTOMATION_ENABLED)
    {
        val current_action = rememberUpdatedState(onText)
        DisposableEffect(name) {
            UiTestAutomation.register_text(name) { new_text -> current_action.value(new_text) }
            onDispose {
                UiTestAutomation.unregister(name)
            }
        }
    }
}
