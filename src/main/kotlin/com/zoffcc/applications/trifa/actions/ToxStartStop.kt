@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection", "PropertyName")

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.OperatingSystem
import com.zoffcc.applications.trifa.MainActivity
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_by_public_key
import com.zoffcc.applications.trifa.MainActivity.Companion.password_hash_unencrypted_default
import com.zoffcc.applications.trifa.MainActivity.Companion.db_password_unencrypted_default
import com.zoffcc.applications.trifa_material.trifa_material.BuildConfig
import com.zoffcc.applications.trifa.MainActivity.Companion.DEBUG_SET_FAKE_WEBCAM
import com.zoffcc.applications.trifa.MainActivity.Companion.main_init
import com.zoffcc.applications.trifa.TrifaToxService

/*
 * Starting and stopping the Tox core from the UI.
 *
 * start button -> (password dialog, if needed) -> start_tox()
 *              -> (peer list dialog, only once) -> start_tox_now() -> MainActivity.main_init()
 *
 * The Tox threads report progress in tox_running_state_wrapper (see ToxStatus.kt).
 * A small thread here waits for that and then updates the start button.
 */

private const val TAG = "trifa.ToxStartStop"

// how often the waiting threads look if the Tox core has started or stopped
const val TOX_STATE_WAIT_STEP_MS = 100L

/**
 * What the start button and the password dialogs remember.
 * App() makes one of these and hands it to the parts that need it.
 */
class ToxStartState
{
    var start_button_text by mutableStateOf("start")
    var tox_running_state: String by mutableStateOf("stopped")

    var showSetPasswordDialog by mutableStateOf(false)
    var showUnlockDialog by mutableStateOf(false)
    var showSkipWarningDialog by mutableStateOf(false)
    var showPeerlistQuestionDialog by mutableStateOf(false)
    var passwordInput by mutableStateOf("")
    var newPasswordInput by mutableStateOf("")
    var confirmPasswordInput by mutableStateOf("")
    var passwordError by mutableStateOf("")
}

/**
 * Starts the Tox core with the given password. A user who does not know
 * about the persistent peer list yet is asked first, and OK starts Tox then.
 */
fun start_tox(start_state: ToxStartState, pwd_hash: String, db_pwd: String)
{
        MainActivity.password_hash = pwd_hash
        MainActivity.db_password = db_pwd

    if (PeerlistQuestion.must_ask(db_pwd))
    {
        start_state.showPeerlistQuestionDialog = true
    }
    else
    {
        start_tox_now(start_state)
    }
}

/**
 * Starts the Tox core, everything that the user must answer is answered.
 */
fun start_tox_now(start_state: ToxStartState)
{
    start_tox_core(start_state)
        if (DEBUG_SET_FAKE_WEBCAM) {
            Log.i(TAG, "****** DEBUG_SET_FAKE_WEBCAM ******")
            Log.i(TAG, "****** DEBUG_SET_FAKE_WEBCAM ******")
            Log.i(TAG, "****** DEBUG_SET_FAKE_WEBCAM ******")
            Log.i(TAG, "****** DEBUG_SET_FAKE_WEBCAM ******")
            select_fake_webcam()
        }
}

// HINT: the video source that test builds (CI) use in place of a camera.
//       Linux: the CI makes a fake camera with the number 10 and plays
//       a test video into it
private const val FAKE_WEBCAM_LINUX_DEVICE = "video4linux2,v4l2"
private const val FAKE_WEBCAM_LINUX_SOURCE = "/dev/video10"
//       Windows has no fake camera. The screen is used instead, the
//       video library can capture it without installing anything
private const val FAKE_WEBCAM_WINDOWS_DEVICE = "gdigrab"
private const val FAKE_WEBCAM_WINDOWS_SOURCE = "desktop"
//       macOS: the first screen, also without installing anything.
//       !! If macOS does not allow screen recording, opening it can wait
//       forever. The CI checks that before it turns the switch on !!
private const val FAKE_WEBCAM_MACOS_DEVICE = "avfoundation"
private const val FAKE_WEBCAM_MACOS_SOURCE = "Capture screen 0"

/**
 * Selects the video source for test builds, see DEBUG_SET_FAKE_WEBCAM.
 * Never throws. If the source does not work later, a call simply has
 * no outgoing video, the same as with no camera selected.
 */
