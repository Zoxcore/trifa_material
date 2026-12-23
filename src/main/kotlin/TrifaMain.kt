@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection", "UnusedReceiverParameter", "LiftReturnOrAssignment", "CascadeIf", "SENSELESS_COMPARISON", "VARIABLE_WITH_REDUNDANT_INITIALIZER", "UNUSED_ANONYMOUS_PARAMETER", "REDUNDANT_ELSE_IN_WHEN", "ReplaceSizeCheckWithIsNotEmpty", "ReplaceRangeToWithRangeUntil", "ReplaceGetOrSet", "SimplifyBooleanWithConstants")

import androidx.compose.desktop.ui.tooling.preview.Preview
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.Slider
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextField
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.NoiseAware
import androidx.compose.material.icons.filled.RawOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoLabel
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.rememberScaffoldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowExceptionHandler
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.kdroid.composetray.utils.SingleInstanceManager
import com.vanniktech.emoji.Emoji
import com.vanniktech.emoji.EmojiManager
import com.vanniktech.emoji.ios.IosEmojiProvider
import com.vanniktech.emoji.search.SearchEmojiManager
import com.zoffcc.applications.ffmpegav.AVActivity
import com.zoffcc.applications.trifa.FriendAlias
import com.zoffcc.applications.trifa.AVState
import com.zoffcc.applications.trifa.AudioBar
import com.zoffcc.applications.trifa.AudioBar.audio_in_bar
import com.zoffcc.applications.trifa.AudioBar.audio_out_bar
import com.zoffcc.applications.trifa.EmojiStrAndName
import com.zoffcc.applications.trifa.HelperGeneric.get_trifa_build_str
import com.zoffcc.applications.trifa.HelperGeneric.ngc_video_frame_last_incoming_ts
import com.zoffcc.applications.trifa.HelperNotification.init_system_tray
import com.zoffcc.applications.trifa.HelperNotification.set_resouces_dir
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.MainActivity
import com.zoffcc.applications.trifa.MainActivity.Companion.DEBUG_SET_FAKE_WEBCAM
import com.zoffcc.applications.trifa.MainActivity.Companion.PREF__audio_input_filter
import com.zoffcc.applications.trifa.MainActivity.Companion.PREF__do_not_sync_av
import com.zoffcc.applications.trifa.MainActivity.Companion.PREF__v4l2_capture_force_mjpeg
import com.zoffcc.applications.trifa.MainActivity.Companion.PREF__video_bitrate_mode
import com.zoffcc.applications.trifa.MainActivity.Companion.accept_incoming_av_call
import com.zoffcc.applications.trifa.MainActivity.Companion.db_password
import com.zoffcc.applications.trifa.MainActivity.Companion.db_password_unencrypted_default
import com.zoffcc.applications.trifa.MainActivity.Companion.decline_incoming_av_call
import com.zoffcc.applications.trifa.MainActivity.Companion.main_init
import com.zoffcc.applications.trifa.MainActivity.Companion.password_hash_unencrypted_default
import com.zoffcc.applications.trifa.MainActivity.Companion.set_toxav_video_sending_quality
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_by_public_key
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_get_name
import com.zoffcc.applications.trifa.MainActivity.Companion.toxav_option_set
import com.zoffcc.applications.trifa.OperatingSystem
import com.zoffcc.applications.trifa.PrefsSettings
import com.zoffcc.applications.trifa.RandomNameGenerator
import com.zoffcc.applications.trifa.SingleComponentAspectRatioKeeperLayout
import com.zoffcc.applications.trifa.TAG
import com.zoffcc.applications.trifa.ToxVars
import com.zoffcc.applications.trifa.TrifaToxService
import com.zoffcc.applications.trifa.VideoBox
import com.zoffcc.applications.trifa_material.trifa_material.BuildConfig
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.briarproject.briar.desktop.navigation.BriarSidebar
import org.briarproject.briar.desktop.ui.HorizontalDivider
import org.briarproject.briar.desktop.ui.Tooltip
import org.briarproject.briar.desktop.ui.UiMode
import org.briarproject.briar.desktop.ui.VerticalDivider
import org.briarproject.briar.desktop.utils.InternationalizationUtils.i18n
import java.awt.Toolkit
import java.io.File
import java.util.*
import javax.swing.JPanel

private const val TAG = "trifa.Main.kt"
var emojis_cat_all_gropued: ArrayList<ArrayList<ArrayList<EmojiStrAndName>>> = ArrayList()
var emojis_cat_all_cat_names: ArrayList<String> = ArrayList()
var emojis_cat_all_cat_emoji: ArrayList<String> = ArrayList()
const val DISPLAY_SINGLE_INSTANCE_INFO = 1000L

