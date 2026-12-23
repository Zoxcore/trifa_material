@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection", "PropertyName")

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.MainActivity
import com.zoffcc.applications.trifa.MainActivity.Companion.DEBUG_SET_FAKE_WEBCAM
import com.zoffcc.applications.trifa.MainActivity.Companion.main_init
import com.zoffcc.applications.trifa.TrifaToxService
import org.briarproject.briar.desktop.utils.InternationalizationUtils.i18n

/*
 * Starting and stopping the Tox core from the UI.
 *
 * start button -> (password dialog, if needed) -> start_tox() -> MainActivity.main_init()
 *
 * The Tox threads report progress in tox_running_state_wrapper (see ToxStatus.kt).
 * A small thread here waits for that and then updates the start button.
 */

private const val TAG = "trifa.ToxStartStop"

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
    var passwordInput by mutableStateOf("")
    var newPasswordInput by mutableStateOf("")
    var confirmPasswordInput by mutableStateOf("")
    var passwordError by mutableStateOf("")
}

/**
 * Starts the Tox core with the given password.
 */
fun start_tox(start_state: ToxStartState, pwd_hash: String, db_pwd: String)
{
        MainActivity.password_hash = pwd_hash
        MainActivity.db_password = db_pwd

        TrifaToxService.stop_me = false
        start_state.tox_running_state = "starting ..."
        start_state.start_button_text = start_state.tox_running_state
        tox_running_state_wrapper = start_state.tox_running_state
        start_button_text_wrapper = start_state.start_button_text
        Log.i(TAG, "----> tox_running_state = $tox_running_state_wrapper")
        Thread {
            Log.i(TAG, "waiting to startup ...")
            while (tox_running_state_wrapper != "running") {
                Thread.sleep(100)
                Log.i(TAG, "waiting ...")
            }
            Log.i(TAG, "is started now")
            start_state.tox_running_state = tox_running_state_wrapper
            start_state.start_button_text = i18n("ui.start_button.stop")
        }.start()
        TrifaToxService.stop_me = false
        savepathstore.createPathDirectories()
        main_init()
        if (DEBUG_SET_FAKE_WEBCAM) {
            Log.i(TAG, "****** DEBUG_SET_FAKE_WEBCAM ******")
            Log.i(TAG, "****** DEBUG_SET_FAKE_WEBCAM ******")
            Log.i(TAG, "****** DEBUG_SET_FAKE_WEBCAM ******")
            Log.i(TAG, "****** DEBUG_SET_FAKE_WEBCAM ******")
            avstatestore.state.video_in_device_set("video4linux2,v4l2")
            avstatestore.state.video_in_source_set("/dev/video10")
        }
}