fun select_fake_webcam()
{
    try
    {
        val os = OperatingSystem.getCurrent()
        if ((os == OperatingSystem.WINDOWS) || (os == OperatingSystem.WINDOWSARM))
        {
            avstatestore.state.video_in_device_set(FAKE_WEBCAM_WINDOWS_DEVICE)
            avstatestore.state.video_in_source_set(FAKE_WEBCAM_WINDOWS_SOURCE)
        }
        else if ((os == OperatingSystem.MACOS) || (os == OperatingSystem.MACARM))
        {
            avstatestore.state.video_in_device_set(FAKE_WEBCAM_MACOS_DEVICE)
            avstatestore.state.video_in_source_set(FAKE_WEBCAM_MACOS_SOURCE)
        }
        else
        {
            avstatestore.state.video_in_device_set(FAKE_WEBCAM_LINUX_DEVICE)
            avstatestore.state.video_in_source_set(FAKE_WEBCAM_LINUX_SOURCE)
        }
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("ToxStartStop.kt:select_fake_webcam", e)
    }
}

/**
 * The part of starting Tox that is the same with and without a password.
 * It shows "starting ..." on the start button, waits in a thread until the
 * Tox core runs, and then makes the button say "stop".
 */
fun start_tox_core(start_state: ToxStartState)
{
        TrifaToxService.stop_me = false
        start_state.tox_running_state = "starting ..."
        start_state.start_button_text = start_state.tox_running_state
        tox_running_state_wrapper = start_state.tox_running_state
        start_button_text_wrapper = start_state.start_button_text
        Log.i(TAG, "----> tox_running_state = $tox_running_state_wrapper")
        Thread {
            Log.i(TAG, "waiting to startup ...")
            while (tox_running_state_wrapper != "running") {
                Thread.sleep(TOX_STATE_WAIT_STEP_MS)
                Log.i(TAG, "waiting ...")
            }
            Log.i(TAG, "is started now")
            start_state.tox_running_state = tox_running_state_wrapper
            // HINT: the English word, TopBarToxControls.kt shows it in the language of the user
            start_state.start_button_text = "stop"
        }.start()
        TrifaToxService.stop_me = false
        savepathstore.createPathDirectories()
        main_init()
}

/**
 * Ends a running call, then stops the Tox core. A thread waits until Tox has
 * stopped, sets the button back to "start" and forgets the password.
 */
fun stop_tox(start_state: ToxStartState)
{
    if (avstatestore.state.call_with_friend_pubkey_get() != null)
    {
        val fnum = tox_friend_by_public_key(avstatestore.state.call_with_friend_pubkey_get())
        if (fnum != -1L)
        {
            MainActivity.shutdown_av_call(fnum)
        }
    }
    start_state.tox_running_state = "stopping ..."
    start_state.start_button_text = start_state.tox_running_state
    tox_running_state_wrapper = start_state.tox_running_state
    start_button_text_wrapper = start_state.start_button_text
    Log.i(TAG, "----> tox_running_state = $tox_running_state_wrapper")
    Thread {
        Log.i(TAG, "waiting to stop ...")
        while (tox_running_state_wrapper != "stopped")
        {
            Thread.sleep(TOX_STATE_WAIT_STEP_MS)
            Log.i(TAG, "waiting ...")
        }
        Log.i(TAG, "is stopped now")
        start_state.tox_running_state = tox_running_state_wrapper
        start_state.start_button_text = "start"
        // reset passwords to default -----------
        MainActivity.password_hash = password_hash_unencrypted_default
        MainActivity.db_password = db_password_unencrypted_default
        // reset passwords to default -----------
    }.start()
    TrifaToxService.stop_me = true
}

/**
 * Starts Tox. With an encrypted database (or on the very first start) this
 * opens a password dialog first, and the dialog starts Tox later.
 */
fun start_tox_or_ask_for_password(start_state: ToxStartState)
{
    if (BuildConfig.SQLCIPHER_ENABLED) {
        val toxFile = java.io.File(savepathstore.state.savePath + java.io.File.separator + "savedata.tox")
        val dbFile = java.io.File(MainActivity.PREF__database_files_dir + java.io.File.separator + "main.db")

        if (!toxFile.exists() && !dbFile.exists()) {
            // Fresh start
            start_state.passwordError = ""
            start_state.newPasswordInput = ""
            start_state.confirmPasswordInput = ""
            start_state.showSetPasswordDialog = true
        } else {
            // Normal startup
            val isUnencryptedOrEmptyPassword = testDatabasePassword(db_password_unencrypted_default)
            if (isUnencryptedOrEmptyPassword) {
                // No password needed
                start_tox(start_state, password_hash_unencrypted_default, db_password_unencrypted_default)
            } else {
                // Need password
                start_state.passwordInput = ""
                start_state.passwordError = ""
                start_state.showUnlockDialog = true
            }
        }
    } else {
        start_tox(start_state, password_hash_unencrypted_default, db_password_unencrypted_default)
    }
}