@OptIn(DelicateCoroutinesApi::class, ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
@Preview
fun App()
{
    var start_button_text by remember { mutableStateOf("start") }
    var tox_running_state: String by remember { mutableStateOf("stopped") }

    // --- New State Variables for Password Dialogs ---
    var showSetPasswordDialog by remember { mutableStateOf(false) }
    var showUnlockDialog by remember { mutableStateOf(false) }
    var showSkipWarningDialog by remember { mutableStateOf(false) }
    var passwordInput by remember { mutableStateOf("") }
    var newPasswordInput by remember { mutableStateOf("") }
    var confirmPasswordInput by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf("") }
    // --- New State Variables for Password Dialogs ---

    fun startTox(pwd_hash: String, db_pwd: String) {
        MainActivity.password_hash = pwd_hash
        MainActivity.db_password = db_pwd

        TrifaToxService.stop_me = false
        tox_running_state = "starting ..."
        start_button_text = tox_running_state
        tox_running_state_wrapper = tox_running_state
        start_button_text_wrapper = start_button_text
        Log.i(TAG, "----> tox_running_state = $tox_running_state_wrapper")
        Thread {
            Log.i(TAG, "waiting to startup ...")
            while (tox_running_state_wrapper != "running") {
                Thread.sleep(100)
                Log.i(TAG, "waiting ...")
            }
            Log.i(TAG, "is started now")
            tox_running_state = tox_running_state_wrapper
            start_button_text = i18n("ui.start_button.stop")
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

    println("User data dir: " + APPDIRS.getUserDataDir())
    println("User data dir (roaming): " + APPDIRS.getUserDataDir(roaming = true))
    savepathstore.updatePath(APPDIRS.getUserDataDir(roaming = true))
    println("User config dir: " + APPDIRS.getUserConfigDir())
    println("User config dir (roaming): " + APPDIRS.getUserConfigDir(roaming = true))
    println("User cache dir: " + APPDIRS.getUserCacheDir())
    println("User log dir: " + APPDIRS.getUserLogDir())
    println("Site data dir: " + APPDIRS.getSiteDataDir())
    println("Site data dir (multi path): " + APPDIRS.getSiteDataDir(multiPath = true))
    println("Site config dir: " + APPDIRS.getSiteConfigDir())
    println("Site config dir (multi path): " + APPDIRS.getSiteConfigDir(multiPath = true))
    println("Shared dir: " + APPDIRS.getSharedDir())
    try
    {
        println("Prefs dir (estimation for linux): " + "~/.java/.userPrefs/" + global_prefs.absolutePath())
    }
    catch(_: Exception)
    {
    }

    Log.i(TAG, "resources dir: " + RESOURCESDIR)
    Log.i(TAG, "resources dir canonical: " + RESOURCESDIR.canonicalPath + File.separator)

    Log.i(TAG, "CCCC:" + PrefsSettings::class.java)

    globalstore.loadUiScale()
    var ui_scale by remember { mutableStateOf(globalstore.getUiScale()) }
    scaffoldState = rememberScaffoldState()
    ScaffoldCoroutineScope = rememberCoroutineScope()

    val videoInProcessor = remember { VideoStreamProcessor() }
    val videoOutProcessor = remember { VideoStreamProcessor() }

    DisposableEffect(Unit) {
        VideoManager.incomingProcessor = videoInProcessor
        VideoManager.outgoingProcessor = videoOutProcessor

        onDispose {
            VideoManager.incomingProcessor = null
            VideoManager.outgoingProcessor = null
            videoInProcessor.release()
            videoOutProcessor.release()
        }
    }

    Theme {
        Scaffold(modifier = Modifier.randomDebugBorder(), scaffoldState = scaffoldState) {
            Column() {
                Row(modifier = Modifier.randomDebugBorder().weight(0.999f)) {
                    var uiMode by remember { mutableStateOf(UiMode.CONTACTS) }
                    val main_top_tab_height by remember { mutableStateOf(MAIN_TOP_TAB_HEIGHT) }
                    BriarSidebar(uiMode = uiMode, setUiMode = { uiMode = it })
                    VerticalDivider()
                    Column(Modifier.randomDebugBorder()) {
                        Row(modifier = Modifier.randomDebugBorder().fillMaxWidth()
                            .height(if (uiMode != UiMode.NETPROFILER) main_top_tab_height else MAIN_TOP_TAB_MAPMODE_HEIGHT)) {
                            Column(modifier = Modifier.randomDebugBorder()) {
                                Row(Modifier.wrapContentHeight(), Arrangement.spacedBy(5.dp)) {
                                    if (globalstore.getApp_startup())
                                    {
                                        Log.i(TAG, "XXXXXXXXX:00:" + globalstore.getApp_startup())
                                        globalstore.setApp_startup(false)
                                        Log.i(TAG, "XXXXXXXXX:11:" + globalstore.getApp_startup())

                                        if (tox_running_state == "stopped")
                                        {
                                            if (global_prefs.getBoolean("main.auto_connect_tox_with_default_profile", false))
                                            {
                                                TrifaToxService.stop_me = false
                                                tox_running_state = "starting ..."
                                                start_button_text = tox_running_state
                                                tox_running_state_wrapper = tox_running_state
                                                start_button_text_wrapper = start_button_text
                                                Log.i(TAG, "----> tox_running_state = $tox_running_state_wrapper")
                                                Thread {
                                                    Log.i(TAG, "waiting to startup ...")
                                                    while (tox_running_state_wrapper != "running")
                                                    {
                                                        Thread.sleep(100)
                                                        Log.i(TAG, "waiting ...")
                                                    }
                                                    Log.i(TAG, "is started now")
                                                    tox_running_state = tox_running_state_wrapper
                                                    start_button_text = i18n("ui.start_button.stop")
                                                }.start()
                                                TrifaToxService.stop_me = false
                                                savepathstore.createPathDirectories()
                                                main_init()
                                            }
                                        }
                                    }

                                    Button(modifier = Modifier.width(140.dp), onClick = { // start/stop tox button
                                        if (tox_running_state == "running")
                                        {
                                            if (avstatestore.state.call_with_friend_pubkey_get() != null)
                                            {
                                                val fnum = tox_friend_by_public_key(avstatestore.state.call_with_friend_pubkey_get())
                                                if (fnum != -1L)
                                                {
                                                    MainActivity.shutdown_av_call(fnum)
                                                }
                                            }
                                            tox_running_state = "stopping ..."
                                            start_button_text = tox_running_state
                                            tox_running_state_wrapper = tox_running_state
                                            start_button_text_wrapper = start_button_text
                                            Log.i(TAG, "----> tox_running_state = $tox_running_state_wrapper")
                                            Thread {
                                                Log.i(TAG, "waiting to stop ...")
                                                while (tox_running_state_wrapper != "stopped")
                                                {
                                                    Thread.sleep(100)
                                                    Log.i(TAG, "waiting ...")
                                                }
                                                Log.i(TAG, "is stopped now")
                                                tox_running_state = tox_running_state_wrapper
                                                start_button_text = "start"
                                                // reset passwords to default -----------
                                                MainActivity.password_hash = password_hash_unencrypted_default
                                                MainActivity.db_password = db_password_unencrypted_default
                                                // reset passwords to default -----------
                                            }.start()
                                            TrifaToxService.stop_me = true
                                        } else if (tox_running_state == "stopped")
                                        {
                                            if (BuildConfig.SQLCIPHER_ENABLED) {
                                                val toxFile = java.io.File(savepathstore.state.savePath + java.io.File.separator + "savedata.tox")
                                                val dbFile = java.io.File(MainActivity.PREF__database_files_dir + java.io.File.separator + "main.db")

                                                if (!toxFile.exists() && !dbFile.exists()) {
                                                    // Fresh start
                                                    passwordError = ""
                                                    newPasswordInput = ""
                                                    confirmPasswordInput = ""
                                                    showSetPasswordDialog = true
                                                } else {
                                                    // Normal startup
                                                    val isUnencryptedOrEmptyPassword = testDatabasePassword(db_password_unencrypted_default)
                                                    if (isUnencryptedOrEmptyPassword) {
                                                        // No password needed
                                                        startTox(password_hash_unencrypted_default, db_password_unencrypted_default)
                                                    } else {
                                                        // Need password
                                                        passwordInput = ""
                                                        passwordError = ""
                                                        showUnlockDialog = true
                                                    }
                                                }
                                            } else {
                                                startTox(password_hash_unencrypted_default, db_password_unencrypted_default)
                                            }
                                        }
                                    }) {
                                        Text(start_button_text)
                                    }
                                    var online_button_text by remember { mutableStateOf("offline") }
                                    LaunchedEffect(online_button_text_wrapper) {
                                        while (isActive)
                                        {
                                            if (online_button_text != online_button_text_wrapper)
                                            {
                                                online_button_text = online_button_text_wrapper
                                            }
                                            delay(200) // Non-blocking delay
                                        }
                                    }
                                    var tox_network_health_text by remember { mutableStateOf("UNKNOWN") }
                                    LaunchedEffect(tox_network_health_text_wrapper) {
                                        while (isActive)
                                        {
                                            if (tox_network_health_text != tox_network_health_text_wrapper)
                                            {
                                                tox_network_health_text = tox_network_health_text_wrapper
                                            }
                                            delay(200) // Non-blocking delay
                                        }
                                    }
                                    var tox_gc_health_text by remember { mutableStateOf("UNKNOWN") }
                                    LaunchedEffect(tox_group_health_text_wrapper) {
                                        while (isActive)
                                        {
                                            if (tox_gc_health_text != tox_group_health_text_wrapper)
                                            {
                                                tox_gc_health_text = tox_group_health_text_wrapper
                                            }
                                            delay(200) // Non-blocking delay
                                        }
                                    }

                                    Tooltip(text = getOnlineButtonText(online_button_text)) {
                                        Button( // self connection state button
                                            modifier = Modifier.width(85.dp),
                                            onClick = {},
                                            border = BorderStroke(
                                                if (MainActivity.PREF__toxnoise_enabled_to_int_used_for_init == 1)
                                                    3.dp
                                                else
                                                    0.dp,
                                                if (MainActivity.PREF__toxnoise_enabled_to_int_used_for_init == 1)
                                                    Color.Red
                                                else
                                                    Color.Transparent
                                            ),
                                            colors = ButtonDefaults.buttonColors(),
                                            enabled = false) {
                                            Box(modifier = Modifier.size(16.dp).border(1.dp,
                                                Color.Black,
                                                CircleShape).background(Color(online_button_color_wrapper), CircleShape))
                                            // HINT: if you remove the next 2 lines, the button wont update!!
                                            val dummy = getOnlineButtonText(online_button_text)
                                            Text(text = dummy.take(0),
                                                fontSize = 8.sp)
                                        }
                                    }

                                    Tooltip(text = "Tox Health: Net=$tox_network_health_text | Group=$tox_gc_health_text") {
                                        Button(
                                            modifier = Modifier.width(35.dp), // No explicit height, just like the original
                                            onClick = {},
                                            // Transparent so our inner Row handles the colors edge-to-edge
                                            colors = ButtonDefaults.buttonColors(backgroundColor = Color.Transparent),
                                            // Remove default padding so the colors touch the edges of the button
                                            contentPadding = PaddingValues(0.dp),
                                            enabled = true
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    // Ensure it respects the standard Material button minimum height
                                                    .heightIn(min = 36.dp)
                                                    // Clip to the button's rounded corners so colors don't poke out
                                                    .clip(MaterialTheme.shapes.small)
                                            ) {
                                                // 1. The split colors: matches the exact size of the content Box below
                                                Row(modifier = Modifier.matchParentSize()) {
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight()
                                                            .background(Color(tox_network_health_color_wrapper))
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight()
                                                            .background(Color(tox_group_health_color_wrapper))
                                                    )
                                                }
                                                // 2. The invisible content: defines the natural height exactly like your original code
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(modifier = Modifier.weight(1f)) {
                                                        val dummyNet = tox_network_health_text
                                                        Text(text = dummyNet.take(0), fontSize = 8.sp, color = Color.Transparent)
                                                    }
                                                    Box(modifier = Modifier.weight(1f)) {
                                                        val dummyGc = tox_gc_health_text
                                                        Text(text = dummyGc.take(0), fontSize = 8.sp, color = Color.Transparent)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (uiMode != UiMode.NETPROFILER)
                                {
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Column {
                                            SaveDataPath()
                                            ToxIDTextField()
                                        }
                                        ToxIDQRCode()
                                    }
                                }
                            }

                            if (uiMode != UiMode.NETPROFILER)
                            {
                                Spacer(modifier = Modifier.width(5.dp))
                                val current_callstate2 by avstatestorecallstate.stateFlow.collectAsState()
                                when (current_callstate2.call_state)
                                {
                                    AVState.CALL_STATUS.CALL_STATUS_INCOMING ->
                                    {
                                        Row() {
                                            Column(modifier = Modifier.fillMaxHeight(1.0f).width(400.dp)
                                                .padding(10.dp)
                                                .dashedBorder(color = Color.Red,
                                                    strokeWidth = 5.dp,
                                                    cornerRadiusDp = 25.dp)) {
                                                Row(modifier = Modifier.padding(15.dp)) {
                                                    Spacer(Modifier.size(2.dp).weight(0.3f))
                                                    var fname: String? = ""
                                                    try
                                                    {
                                                        val call_pubkey = avstatestore.state.call_with_friend_pubkey_get()
                                                        fname = FriendAlias.display_name(call_pubkey, tox_friend_get_name(tox_friend_by_public_key(call_pubkey)))
                                                    } catch (_: Exception)
                                                    {
                                                    }
                                                    var text_value = "incoming Call"
                                                    if ((fname != null) && (fname != ""))
                                                    {
                                                        text_value = "incoming Call from: " + fname
                                                    }
                                                    Text(modifier = Modifier.align(Alignment.CenterVertically),
                                                        fontSize = 20.sp,
                                                        textAlign = TextAlign.Center,
                                                        text = text_value)
                                                    Spacer(Modifier.size(2.dp).weight(0.3f))
                                                }
                                                Row(modifier = Modifier.padding(15.dp)) {
                                                    Spacer(Modifier.width(70.dp))
                                                    IconButton(
                                                        icon = Icons.Filled.Check,
                                                        iconTint = Color.Green,
                                                        iconSize = 30.dp,
                                                        contentDescription = "start",
                                                        onClick = {
                                                            val calling_friend_pk = avstatestore.state.call_with_friend_pubkey_get()
                                                            if (calling_friend_pk != null)
                                                            {
                                                                accept_incoming_av_call(calling_friend_pk)
                                                            }
                                                        }
                                                    )
                                                    Spacer(Modifier.width(2.dp).weight(0.3f))
                                                    IconButton(
                                                        icon = Icons.Filled.Cancel,
                                                        iconTint = Color.Red,
                                                        iconSize = 30.dp,
                                                        contentDescription = "cancel",
                                                        onClick = {
                                                            if (avstatestore.state.call_with_friend_pubkey_get() != null)
                                                            {
                                                                decline_incoming_av_call()
                                                            }
                                                        }
                                                    )
                                                    Spacer(Modifier.width(70.dp))
                                                }
                                                Row()
                                                {
                                                    Spacer(Modifier.size(10.dp))
                                                }
                                            }
                                        }
                                    }
                                    AVState.CALL_STATUS.CALL_STATUS_NONE,
                                    AVState.CALL_STATUS.CALL_STATUS_CALLING,
                                    AVState.CALL_STATUS.CALL_STATUS_ENDING ->
                                    {
                                        Row(modifier = Modifier.randomDebugBorder().padding(3.dp)) {
                                            var video_in_box_width by remember { mutableStateOf(VIDEO_IN_BOX_WIDTH_SMALL) }
                                            var video_in_box_height by remember { mutableStateOf(VIDEO_IN_BOX_HEIGHT_SMALL) }
                                            val video_in_box_small by remember { mutableStateOf(true) }
                                            val video_in_box_width_fraction by remember { mutableStateOf(VIDEO_IN_BOX_WIDTH_FRACTION_SMALL) }
                                            var h265_encoder by remember { mutableStateOf(false) }
                                            Column(modifier = Modifier.fillMaxHeight(1.0f)) {
                                                if ((current_callstate2.call_state == AVState.CALL_STATUS.CALL_STATUS_NONE) &&
                                                    ((ngc_video_frame_last_incoming_ts + 2000) < System.currentTimeMillis()))
                                                {
                                                    val painter = painterResource("Tv-test-pattern-146649_640.png")
                                                    Tooltip(text = "incoming Video") {
                                                        Image(
                                                            modifier = Modifier.fillMaxWidth(video_in_box_width_fraction)
                                                                .padding(5.dp)
                                                                .weight(80.0f)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .border(1.dp, color = Color.Gray, RoundedCornerShape(10.dp)),
                                                            alpha = VIDEO_PLACEHOLDER_ALPHA,
                                                            contentScale = ContentScale.Crop,
                                                            painter = painter,
                                                            contentDescription = "incoming Video"
                                                        )
                                                    }
                                                } else
                                                {
                                                    if (avstatestorecallstate.state.video_in_popout)
                                                    {
                                                        IconButton(
                                                            modifier = Modifier.fillMaxWidth(video_in_box_width_fraction)
                                                                .padding(5.dp)
                                                                .weight(80.0f)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .border(1.dp, color = Color.Gray, RoundedCornerShape(10.dp)),
                                                            icon = Icons.Filled.Check,
                                                            iconTint = DELIVERY_CHECKMARK_COLOR,
                                                            enabled = false,
                                                            iconSize = 20.dp,
                                                            contentDescription = "Video in popout Window",
                                                            onClick = {}
                                                        )
                                                    } else
                                                    {
                                                        VideoBox(
                                                            processor = videoInProcessor,
                                                            modifier = Modifier.fillMaxWidth(video_in_box_width_fraction)
                                                                    .padding(5.dp)
                                                                    .weight(80.0f)
                                                        )
                                                    }
                                                }
                                                val current_vplayfps_state by avstatestorevplayfpsstate.stateFlow.collectAsState()
                                                /*
                                    // !! IMPORTANT !!
                                    // because for some reason the whole UI and all chat messages will repaint when this
                                    // element changes. i do not know why :-(
                                    Text(if (current_vplayfps_state.videoplayfps_state == 0) "" else (" fps: " + current_vplayfps_state.videoplayfps_state),
                                        fontSize = 11.sp,
                                        modifier = Modifier.height(VIDEO_STATS_TEXT_HEIGHT),
                                        maxLines = 1)
                                    // !! IMPORTANT !!
                                    // because for some reason the whole UI and all chat messages will repaint when this
                                    // element changes. i do not know why :-(
                                    Text(if (current_vplayfps_state.videocap_dec_bitrate == 0) "" else (" BR: " + current_vplayfps_state.videocap_dec_bitrate),
                                        fontSize = 11.sp,
                                        modifier = Modifier.height(VIDEO_STATS_TEXT_HEIGHT),
                                        maxLines = 1)
                                    */
                                                // !! IMPORTANT !!
                                                // because for some reason the whole UI and all chat messages will repaint when this
                                                // element changes. i do not know why :-(
                                                Text(" " + current_vplayfps_state.incomingResolution,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.height(VIDEO_STATS_TEXT_HEIGHT),
                                                    maxLines = 1)
                                            }
                                            Row() {
                                                val aux_icons_start_padding = 5.dp
                                                val aux_icons_end_padding = 5.dp
                                                val aux_icons_top_padding = 3.dp
                                                val aux_icons_size = 18.dp
                                                Column {
                                                    Tooltip(text = "toggle large incoming video size") {
                                                        Icon(modifier = Modifier.padding(start = aux_icons_start_padding, end = aux_icons_end_padding, top = aux_icons_top_padding).size(aux_icons_size).combinedClickable(
                                                            onClick = {
                                                                avstatestorecallstate.video_in_popout_update(!avstatestorecallstate.state.video_in_popout)
                                                                /*
                                                    if (video_in_box_small)
                                                    {
                                                        video_in_box_width = VIDEO_IN_BOX_WIDTH_BIG
                                                        video_in_box_height = VIDEO_IN_BOX_HEIGHT_BIG
                                                        main_top_tab_height = VIDEO_IN_BOX_HEIGHT_BIG
                                                        video_in_box_width_fraction = VIDEO_IN_BOX_WIDTH_FRACTION_BIG
                                                    } else
                                                    {
                                                        video_in_box_width = VIDEO_IN_BOX_WIDTH_SMALL
                                                        video_in_box_height = VIDEO_IN_BOX_HEIGHT_SMALL
                                                        main_top_tab_height = MAIN_TOP_TAB_HEIGHT
                                                        video_in_box_width_fraction = VIDEO_IN_BOX_WIDTH_FRACTION_SMALL
                                                    }
                                                    video_in_box_small = video_in_box_small.not()
                                                    Log.i(TAG, "update3: " + video_in_box_small)
                                                    */
                                                            }), imageVector = Icons.Default.Fullscreen,
                                                            contentDescription = "toggle large incoming video size"
                                                        )
                                                    }
                                                    var audio_filter_current_value by remember { mutableStateOf(PREF__audio_input_filter) }
                                                    Tooltip(text = "enable Noise Suppresion on audio capture") {
                                                        Icon(modifier = Modifier.padding(start = aux_icons_start_padding, end = aux_icons_end_padding, top = aux_icons_top_padding).size(aux_icons_size).combinedClickable(
                                                            onClick = {
                                                                if (PREF__audio_input_filter == 0)
                                                                {
                                                                    PREF__audio_input_filter = 1
                                                                } else
                                                                {
                                                                    PREF__audio_input_filter = 0
                                                                }
                                                                audio_filter_current_value = PREF__audio_input_filter
                                                                AVActivity.ffmpegav_apply_audio_filter(PREF__audio_input_filter)
                                                            }),
                                                            imageVector = Icons.Default.NoiseAware,
                                                            contentDescription = "enable Noise Suppresion on audio capture",
                                                            tint = if (audio_filter_current_value == 1) Color.Red else Color.DarkGray)
                                                    }
                                                    var video_force_mjpeg_value by remember { mutableStateOf(PREF__v4l2_capture_force_mjpeg) }
                                                    Tooltip(text = "force MJPEG on video capture") {
                                                        Icon(modifier = Modifier.padding(start = aux_icons_start_padding, end = aux_icons_end_padding, top = aux_icons_top_padding).size(aux_icons_size).combinedClickable(
                                                            onClick = {
                                                                if (PREF__v4l2_capture_force_mjpeg == 0)
                                                                {
                                                                    PREF__v4l2_capture_force_mjpeg = 1
                                                                } else
                                                                {
                                                                    PREF__v4l2_capture_force_mjpeg = 0
                                                                }
                                                                video_force_mjpeg_value = PREF__v4l2_capture_force_mjpeg
                                                            }),
                                                            imageVector = Icons.Default.RawOff,
                                                            contentDescription = "force MJPEG on video capture",
                                                            tint = if (video_force_mjpeg_value == 1) Color.Red else Color.DarkGray)
                                                    }
                                                    var do_not_sync_av_value by remember { mutableStateOf(PREF__do_not_sync_av) }
                                                    Tooltip(text = "force AV sync OFF") {
                                                        Icon(modifier = Modifier.padding(start = aux_icons_start_padding, end = aux_icons_end_padding, top = aux_icons_top_padding).size(aux_icons_size).combinedClickable(
                                                            onClick = {
                                                                if (PREF__do_not_sync_av == 0)
                                                                {
                                                                    PREF__do_not_sync_av = 1
                                                                } else
                                                                {
                                                                    PREF__do_not_sync_av = 0
                                                                }
                                                                do_not_sync_av_value = PREF__do_not_sync_av
                                                                MainActivity.tox_set_do_not_sync_av(PREF__do_not_sync_av)
                                                                println("tox_set_do_not_sync_av:2: " + PREF__do_not_sync_av)
                                                            }),
                                                            imageVector = Icons.Default.LinkOff,
                                                            contentDescription = "force AV sync OFF",
                                                            tint = if (do_not_sync_av_value == 1) Color.Red else Color.DarkGray)
                                                    }
                                                    var video_bitrate_mode_value by remember { mutableStateOf(PREF__video_bitrate_mode) }
                                                    Tooltip(text = "toggle video capture quality") {
                                                        Icon(modifier = Modifier.padding(start = aux_icons_start_padding, end = aux_icons_end_padding, top = aux_icons_top_padding).size(aux_icons_size).combinedClickable(
                                                            onClick = {
                                                                if (PREF__video_bitrate_mode == 0)
                                                                {
                                                                    PREF__video_bitrate_mode = 1
                                                                } else if (PREF__video_bitrate_mode == 1)
                                                                {
                                                                    PREF__video_bitrate_mode = 2
                                                                } else if (PREF__video_bitrate_mode == 2)
                                                                {
                                                                    PREF__video_bitrate_mode = 3
                                                                } else // PREF__video_bitrate_mode == 3
                                                                {
                                                                    PREF__video_bitrate_mode = 0
                                                                }
                                                                video_bitrate_mode_value = PREF__video_bitrate_mode

                                                                try
                                                                {
                                                                    if (!savepathstore.isEnabled())
                                                                    {
                                                                        set_toxav_video_sending_quality(PREF__video_bitrate_mode)
                                                                    }
                                                                } catch (_: java.lang.Exception)
                                                                {
                                                                }
                                                            }),
                                                            imageVector = Icons.Default.HighQuality,
                                                            contentDescription = "toggle video capture quality",
                                                            tint =
                                                                if (video_bitrate_mode_value == 0) Color.DarkGray
                                                                else if (video_bitrate_mode_value == 1) Color.Green
                                                                else if (video_bitrate_mode_value == 2) Color.Red
                                                                else Color(0xFFF900FF))
                                                    }
                                                    val current_callstate3 by avstatestorecallstate.stateFlow.collectAsState()
                                                    if (current_callstate3.call_state == AVState.CALL_STATUS.CALL_STATUS_CALLING)
                                                    {
                                                        Icon(modifier = Modifier.size(36.dp)
                                                            .align(Alignment.CenterHorizontally)
                                                            .combinedClickable(
                                                                onClick = {
                                                                    val friendnum = tox_friend_by_public_key(avstatestore.state.call_with_friend_pubkey_get())
                                                                    Log.i(TAG, "ffmpeg_devices_stop:002")
                                                                    avstatestore.state.ffmpeg_devices_stop()
                                                                    MainActivity.toxav_call_control(friendnum, ToxVars.TOXAV_CALL_CONTROL.TOXAV_CALL_CONTROL_CANCEL.value)
                                                                    MainActivity.on_call_ended_actions()
                                                                }),
                                                            imageVector = Icons.Filled.Cancel,
                                                            tint = Color.Red,
                                                            contentDescription = "stop Call")
                                                    }
                                                }
                                                Column {
                                                    Tooltip(text = "toggle H265 video encoder") {
                                                        Icon(modifier = Modifier.padding(start = aux_icons_start_padding, end = aux_icons_end_padding, top = aux_icons_top_padding).size(aux_icons_size).combinedClickable(
                                                            onClick = {
                                                                h265_encoder = h265_encoder.not()
                                                                if (h265_encoder)
                                                                {
                                                                    toxav_option_set(
                                                                        tox_friend_by_public_key(avstatestore.state.call_with_friend_pubkey_get()),
                                                                        ToxVars.TOXAV_OPTIONS_OPTION.TOXAV_ENCODER_CODEC_USED.value.toLong(),
                                                                        ToxVars.TOXAV_ENCODER_CODEC_USED_VALUE.TOXAV_ENCODER_CODEC_USED_H265.value.toLong())
                                                                } else
                                                                {
                                                                    toxav_option_set(
                                                                        tox_friend_by_public_key(avstatestore.state.call_with_friend_pubkey_get()),
                                                                        ToxVars.TOXAV_OPTIONS_OPTION.TOXAV_ENCODER_CODEC_USED.value.toLong(),
                                                                        ToxVars.TOXAV_ENCODER_CODEC_USED_VALUE.TOXAV_ENCODER_CODEC_USED_VP8.value.toLong())
                                                                }
                                                            }), imageVector = Icons.Default.VideoLabel,
                                                            tint = if (h265_encoder) Color.Red else Color.DarkGray,
                                                            contentDescription = "toggle H265 video encoder"
                                                        )
                                                    }
                                                }
                                            }
                                            Column {
                                                Spacer(modifier = Modifier.height(5.dp))
                                                var video_out_box_width by remember { mutableStateOf(VIDEO_OUT_BOX_WIDTH_SMALL) }
                                                var video_out_box_height by remember { mutableStateOf(VIDEO_OUT_BOX_HEIGHT_SMALL) }
                                                var video_out_box_small by remember { mutableStateOf(true) }
                                                if (current_callstate2.call_state == AVState.CALL_STATUS.CALL_STATUS_NONE)
                                                {
                                                    val painter = painterResource("Tv-test-pattern-146649_640.png")
                                                    Tooltip(text = "own Video") {
                                                        Image(
                                                            modifier = Modifier.size(video_out_box_width, video_out_box_height)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .border(1.dp, color = Color.Gray, RoundedCornerShape(10.dp)),
                                                            alpha = VIDEO_PLACEHOLDER_ALPHA,
                                                            contentScale = ContentScale.Crop,
                                                            painter = painter,
                                                            contentDescription = "own Video"
                                                        )
                                                    }
                                                } else
                                                {
                                                    VideoManager.outgoingProcessor?.let {
                                                        VideoBox(
                                                            processor = it,
                                                            backgroundColor = Color(VIDEO_BOX_BG_COLOR.red, VIDEO_BOX_BG_COLOR.green, VIDEO_BOX_BG_COLOR.blue),
                                                            modifier = Modifier.size(video_out_box_width, video_out_box_height)
                                                                .combinedClickable(
                                                                    interactionSource = remember { MutableInteractionSource() },
                                                                    indication = null,
                                                                    onClick = {
                                                                        if (video_out_box_small)
                                                                        {
                                                                            video_out_box_width = VIDEO_OUT_BOX_WIDTH_BIG
                                                                            video_out_box_height = VIDEO_OUT_BOX_HEIGHT_BIG
                                                                        } else
                                                                        {
                                                                            video_out_box_width = VIDEO_OUT_BOX_WIDTH_SMALL
                                                                            video_out_box_height = VIDEO_OUT_BOX_HEIGHT_SMALL
                                                                        }
                                                                        video_out_box_small = !video_out_box_small
                                                                        Log.i(TAG, "update1: " + video_out_box_small)
                                                                    }
                                                                )
                                                        )
                                                    }
                                                }
                                                val current_vicfps_state by avstatestorevcapfpsstate.stateFlow.collectAsState()
                                                /*
                                    // !! IMPORTANT !!
                                    // because for some reason the whole UI and all chat messages will repaint when this
                                    // element changes. i do not know why :-(
                                    Text(if (current_vicfps_state.videocapfps_state == 0) "" else ("fps: " + current_vicfps_state.videocapfps_state),
                                        fontSize = 11.sp,
                                        modifier = Modifier.height(VIDEO_STATS_TEXT_HEIGHT),
                                        maxLines = 1)
                                    // !! IMPORTANT !!
                                    // because for some reason the whole UI and all chat messages will repaint when this
                                    // element changes. i do not know why :-(
                                    Text(if (current_vicfps_state.videocap_enc_bitrate == 0) "" else (" BR: " + current_vicfps_state.videocap_enc_bitrate),
                                        fontSize = 11.sp,
                                        modifier = Modifier.height(VIDEO_STATS_TEXT_HEIGHT),
                                        maxLines = 1)
                                    */
                                                // !! IMPORTANT !!
                                                // because for some reason the whole UI and all chat messages will repaint when this
                                                // element changes. i do not know why :-(
                                                Text("" + current_vicfps_state.sourceResolution,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.height(VIDEO_STATS_TEXT_HEIGHT),
                                                    maxLines = 1)
                                                // !! IMPORTANT !!
                                                // because for some reason the whole UI and all chat messages will repaint when this
                                                // element changes. i do not know why :-(
                                                Text("" + current_vicfps_state.sourceFormat,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.height(VIDEO_STATS_TEXT_HEIGHT),
                                                    maxLines = 1)
                                            }
                                        }
                                    }
                                }

                                // =========== audio and video selectors ===========
                                // =========== audio and video selectors ===========
                                // =========== audio and video selectors ===========
                                AvDeviceSelectors()
                                // =========== audio and video selectors ===========
                                // =========== audio and video selectors ===========
                                // =========== audio and video selectors ===========

                            }
                        }
                        if (uiMode != UiMode.NETPROFILER)
                        {
                            Column(modifier = Modifier.randomDebugBorder().padding(4.dp)) {
                                val current_callstate3 by avstatestorecallstate.stateFlow.collectAsState()
                                val audio_bar_bgcolor = MaterialTheme.colors.background
                                if ((current_callstate3.call_state == AVState.CALL_STATUS.CALL_STATUS_NONE) &&
                                    ((ngc_video_frame_last_incoming_ts + 2000) < System.currentTimeMillis()))
                                {
                                    Box(modifier = Modifier.size(200.dp, 5.dp))
                                } else
                                {
                                    SwingPanel(
                                        modifier = Modifier.size(200.dp, 5.dp),
                                        factory = {
                                            JPanel(SingleComponentAspectRatioKeeperLayout(), true).apply {
                                                add(audio_out_bar)
                                                AudioBar.set_bar_bgcolor(audio_bar_bgcolor.toArgb(), audio_out_bar)
                                            }
                                        },
                                        update = { }
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                if ((current_callstate3.call_state == AVState.CALL_STATUS.CALL_STATUS_NONE) &&
                                    ((ngc_video_frame_last_incoming_ts + 2000) < System.currentTimeMillis()))
                                {
                                    Box(modifier = Modifier.size(200.dp, 5.dp))
                                } else
                                {
                                    SwingPanel(
                                        modifier = Modifier.size(200.dp, 5.dp),
                                        factory = {
                                            JPanel(SingleComponentAspectRatioKeeperLayout(), true).apply {
                                                add(audio_in_bar)
                                                AudioBar.set_bar_bgcolor(audio_bar_bgcolor.toArgb(), audio_in_bar)
                                            }
                                        },
                                        update = { }
                                    )
                                }
                            }
                            UIScaleItem(
                                label = i18n("ui.ui_textscale"),
                                description = "${i18n("ui.current_value")}: "
                                        + " " + ui_scale + ", " + i18n("ui.drag_slider_to_change")) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.width(200.dp)) {
                                    Icon(Icons.Default.FormatSize, null, Modifier.scale(0.7f))
                                    Slider(value = ui_scale,
                                        onValueChange = {
                                            ui_scale = it
                                            globalstore.updateUiScale(it)
                                            Log.i(TAG, "updateUiScale:density: $ui_scale")
                                        },
                                        onValueChangeFinished = { },
                                        valueRange = 0.6f..3f, steps = 6, // todo: without setting the width explicitly,
                                        //  the slider takes up the whole remaining space
                                        modifier = Modifier.width(150.dp))
                                    Icon(imageVector = Icons.Default.FormatSize, contentDescription = null)
                                }
                            }
                        }
                        HorizontalDivider(modifier = Modifier.fillMaxWidth())
                        MainContent(uiMode = uiMode, tox_running_state = tox_running_state, ui_scale = ui_scale)
                    }
                }
                HorizontalDivider(modifier = Modifier.fillMaxWidth().padding(0.dp))
                MainStatusBar()
            }

        }
    }

    if (showSetPasswordDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { /* Block UI; prevent clicking outside */ },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .padding(24.dp)
                .wrapContentHeight()
                .widthIn(max = 500.dp)
        ) {
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(28.dp),
                tonalElevation = 6.dp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    // Modern Two-Tier Header Layout
                    Column(modifier = Modifier.padding(bottom = 16.dp)) {
                        androidx.compose.material3.Text(
                            text = "Set Password",
                            style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        androidx.compose.material3.Text(
                            text = "This is a fresh start. Please set a password to encrypt your data on disk.",
                            style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                            fontSize = 18.sp, // Explicitly larger text
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // New Password Field
                    androidx.compose.material3.OutlinedTextField(
                        value = newPasswordInput,
                        onValueChange = { newPasswordInput = it; passwordError = "" },
                        label = { androidx.compose.material3.Text("New Password") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Confirm Password Field
                    val passwordsMatch = newPasswordInput.isNotEmpty() && newPasswordInput == confirmPasswordInput
                    val confirmBorderColor = if (confirmPasswordInput.isEmpty()) {
                        androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant
                    } else if (passwordsMatch) {
                        Color(0xFF4CAF50) // Green
                    } else {
                        androidx.compose.material3.MaterialTheme.colorScheme.error // Red
                    }

                    androidx.compose.material3.OutlinedTextField(
                        value = confirmPasswordInput,
                        onValueChange = { confirmPasswordInput = it; passwordError = "" },
                        label = { androidx.compose.material3.Text("Confirm Password") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        isError = confirmPasswordInput.isNotEmpty() && !passwordsMatch,
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = confirmBorderColor,
                            unfocusedBorderColor = confirmBorderColor,
                            focusedTextColor = if (confirmPasswordInput.isNotEmpty() && !passwordsMatch) androidx.compose.material3.MaterialTheme.colorScheme.error else androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = if (confirmPasswordInput.isNotEmpty() && !passwordsMatch) androidx.compose.material3.MaterialTheme.colorScheme.error else androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                        )
                    )

                    // Mismatch Indicator
                    if (confirmPasswordInput.isNotEmpty() && !passwordsMatch) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Icon(
                                Icons.Filled.Error,
                                contentDescription = null,
                                tint = androidx.compose.material3.MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            androidx.compose.material3.Text(
                                "Passwords do not match",
                                color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // General Error Message
                    if (passwordError.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Icon(
                                Icons.Filled.Error,
                                contentDescription = null,
                                tint = androidx.compose.material3.MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            androidx.compose.material3.Text(
                                passwordError,
                                color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Modern Action Buttons Layer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                // Trigger the warning dialog instead of skipping immediately
                                showSkipWarningDialog = true
                            }
                        ) {
                            androidx.compose.material3.Text(
                                text = "Skip Password",
                                style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        androidx.compose.material3.Button(
                            enabled = newPasswordInput.isNotEmpty() && newPasswordInput == confirmPasswordInput,
                            shape = RoundedCornerShape(100.dp),
                            onClick = {
                                if (newPasswordInput.isEmpty()) {
                                    passwordError = "Password cannot be empty"
                                } else if (newPasswordInput != confirmPasswordInput) {
                                    passwordError = "Passwords do not match"
                                } else {
                                    showSetPasswordDialog = false
                                    startTox(newPasswordInput, newPasswordInput)
                                }
                            }
                        ) {
                            androidx.compose.material3.Text(
                                text = "Set Password",
                                style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    // --- NEW: Skip Password Warning Dialog ---
    if (showSkipWarningDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSkipWarningDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .padding(24.dp)
                .wrapContentHeight()
                .widthIn(max = 500.dp)
        ) {
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(28.dp),
                tonalElevation = 6.dp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    // Warning Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 16.dp)
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Warning",
                            tint = androidx.compose.material3.MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        androidx.compose.material3.Text(
                            text = "Security Warning",
                            style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.error
                        )
                    }

                    androidx.compose.material3.Text(
                        text = "You are about to skip setting a password. This means your Tox save file and database will NOT be encrypted on disk.",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    androidx.compose.material3.Text(
                        text = "Anyone with physical or remote access to your files will be able to read your messages, contacts, and profile data in plain text. Are you sure you want to continue without encryption?",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 16.sp
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.TextButton(
                            onClick = { showSkipWarningDialog = false }
                        ) {
                            androidx.compose.material3.Text(
                                text = "Go Back",
                                style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        androidx.compose.material3.Button(
                            shape = RoundedCornerShape(100.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.error
                            ),
                            onClick = {
                                showSkipWarningDialog = false
                                showSetPasswordDialog = false
                                startTox(password_hash_unencrypted_default, db_password_unencrypted_default)
                            }
                        ) {
                            androidx.compose.material3.Text(
                                text = "Continue Unencrypted",
                                style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showUnlockDialog) {
        AlertDialog(
            onDismissRequest = { /* Block UI; prevent clicking outside */ },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .padding(24.dp)
                .wrapContentHeight()
                .widthIn(max = 500.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                tonalElevation = 6.dp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    // Modern Two-Tier Header Layout
                    Column(modifier = Modifier.padding(bottom = 16.dp)) {
                        Text(
                            text = "Unlock Database",
                            style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Your database is encrypted. Please enter your password to continue.",
                            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Password Field
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it; passwordError = "" },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        isError = passwordError.isNotEmpty(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant,
                            errorBorderColor = androidx.compose.material3.MaterialTheme.colorScheme.error,
                            errorCursorColor = androidx.compose.material3.MaterialTheme.colorScheme.error,
                            focusedLabelColor = if (passwordError.isNotEmpty()) androidx.compose.material3.MaterialTheme.colorScheme.error else androidx.compose.material3.MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = if (passwordError.isNotEmpty()) androidx.compose.material3.MaterialTheme.colorScheme.error else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )

                    // Error Message
                    if (passwordError.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Error,
                                contentDescription = null,
                                tint = androidx.compose.material3.MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                passwordError,
                                color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Modern Action Buttons Layer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            enabled = passwordInput.isNotEmpty(),
                            shape = RoundedCornerShape(100.dp),
                            onClick = {
                                if (passwordInput.isEmpty()) {
                                    passwordError = "Password cannot be empty"
                                } else {
                                    val isPasswordCorrect = testDatabasePassword(passwordInput)
                                    if (isPasswordCorrect) {
                                        showUnlockDialog = false
                                        passwordError = ""
                                        startTox(passwordInput, passwordInput)
                                    } else {
                                        passwordError = "Wrong password or database could not be opened. Please try again."
                                        passwordInput = ""
                                    }
                                }
                            }
                        ) {
                            Text(
                                text = "Unlock",
                                style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
} // End of App()

@OptIn(DelicateCoroutinesApi::class)
fun main(args: Array<String>) = application(exitProcessOnExit = true) {

    try
    {
        println("args START ============")
        println("args all:" + args.size)
        args.iterator().forEach {
            println("args:" + it)
        }
        println("args DONE  ============")
    }
    catch(e: Exception)
    {
        e.printStackTrace()
    }

    // -- check for single instance --
    // thanks to: https://github.com/kdroidFilter/ComposeNativeTray/blob/master/src/commonMain/kotlin/com/kdroid/composetray/utils/SingleInstanceManager.kt
    //
    var jump_single_instance by remember { mutableStateOf(false) }
    var isSingleInstance = SingleInstanceManager.isSingleInstance(
        onRestoreRequest = {
            // indicate that our main windows needs to be shown (if minimized now)
            globalstore.updateMinimized(false)
        }
    )

    var isOpenSingleInstance by remember { mutableStateOf(true) }
    if (!isSingleInstance) {
        var isAskingToCloseSingleInstance by remember { mutableStateOf(false) }
        if (isOpenSingleInstance)
        {
            Window(onCloseRequest = { isAskingToCloseSingleInstance = true }, title = "Info") {
                GlobalScope.launch {
                    delay(DISPLAY_SINGLE_INSTANCE_INFO)
                    isOpenSingleInstance = false
                }
                @OptIn(ExperimentalComposeUiApi::class)
                Column {
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = "TRIfA is already running",
                        style = MaterialTheme.typography.body1.copy(
                            fontSize = 22.sp,
                        ),
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Button(onClick = {
                        jump_single_instance = true
                        isOpenSingleInstance = false
                    }) {
                        Text("Start TRIfA anyway (in case of Error)")
                    }
                    if (isAskingToCloseSingleInstance)
                    {
                        isOpenSingleInstance = false
                    }
                }
            }
        }
        else
        {
            if (!jump_single_instance)
            {
                exitApplication()
                return@application
            }
        }
    }

    if ((jump_single_instance) || (isSingleInstance))
    {
        // -- check for single instance --
        try
        {
            // HINT: show proper name in MacOS Menubar
            // https://alvinalexander.com/java/java-application-name-mac-menu-bar-menubar-class-name/
            System.setProperty("com.apple.mrj.application.apple.menu.about.name", "TRIfA - Material")
            System.setProperty("apple.awt.application.name", "TRIfA - Material")
            System.setProperty("apple.laf.useScreenMenuBar", "true")
        } catch (e: java.lang.Exception)
        {
            e.printStackTrace()
        }

        try
        { // set "StartupWMClass" for Java Swing applications
            //
            // https://stackoverflow.com/a/29218320
            //
            val xToolkit: Toolkit = Toolkit.getDefaultToolkit()
            var awtAppClassNameField: java.lang.reflect.Field? = null
            awtAppClassNameField = xToolkit.javaClass.getDeclaredField("awtAppClassName")
            awtAppClassNameField.isAccessible = true
            awtAppClassNameField[xToolkit] = "TrifaMainKt" // this needs to be exactly the same String as "StartupWMClass" in the "*.desktop" file
        } catch (e: Exception)
        { // e.printStackTrace()
        }

        try
        {
            set_resouces_dir(RESOURCESDIR.canonicalPath)
        } catch (_: Exception)
        {
        }

        try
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
                        } catch (_: java.lang.Exception)
                        {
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
                        } catch (_: java.lang.Exception)
                        {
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
        } catch (e: Exception)
        {
            e.printStackTrace()
        }
        // ------- set UI look and feel to "system" for java AWT ----------
        // UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName())
        // ------- set UI look and feel to "system" for java AWT ----------
        init_system_tray(RESOURCESDIR.canonicalPath + File.separator + "icon-linux.png")

        MainAppStart()
    }
}

object AboutIcon : Painter() {
    override val intrinsicSize = Size(256f, 256f)

    override fun DrawScope.onDraw() {
        drawOval(Color(0xFFFFA500))
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun MainAppStart()
{
    globalstore.setDefaultDensity(LocalDensity.current.density)

    var use_custom_font_with_color_emoji = true
    try
    {
        val tmp = global_prefs.getBoolean("main.use_custom_font_with_color_emoji", true)
        if (tmp == false)
        {
            use_custom_font_with_color_emoji = false
        }
    } catch (_: Exception)
    {
    }

    try
    {
        // HINT: for some reason the fonts do not load on macOS
        if ((OperatingSystem.getCurrent() != OperatingSystem.MACOS) && (OperatingSystem.getCurrent() != OperatingSystem.MACARM))
        {
            NotoEmojiFont = FontFamily(
                Font(resource = "fonts/NotoColorEmoji.ttf", FontWeight.Normal),
            )
        }
    }
    catch(_: Exception)
    {
    }

    try
    {
        // HINT: for some reason the fonts do not load on macOS
        if ((OperatingSystem.getCurrent() != OperatingSystem.MACOS) && (OperatingSystem.getCurrent() != OperatingSystem.MACARM))
        {
            if (OperatingSystem.getCurrent() ==  OperatingSystem.LINUX)
            {
                if (use_custom_font_with_color_emoji)
                {
                    // HINT: use a patched font that noto color emoji with regular chars like numbers and spaces removed
                    // this will show emojis in texts but use the default font as fallback for anything that is not an emoji
                    DefaultFont = FontFamily(
                        Font(resource = "fonts/Noto-COLRv1_normal_chars_removed.ttf", FontWeight.Normal, FontStyle.Normal),
                        Font(resource = "fonts/Noto-COLRv1_normal_chars_removed.ttf", FontWeight.SemiBold, FontStyle.Normal),
                        Font(resource = "fonts/Noto-COLRv1_normal_chars_removed.ttf", FontWeight.Bold, FontStyle.Normal),
                        // Font(resource = "fonts/NotoSans-Regular.ttf", FontWeight.Normal, FontStyle.Normal),
                        // Font(resource = "fonts/NotoSans-SemiBold.ttf", FontWeight.SemiBold, FontStyle.Normal),
                        // Font(resource = "fonts/NotoSans-SemiBold.ttf", FontWeight.Bold, FontStyle.Normal),
                    )
                    /*
                    val default_font_file_with_path = RESOURCESDIR.toString() + "/" + "NotoSans-Regular.ttf"
                    Log.i(TAG, "font=" + default_font_file_with_path)
                    val f:  java.awt.Font =  java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT,
                        File(default_font_file_with_path))
                    val ge = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    ge.registerFont(f)
                    */
                }
                else
                {
                    DefaultFont = FontFamily(
                        // Font(resource = "fonts/Ubuntu-R.ttf", FontWeight.Normal, FontStyle.Normal),
                        // Font(resource = "fonts/Ubuntu-B.ttf", FontWeight.Bold, FontStyle.Normal),
                        Font(resource = "fonts/NotoSans-Regular.ttf", FontWeight.Normal, FontStyle.Normal),
                        Font(resource = "fonts/NotoSans-SemiBold.ttf", FontWeight.SemiBold, FontStyle.Normal),
                        Font(resource = "fonts/NotoSans-SemiBold.ttf", FontWeight.Bold, FontStyle.Normal),
                    )
                }
            }
        }
    }
    catch(e: Exception)
    {
        e.printStackTrace()
    }

    var display_status_info_for_av_calls = false
    try
    {
        val tmp = global_prefs.getBoolean("main.display_status_info_for_av_calls", false)
        if (tmp == true)
        {
            display_status_info_for_av_calls = true
        }
    } catch (_: Exception)
    {
    }
    avstatestorecallstate.display_av_stats(display_status_info_for_av_calls)

    var showIntroScreen by remember { mutableStateOf(true) }
    var firstRun by remember { mutableStateOf(true) }
    var inputTextToxSelfName by remember { mutableStateOf(RandomNameGenerator.getFullName(Random())) }
    try
    {
        val tmp = global_prefs.getBoolean("main.show_intro_screen", true)
        if (tmp == false)
        {
            showIntroScreen = false
            firstRun = false
        }
    } catch (_: Exception)
    {
    }
    println("globalstore.updateFirstRun:" + firstRun)
    if (firstRun)
    {
        globalstore.updateFirstRun(firstRun)
    }
    // ************* DEBUG ONLY *************
    // ************* DEBUG ONLY *************
    // ************* DEBUG ONLY *************
    // showIntroScreen = true
    // ************* DEBUG ONLY *************
    // ************* DEBUG ONLY *************
    // ************* DEBUG ONLY *************

    globalstore.loadUiDensity()
    val appIcon = painterResource("icon-linux.png")

    if (showIntroScreen)
    {
        // ----------- intro screen -----------
        // ----------- intro screen -----------
        // ----------- intro screen -----------
        var isOpen by remember { mutableStateOf(true) }
        var isAskingToClose by remember { mutableStateOf(false) }

        if (isOpen)
        {
            Window(onCloseRequest = { isAskingToClose = true }, title = "TRIfA Material - Welcome", icon = appIcon) {
                @OptIn(ExperimentalComposeUiApi::class)
                window.exceptionHandler = WindowExceptionHandler { e -> println("Exception in Compose: $e") }
                Column(Modifier.fillMaxSize()) {
                    Button(onClick = {
                        global_prefs.putBoolean("main.show_intro_screen", false)
                        showIntroScreen = false
                        isOpen = false
                    }) {
                        Text("Start TRIfA")
                    }
                    Text(
                        text = "\n    Welcome to TRIfA Material \n\n    A Tox Client for Desktop",
                        style = MaterialTheme.typography.body1.copy(
                            fontSize = 22.sp,
                        ),
                    )
                    Text(
                        modifier = Modifier.padding(top = 90.dp).align(Alignment.CenterHorizontally).width(400.dp),
                        text = "Choose a Name:",
                        style = MaterialTheme.typography.body1.copy(
                            fontSize = 15.sp,
                        ),
                    )
                    TextField(enabled = true,
                        modifier = Modifier.padding(top = 3.dp).align(Alignment.CenterHorizontally).width(400.dp).border(width = 1.dp, color = Color.Gray),
                        readOnly = false,
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 18.sp),
                        colors = TextFieldDefaults.textFieldColors(backgroundColor = Color(ChatColorsConfig.LIGHT__TEXTFIELD_BGCOLOR)),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrect = false),
                        value = inputTextToxSelfName,
                        placeholder = { Text("") },
                        onValueChange = { inputTextToxSelfName = it })

                    if (isAskingToClose)
                    {
                        isOpen = false
                    }
                }
            }
        }
        // ----------- intro screen -----------
        // ----------- intro screen -----------
        // ----------- intro screen -----------
    } else
    {
        // ----------- main app screen -----------
        // ----------- main app screen -----------
        // ----------- main app screen -----------
        globalstore.updateStartupSelfname(inputTextToxSelfName)
        var isOpen by remember { mutableStateOf(true) }
        var isAskingToClose by remember { mutableStateOf(false) }
        var state = rememberWindowState()
        var x_ = Dp(0.0f)
        var y_ = Dp(0.0f)
        var w_ = Dp(0.0f)
        var h_ = Dp(0.0f)
        var error = 0
        try
        {
            x_ = global_prefs.get("main.window.position.x", "").toFloat().dp
            y_ = global_prefs.get("main.window.position.y", "").toFloat().dp
            w_ = global_prefs.get("main.window.size.width", "").toFloat().dp
            h_ = global_prefs.get("main.window.size.height", "").toFloat().dp
            println("init:onWindowReload " + x_ + " " + y_ + " " + w_ + " " + h_)
        } catch (_: Exception)
        {
            error = 1
        }

        if (error == 0)
        {
            val wpos = WindowPosition(x = x_, y = y_)
            val wsize = DpSize(w_, h_)
            state = rememberWindowState(position = wpos, size = wsize)
        }

        if (isOpen)
        {
            var win_title_addon = "Unknown Version"
            try
            {
                win_title_addon = BuildConfig.APP_VERSION + " (Build: " + get_trifa_build_str() + ")"
            } catch (_: java.lang.Exception)
            {
            }
            Window(onCloseRequest = { isAskingToClose = true },
                title = "TRIfA - " + win_title_addon,
                icon = appIcon, state = state,
                focusable = true,
                onKeyEvent = {
                    if (!it.isMetaPressed && !it.isAltPressed && !it.isCtrlPressed && !it.isShiftPressed && it.key == Key.F11 && it.type == KeyEventType.KeyDown)
                    {
                        if (state.placement == WindowPlacement.Fullscreen)
                        {
                            state.placement = WindowPlacement.Floating
                        }
                        else
                        {
                            state.placement = WindowPlacement.Fullscreen
                        }
                        true
                    }
                    else if (!it.isMetaPressed && !it.isAltPressed && !it.isCtrlPressed && !it.isShiftPressed && it.key == Key.Escape && it.type == KeyEventType.KeyDown)
                    {
                        if (state.placement == WindowPlacement.Fullscreen)
                        {
                            state.placement = WindowPlacement.Floating
                            true
                        }
                        else
                        {
                            false
                        }
                    } else
                    {
                        false
                    }
                }
            ) {
                @OptIn(ExperimentalComposeUiApi::class)
                window.exceptionHandler = WindowExceptionHandler { e -> println("Exception in Compose: $e") }
                if (isAskingToClose)
                {
                    Dialog(
                        onCloseRequest = { isAskingToClose = false },
                        title = i18n("ui.close_trifa"),
                    ) {
                        Button(onClick = {
                            if (tox_running_state_wrapper == "running")
                            {
                                set_tox_running_state("stopping ...")
                                TrifaToxService.stop_me = true
                                runBlocking(Dispatchers.Default) {
                                    Log.i(TAG, "waiting to shutdown ...")
                                    while (tox_running_state_wrapper != "stopped")
                                    {
                                        delay(100)
                                        Log.i(TAG, "waiting ...")
                                    }
                                    Log.i(TAG, "closing application")
                                    closing_application = true
                                    isOpen = false
                                }
                            } else
                            {
                                Log.i(TAG, "closing application")
                                isOpen = false
                                closing_application = true
                            }
                        }) {
                            Text(i18n("ui.yes"))
                        }
                    }
                }
                val windowInfo = LocalWindowInfo.current
                LaunchedEffect(windowInfo) {
                    snapshotFlow { windowInfo.isWindowFocused }.collect { onWindowFocused ->
                        onWindowFocused(onWindowFocused)
                    }
                }

                LaunchedEffect(state) {
                    // 1. Log whenever the minimized state changes
                    snapshotFlow { state.isMinimized }.onEach { minimized ->
                        //DEBUG_WINDOW_SIZE_LOG//println("[LOG MINIMIZE] isMinimized: $minimized | Current Placement: ${state.placement}")
                        onWindowMinimised(minimized)
                    }.launchIn(this)

                    // 2. Log every single size change across all modes
                    snapshotFlow { state.size }.onEach { size ->
                        val modeStr = when(state.placement) {
                            WindowPlacement.Fullscreen -> "FULLSCREEN"
                            WindowPlacement.Maximized -> "MAXIMIZED"
                            WindowPlacement.Floating -> "NORMAL WINDOW"
                        }
                        //DEBUG_WINDOW_SIZE_LOG//println("[LOG SIZE] Mode: $modeStr | Size: ${size.width.value}x${size.height.value}")
                        onWindowResize(size)
                    }.launchIn(this)

                    // 3. Log every single position change across all modes
                    snapshotFlow { state.position }.filter { it.isSpecified }.onEach { position ->
                        val modeStr = when(state.placement) {
                            WindowPlacement.Fullscreen -> "FULLSCREEN"
                            WindowPlacement.Maximized -> "MAXIMIZED"
                            WindowPlacement.Floating -> "NORMAL WINDOW"
                        }
                        //DEBUG_WINDOW_SIZE_LOG//println("[LOG POS] Mode: $modeStr | Position: X=${position.x.value}, Y=${position.y.value}")
                        onWindowRelocate(position)
                    }.launchIn(this)
                }

                // var ui_density by remember { mutableStateOf(globalstore.getUiDensity()) }
                // val manual_recompose = remember { mutableStateOf(globalstore.state.ui_density) }
                CompositionLocalProvider(
                    LocalDensity provides Density(globalstore.state.ui_density)
                )
                {
                    val globalstore__ by globalstore.stateFlow.collectAsState()
                    if (!globalstore__.mainwindow_minimized)
                    {
                        // un-minimize main window when someone tried to open another instance of this app
                        state.isMinimized = false
                        globalstore.updateMinimized(false)
                    }
                    App()
                }
            }

            // ------------ incoming video popup window ------------
            // ------------ incoming video popup window ------------
            val current_callstate by avstatestorecallstate.stateFlow.collectAsState()
            if (current_callstate.video_in_popout)
            {
                val video_in_popout_window_state = rememberWindowState()
                Window(onCloseRequest = { avstatestorecallstate.video_in_popout_update(false) },
                    focusable = true,
                    state = video_in_popout_window_state,
                    onKeyEvent = {
                        if (!it.isMetaPressed && !it.isAltPressed && !it.isCtrlPressed && !it.isShiftPressed && it.key == Key.F11 && it.type == KeyEventType.KeyDown)
                        {
                            if (video_in_popout_window_state.placement == WindowPlacement.Fullscreen)
                            {
                                video_in_popout_window_state.placement = WindowPlacement.Floating
                            }
                            else
                            {
                                video_in_popout_window_state.placement = WindowPlacement.Fullscreen
                            }
                            true
                        }
                        else if (!it.isMetaPressed && !it.isAltPressed && !it.isCtrlPressed && !it.isShiftPressed && it.key == Key.Escape && it.type == KeyEventType.KeyDown)
                        {
                            if (video_in_popout_window_state.placement == WindowPlacement.Fullscreen)
                            {
                                video_in_popout_window_state.placement = WindowPlacement.Floating
                                true
                            }
                            else
                            {
                                false
                            }
                        } else
                        {
                            false
                        }
                    },
                    title = "incoming Video",
                    icon = appIcon) {
                    Column(Modifier.randomDebugBorder().fillMaxSize()) {
                        VideoManager.incomingProcessor?.let {
                            VideoBox(
                                processor = it,
                                backgroundColor = Color(VIDEO_BOX_BG_COLOR.red, VIDEO_BOX_BG_COLOR.green, VIDEO_BOX_BG_COLOR.blue),
                                modifier = Modifier.randomDebugBorder().fillMaxSize()
                            )
                        }
                    }
                }
            }
            // ------------ incoming video popup window ------------
            // ------------ incoming video popup window ------------
        }
        // ----------- main app screen -----------
        // ----------- main app screen -----------
        // ----------- main app screen -----------
    }
}

private fun onWindowFocused(focused: Boolean)
{
    // println("onWindowFocused $focused")
    globalstore.updateFocused(focused)
}

private fun onWindowMinimised(minimised: Boolean)
{
    // println("onWindowMinimised $minimised")
    globalstore.updateMinimized(minimised)
}

private fun onWindowResize(size: DpSize)
{
    // println("size: onWindowResize $size " + size.width.value.toString() + " " + size.height.value.toString())
    global_prefs.put("main.window.size.width", size.width.value.toString())
    global_prefs.put("main.window.size.height", size.height.value.toString())
}

private fun onWindowRelocate(position: WindowPosition)
{
    // println("pos : onWindowRelocate $position " + position.x.value.toString() + " " + position.y.value.toString())
    global_prefs.put("main.window.position.x", position.x.value.toString())
    global_prefs.put("main.window.position.y", position.y.value.toString())
}
