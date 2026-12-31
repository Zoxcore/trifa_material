@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection", "UnusedReceiverParameter", "LiftReturnOrAssignment", "CascadeIf", "SENSELESS_COMPARISON", "VARIABLE_WITH_REDUNDANT_INITIALIZER", "UNUSED_ANONYMOUS_PARAMETER", "REDUNDANT_ELSE_IN_WHEN", "ReplaceSizeCheckWithIsNotEmpty", "ReplaceRangeToWithRangeUntil", "ReplaceGetOrSet", "SimplifyBooleanWithConstants")

import com.zoffcc.applications.trifa.AVState
import com.zoffcc.applications.trifa.mainwindow.save_top_bar_hidden_pref
import com.zoffcc.applications.trifa.mainwindow.top_bar_hidden_pref
import com.zoffcc.applications.trifa.mainwindow.TopBarHideButton
import com.zoffcc.applications.trifa.mainwindow.animated_top_bar_open_state
import com.zoffcc.applications.trifa.mainwindow.TOP_BAR_MIN_ALPHA
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import com.zoffcc.applications.trifa.mainwindow.TopBarCard
import com.zoffcc.applications.trifa.mainwindow.TopBarCardDivider
import com.zoffcc.applications.trifa.mainwindow.TOP_BAR_CARD_PADDING
import com.zoffcc.applications.trifa.mainwindow.TOP_BAR_CONTROL_CARD_WIDTH
import androidx.compose.foundation.background
import com.zoffcc.applications.trifa.utils.use_chosen_language
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.use_chosen_look
import com.zoffcc.applications.trifa.design.components.AppTextField
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.AppThemeRoot
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.IgnoredErrors
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.desktop.ui.tooling.preview.Preview
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowExceptionHandler
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.kdroid.composetray.utils.SingleInstanceManager
import com.zoffcc.applications.trifa.HelperGeneric.get_trifa_build_str
import com.zoffcc.applications.trifa.HelperNotification.init_system_tray
import com.zoffcc.applications.trifa.HelperNotification.set_resouces_dir
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.OperatingSystem
import com.zoffcc.applications.trifa.RandomNameGenerator
import com.zoffcc.applications.trifa.TAG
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import com.zoffcc.applications.trifa.navigation.Sidebar
import com.zoffcc.applications.trifa.ui.HorizontalDivider
import com.zoffcc.applications.trifa.ui.UiMode
import com.zoffcc.applications.trifa.ui.VerticalDivider
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import java.awt.Toolkit
import java.io.File
import java.util.*
import com.zoffcc.applications.trifa.ui.ConfirmDialog
import com.zoffcc.applications.trifa.ui.OpenFileDialog
import com.zoffcc.applications.trifa.ui.PeerlistQuestionDialog
import com.zoffcc.applications.trifa.design.OwnChatBackground
import kotlinx.coroutines.withContext

// HINT: sizes that only this file uses
private val INTRO_NAME_LABEL_TOP_PADDING = 90.dp

private const val TAG = "trifa.Main.kt"
const val DISPLAY_SINGLE_INSTANCE_INFO = 1000L

/**
 * The content of the main window.
 *
 *   +---------+-----------------------------------------------+
 *   | Sidebar | ToxControlRow  | CallPanel | AvDeviceSelectors |   top bar
 *   |         | data path, id  |           |                   |
 *   |         +-----------------------------------------------+
 *   |         | TextScaleSlider                                |
 *   |         +-----------------------------------------------+
 *   |         | MainContent (contacts, groups, settings ...)   |
 *   +---------+-----------------------------------------------+
 *   | MainStatusBar                                           |
 *   +---------------------------------------------------------+
 */
@Composable
@Preview
fun App()
{
    // HINT: everything the start button and the password dialogs remember
    val start_state = remember { ToxStartState() }

    set_and_log_app_directories()

    globalstore.loadUiScale()
    var ui_scale by remember { mutableStateOf(globalstore.getUiScale()) }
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

    AppThemeRoot {
        Scaffold(modifier = Modifier.randomDebugBorder(),
            containerColor = AppTheme.colors.base.window_background,
            snackbarHost = { SnackbarHost(snackbarHostState) }) {
            Column() {
                Row(modifier = Modifier.randomDebugBorder().weight(0.999f)) {
                    var uiMode by remember { mutableStateOf(UiMode.CONTACTS) }
                    // HINT: the user can hide most of the top bar. While a call is
                    //       running or coming in it is always shown, the call buttons are in it
                    var top_bar_hidden by remember { mutableStateOf(top_bar_hidden_pref()) }
                    val current_call_state by avstatestorecallstate.stateFlow.collectAsState()
                    val call_is_active = (current_call_state.call_state != AVState.CALL_STATUS.CALL_STATUS_NONE)
                    // HINT: the network profiler needs the space, so it gets a smaller top bar
                    val show_full_top_bar = (uiMode != UiMode.NETPROFILER) && (call_is_active || !top_bar_hidden)
                    // HINT: hiding and showing is smooth: the height changes step by
                    //       step, and the parts of the full bar stay while it closes
                    val top_bar_open = animated_top_bar_open_state(
                        show_full = show_full_top_bar,
                        full_height = AppTheme.sizes.main_top_tab_height,
                        small_height = AppTheme.sizes.main_top_tab_mapmode_height
                    )

                    Sidebar(uiMode = uiMode, setUiMode = { uiMode = it })
                    VerticalDivider()
                    Column(Modifier.randomDebugBorder()) {
                        // ---------- top bar ----------
                        // HINT: the top bar is a panel of its own, like the sidebar
                        Column(Modifier.fillMaxWidth().background(AppTheme.colors.base.panel_background)) {
                        Row(modifier = Modifier.randomDebugBorder().fillMaxWidth().height(top_bar_open.height)
                            // HINT: while the bar closes, what does not fit is cut off
                            .clipToBounds()
                            // HINT: the space at the end keeps the last card away from
                            //       the edge of the window in a narrow window. The space
                            //       at the bottom is the same as at the top, also while
                            //       the bar is hidden
                            .padding(start = AppTheme.spacing.small, top = AppTheme.spacing.small,
                                end = AppTheme.spacing.small, bottom = AppTheme.spacing.small)) {
                            // HINT: the first card: start button and states in the first
                            //       row, below it the data folder and our Tox ID
                            TopBarCard(modifier = Modifier.randomDebugBorder().width(TOP_BAR_CONTROL_CARD_WIDTH)) {
                                Column {
                                    Row(modifier = Modifier.padding(TOP_BAR_CARD_PADDING),
                                        horizontalArrangement = Arrangement.spacedBy(TOP_BAR_CARD_PADDING),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        ToxControlRow(start_state = start_state, modifier = Modifier.weight(1f))
                                        if (uiMode != UiMode.NETPROFILER)
                                        {
                                            TopBarHideButton(
                                                hidden = !show_full_top_bar,
                                                // HINT: no hiding while a call is active
                                                enabled = !call_is_active,
                                                onToggle = {
                                                    top_bar_hidden = !top_bar_hidden
                                                    save_top_bar_hidden_pref(top_bar_hidden)
                                                }
                                            )
                                        }
                                    }
                                    if (top_bar_open.show_full_content)
                                    {
                                        TopBarCardDivider()
                                        SaveDataPath()
                                        TopBarCardDivider()
                                        ToxIDTextField()
                                    }
                                }
                            }
                            if (top_bar_open.show_full_content)
                            {
                                // HINT: these two cards fade while the bar opens or closes.
                                //       They are never fully invisible: that way they are
                                //       painted once before the bar opens, and opening
                                //       does not stutter
                                Row(modifier = Modifier.alpha(top_bar_open.open_fraction.coerceAtLeast(TOP_BAR_MIN_ALPHA))) {
                                    Spacer(modifier = Modifier.width(AppTheme.spacing.small))
                                    CallPanel(videoInProcessor = videoInProcessor)
                                    AvDeviceSelectors()
                                }
                            }
                        }
                        if (top_bar_open.show_full_content)
                        {
                            // HINT: the row of the slider gets lower and fades with the bar
                            Box(modifier = Modifier
                                .height(AppTheme.sizes.uiscale_item_height * top_bar_open.open_fraction)
                                .clipToBounds()
                                .alpha(top_bar_open.open_fraction)) {
                                TextScaleSlider(
                                    ui_scale = ui_scale,
                                    onUiScaleChange = {
                                        ui_scale = it
                                        globalstore.updateUiScale(it)
                                        Log.i(TAG, "updateUiScale:density: $ui_scale")
                                    }
                                )
                            }
                            // HINT: a little space between the slider and the line
                            //       below the top bar. It closes with the bar too
                            Spacer(modifier = Modifier.height(AppTheme.spacing.extra_small * top_bar_open.open_fraction))
                        }
                        }
                        HorizontalDivider(modifier = Modifier.fillMaxWidth())
                        // ---------- the selected screen ----------
                        MainContent(uiMode = uiMode, tox_running_state = start_state.tox_running_state, ui_scale = ui_scale)
                    }
                }
                HorizontalDivider(modifier = Modifier.fillMaxWidth().padding(0.dp))
                MainStatusBar()
            }
        }
    }

    // ---------- dialogs that the start button can open ----------
    // HINT: they are outside of the block above, so they need the app theme again
    AppThemeRoot {
        if (start_state.showSetPasswordDialog)
        {
            SetPasswordDialog(start_state = start_state)
        }

        if (start_state.showSkipWarningDialog)
        {
            SkipPasswordWarningDialog(start_state = start_state)
        }

        if (start_state.showUnlockDialog)
        {
            UnlockDatabaseDialog(start_state = start_state)
        }

        if (start_state.showPeerlistQuestionDialog)
        {
            PeerlistQuestionDialog(start_state = start_state)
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
            // HINT: the main window is not created yet, so load the saved UI density here too.
            //       Without it this window is too small on a screen with a high DPI
            globalstore.setDefaultDensity(LocalDensity.current.density)
            globalstore.loadUiDensity()
            Window(onCloseRequest = { isAskingToCloseSingleInstance = true }, title = "Info") {
                GlobalScope.launch {
                    delay(DISPLAY_SINGLE_INSTANCE_INFO)
                    isOpenSingleInstance = false
                }
                CompositionLocalProvider(
                    LocalDensity provides Density(globalstore.state.ui_density)
                )
                {
                    @OptIn(ExperimentalComposeUiApi::class)
                    Column {
                        Spacer(modifier = Modifier.height(AppTheme.spacing.extra_small_plus))
                        AppText(
                            text = i18n("ui.already_running"),
                            style = AppTheme.type.body_large.copy(
                                fontSize = AppTheme.text.title,
                            ),
                        )
                        Spacer(modifier = Modifier.height(AppTheme.spacing.extra_small_plus))
                        AppButton(onClick = {
                            jump_single_instance = true
                            isOpenSingleInstance = false
                        }) {
                            AppText(i18n("ui.start_anyway"))
                        }
                        if (isAskingToCloseSingleInstance)
                        {
                            isOpenSingleInstance = false
                        }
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
        } catch (e: Exception)
        {
            IgnoredErrors.log("TrifaMain.kt:main", e)
        }

        try
        {
            load_emoji_categories()
        } catch (e: Exception)
        {
            e.printStackTrace()
        }
        // ------- set UI look and feel to "system" for java AWT ----------
        // UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName())
        // ------- set UI look and feel to "system" for java AWT ----------
        init_system_tray(RESOURCESDIR.canonicalPath + File.separator + "icon-linux.png")

        // HINT: does nothing in normal builds, see UiTestAutomation.kt
        UiTestAutomation.start()

        MainAppStart()
    }
}

object AboutIcon : Painter() {
    override val intrinsicSize = Size(256f, 256f)

    override fun DrawScope.onDraw() {
        drawOval(AppTheme.colors.base.about_icon)
    }
}

/**
 * Loads the chat background picture of the user from the data folder,
 * and again when the user changes the data folder.
 *
 * HINT: only call this inside of a Window. collectAsState() never ends by itself,
 *       and outside of a Window the app would wait for it forever when it is closed.
 */
@Composable
private fun load_own_chat_background()
{
    val savepath_state by savepathstore.stateFlow.collectAsState()
    LaunchedEffect(savepath_state.savePath) {
        withContext(Dispatchers.IO) {
            OwnChatBackground.load(savepath_state.savePath)
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun MainAppStart()
{
    globalstore.setDefaultDensity(LocalDensity.current.density)

    load_app_fonts()
    use_chosen_look()
    use_chosen_language()

    var display_status_info_for_av_calls = false
    try
    {
        val tmp = global_prefs.getBoolean("main.display_status_info_for_av_calls", false)
        if (tmp == true)
        {
            display_status_info_for_av_calls = true
        }
    } catch (e: Exception)
    {
        IgnoredErrors.log("TrifaMain.kt:MainAppStart", e)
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
    } catch (e: Exception)
    {
        IgnoredErrors.log("TrifaMain.kt:MainAppStart#2", e)
    }
    println("globalstore.updateFirstRun:" + firstRun)
    if (firstRun)
    {
        globalstore.updateFirstRun(firstRun)
    }

    globalstore.loadUiDensity()
    val appIcon = painterResource("icon-linux.png")

    if (showIntroScreen)
    {
        // ----------- intro screen -----------
        // ----------- intro screen -----------
        // ----------- intro screen -----------
        IntroWindow(
            appIcon = appIcon,
            self_name = inputTextToxSelfName,
            onSelfNameChange = {
                inputTextToxSelfName = it
            },
            onStart = {
                showIntroScreen = false
            }
        )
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
        // HINT: only read at the start, it is saved again whenever the window changes
        val saved_placement = remember { saved_window_placement() }
        if (saved_placement != null)
        {
            state = rememberWindowState(position = saved_placement.position, size = saved_placement.size)
        }

        val bounds_keeper = remember { WindowBoundsKeeper() }
        if (isOpen)
        {
            var win_title_addon = "Unknown Version"
            try
            {
                win_title_addon = BuildConfig.APP_VERSION + " (Build: " + get_trifa_build_str() + ")"
            } catch (e: java.lang.Exception)
            {
                IgnoredErrors.log("TrifaMain.kt:MainAppStart#3", e)
            }
            Window(onCloseRequest = {
                    // HINT: the dialog is inside this window, so the window must be visible
                    state.isMinimized = false
                    isAskingToClose = true
                },
                title = "TRIfA - " + win_title_addon,
                icon = appIcon, state = state,
                focusable = true,
                onKeyEvent = { fullscreen_key_pressed(it, state, bounds_keeper) }
            ) {
                @OptIn(ExperimentalComposeUiApi::class)
                window.exceptionHandler = WindowExceptionHandler { e -> println("Exception in Compose: $e") }
                WindowStateWatchers(state)
                if (saved_placement != null)
                {
                    RestoreSavedWindowSize(state, saved_placement)
                }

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
                    load_own_chat_background()
                    App()
                    AppThemeRoot {
                        OpenFileDialog()
                    }
                    if (isAskingToClose)
                    {
                        CloseAppDialog(
                            onDismiss = {
                                isAskingToClose = false
                            },
                            onCloseApp = {
                                isOpen = false
                            }
                        )
                    }
                }
            }

            // ------------ video popout windows (incoming and own) ------------
            // ------------ video popout windows (incoming and own) ------------
            IncomingVideoPopoutWindow(appIcon)
            OwnVideoPopoutWindow(appIcon)
            // ------------ video popout windows (incoming and own) ------------
            // ------------ video popout windows (incoming and own) ------------
        }
        // ----------- main app screen -----------
        // ----------- main app screen -----------
        // ----------- main app screen -----------
    }
}

private fun onWindowFocused(focused: Boolean)
{
    globalstore.updateFocused(focused)
}

private fun onWindowMinimised(minimised: Boolean)
{
    globalstore.updateMinimized(minimised)
}

private fun onWindowResize(size: DpSize)
{
    global_prefs.put("main.window.size.width", size.width.value.toString())
    global_prefs.put("main.window.size.height", size.height.value.toString())
}

private fun onWindowRelocate(position: WindowPosition)
{
    global_prefs.put("main.window.position.x", position.x.value.toString())
    global_prefs.put("main.window.position.y", position.y.value.toString())
}

private fun load_app_fonts()
{
    var use_custom_font_with_color_emoji = true
    try
    {
        val tmp = global_prefs.getBoolean("main.use_custom_font_with_color_emoji", true)
        if (tmp == false)
        {
            use_custom_font_with_color_emoji = false
        }
    } catch (e: Exception)
    {
        IgnoredErrors.log("TrifaMain.kt:load_app_fonts", e)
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
    catch(e: Exception)
    {
        IgnoredErrors.log("TrifaMain.kt:load_app_fonts#2", e)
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
                    )
                }
                else
                {
                    DefaultFont = FontFamily(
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
}

/**
 * The window that shows the incoming video while "large incoming video"
 * is switched on in the call options.
 */
@Composable
private fun IncomingVideoPopoutWindow(appIcon: Painter)
{
    val current_callstate by avstatestorecallstate.stateFlow.collectAsState()
    if (current_callstate.video_in_popout)
    {
        VideoPopoutWindow(
            title = i18n("ui.incoming_video"),
            appIcon = appIcon,
            processor = VideoManager.incomingProcessor,
            onClose = { avstatestorecallstate.video_in_popout_update(false) }
        )
    }
}

/**
 * The window that shows our own video while "large own video" is
 * switched on in the call options.
 */
@Composable
private fun OwnVideoPopoutWindow(appIcon: Painter)
{
    val current_callstate by avstatestorecallstate.stateFlow.collectAsState()
    if (current_callstate.video_out_popout)
    {
        VideoPopoutWindow(
            title = i18n("ui.call.own_video"),
            appIcon = appIcon,
            processor = VideoManager.outgoingProcessor,
            onClose = { avstatestorecallstate.video_out_popout_update(false) }
        )
    }
}

/**
 * A window of its own that shows one video. The key for full screen
 * works in it. Closing the window calls [onClose]. [processor] is null
 * when there is no video, then the window is empty.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun VideoPopoutWindow(title: String, appIcon: Painter, processor: VideoStreamProcessor?, onClose: () -> Unit)
{
    val popout_window_state = rememberWindowState()
    val bounds_keeper = remember { WindowBoundsKeeper() }
    val background = AppTheme.colors.call.video_box_background
    Window(onCloseRequest = onClose,
        focusable = true,
        state = popout_window_state,
        onKeyEvent = { fullscreen_key_pressed(it, popout_window_state, bounds_keeper) },
        title = title,
        icon = appIcon) {
        Column(Modifier.randomDebugBorder().fillMaxSize()) {
            if (processor != null)
            {
                VideoBox(
                    processor = processor,
                    // HINT: the same color, but not transparent
                    backgroundColor = Color(background.red, background.green, background.blue),
                    modifier = Modifier.randomDebugBorder().fillMaxSize()
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun WindowStateWatchers(state: WindowState)
{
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
            // HINT: the fullscreen size is not saved, or the app would
            //       start that large the next time
            if (state.placement != WindowPlacement.Fullscreen)
            {
                onWindowResize(size)
            }
        }.launchIn(this)

        // 3. Log every single position change across all modes
        snapshotFlow { state.position }.filter { it.isSpecified }.onEach { position ->
            val modeStr = when(state.placement) {
                WindowPlacement.Fullscreen -> "FULLSCREEN"
                WindowPlacement.Maximized -> "MAXIMIZED"
                WindowPlacement.Floating -> "NORMAL WINDOW"
            }
            //DEBUG_WINDOW_SIZE_LOG//println("[LOG POS] Mode: $modeStr | Position: X=${position.x.value}, Y=${position.y.value}")
            if (state.placement != WindowPlacement.Fullscreen)
            {
                onWindowRelocate(position)
            }
        }.launchIn(this)
    }
}

/**
 * Remembers where a window was and how large it was before it went to
 * fullscreen, so that it can be put back exactly like that.
 */
private class WindowBoundsKeeper
{
    var size: DpSize? = null
    var position: WindowPosition? = null

    // true from leaving fullscreen until the window bounds were set for
    // the last time. In that time the window bounds are not to be trusted
    var restore_pending = false

    // when a fullscreen key was last pressed (in milliseconds)
    var last_key_ms = 0L
}

// HINT: on Linux (X11) the window manager needs some time to leave
//       fullscreen. After this time the window bounds are set once more
private const val FULLSCREEN_RESTORE_DELAY_MS = 400

// HINT: a fullscreen key only works if no fullscreen key was pressed in
//       this time before it. A held down F11 key sends many key presses,
//       so only the first one switches. Without the pause the window would
//       flicker and end up with a wrong size.
//       must be longer than FULLSCREEN_RESTORE_DELAY_MS
private const val FULLSCREEN_TOGGLE_PAUSE_MS = 700L
private const val NANOSECONDS_PER_MILLISECOND = 1000000L

private fun now_ms(): Long
{
    return System.nanoTime() / NANOSECONDS_PER_MILLISECOND
}

/**
 * Returns true if a fullscreen key was pressed a short time ago, then
 * this key press must be ignored. Every key press starts the pause again,
 * so a held down key is ignored until it is released.
 */
private fun fullscreen_toggle_too_soon(keeper: WindowBoundsKeeper): Boolean
{
    val now = now_ms()
    val last_key_ms = keeper.last_key_ms
    keeper.last_key_ms = now
    if ((last_key_ms != 0L) && ((now - last_key_ms) < FULLSCREEN_TOGGLE_PAUSE_MS))
    {
        return true
    }
    return false
}

private fun enter_fullscreen(window_state: WindowState, keeper: WindowBoundsKeeper)
{
    if (!keeper.restore_pending)
    {
        // only remember the bounds of a window that is really back in
        // its normal state
        keeper.size = window_state.size
        keeper.position = window_state.position
    }
    window_state.placement = WindowPlacement.Fullscreen
}

/**
 * Leaves fullscreen and puts the window back where it was before.
 * Without this the window gets a slightly different size every time
 * on Linux (X11).
 */
private fun leave_fullscreen(window_state: WindowState, keeper: WindowBoundsKeeper)
{
    window_state.placement = WindowPlacement.Floating
    keeper.restore_pending = true
    restore_window_bounds(window_state, keeper)
    val timer = javax.swing.Timer(FULLSCREEN_RESTORE_DELAY_MS) {
        restore_window_bounds(window_state, keeper)
        keeper.restore_pending = false
    }
    timer.isRepeats = false
    timer.start()
}

private fun restore_window_bounds(window_state: WindowState, keeper: WindowBoundsKeeper)
{
    if (window_state.placement != WindowPlacement.Floating)
    {
        // the user switched to fullscreen again in the meantime
        return
    }
    val size = keeper.size
    if (size != null)
    {
        window_state.size = size
    }
    val position = keeper.position
    if (position != null)
    {
        window_state.position = position
    }
}

/**
 * The keys that every window of the app handles: F11 switches fullscreen
 * on and off, Escape leaves fullscreen. Returns true if the key was used.
 */
private fun fullscreen_key_pressed(event: KeyEvent, window_state: WindowState, keeper: WindowBoundsKeeper): Boolean
{
    val no_modifier_key = !event.isMetaPressed && !event.isAltPressed && !event.isCtrlPressed && !event.isShiftPressed
    if ((!no_modifier_key) || (event.type != KeyEventType.KeyDown))
    {
        return false
    }
    val is_fullscreen = (window_state.placement == WindowPlacement.Fullscreen)
    if (event.key == Key.F11)
    {
        if (fullscreen_toggle_too_soon(keeper))
        {
            // the key is used up, but nothing happens
            return true
        }
        if (is_fullscreen)
        {
            leave_fullscreen(window_state, keeper)
        }
        else
        {
            enter_fullscreen(window_state, keeper)
        }
        return true
    }
    if ((event.key == Key.Escape) && is_fullscreen)
    {
        if (fullscreen_toggle_too_soon(keeper))
        {
            return true
        }
        leave_fullscreen(window_state, keeper)
        return true
    }
    return false
}

/**
 * Where the main window was and how large it was when the app was last closed.
 */
private class SavedWindowPlacement(val position: WindowPosition, val size: DpSize)

// HINT: after this time Java knows the borders of a window that was just opened
private const val WINDOW_OPEN_RESTORE_DELAY_MS = 400L

/**
 * Sets the saved size and position once more, a short time after the window
 * was opened.
 *
 * HINT: on Linux (X11) Java does not know at first how thick the borders
 *       of the window are. When it finds out, the window gets a slightly
 *       different size. That size would be saved, and the window would
 *       change a little more with every start of the app.
 */
@Composable
private fun RestoreSavedWindowSize(window_state: WindowState, saved_placement: SavedWindowPlacement)
{
    LaunchedEffect(Unit) {
        val keeper = WindowBoundsKeeper()
        keeper.size = saved_placement.size
        keeper.position = saved_placement.position
        delay(WINDOW_OPEN_RESTORE_DELAY_MS)
        restore_window_bounds(window_state, keeper)
    }
}

/**
 * Reads the saved window position and size from the preferences.
 * Returns null if nothing (or nothing usable) was saved.
 */
private fun saved_window_placement(): SavedWindowPlacement?
{
    try
    {
        val x_ = global_prefs.get("main.window.position.x", "").toFloat().dp
        val y_ = global_prefs.get("main.window.position.y", "").toFloat().dp
        val w_ = global_prefs.get("main.window.size.width", "").toFloat().dp
        val h_ = global_prefs.get("main.window.size.height", "").toFloat().dp
        println("init:onWindowReload " + x_ + " " + y_ + " " + w_ + " " + h_)
        return SavedWindowPlacement(WindowPosition(x = x_, y = y_), DpSize(w_, h_))
    }
    catch (_: Exception)
    {
        return null
    }
}

/**
 * The window of the first start: a welcome text, the field for the own
 * name and the i18n("ui.intro.start") button. [onStart] is called when the button
 * is pressed.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun IntroWindow(appIcon: Painter, self_name: String, onSelfNameChange: (String) -> Unit, onStart: () -> Unit)
{
    var isOpen by remember { mutableStateOf(true) }
    var isAskingToClose by remember { mutableStateOf(false) }

    if (isOpen)
    {
        Window(onCloseRequest = { isAskingToClose = true }, title = "TRIfA Material - Welcome", icon = appIcon) {
            @OptIn(ExperimentalComposeUiApi::class)
            window.exceptionHandler = WindowExceptionHandler { e -> println("Exception in Compose: $e") }
            AppThemeRoot {
                Column(Modifier.fillMaxSize()) {
                    AppButton(onClick = ui_test_clickable("intro_start") {
                        global_prefs.putBoolean("main.show_intro_screen", false)
                        isOpen = false
                        onStart()
                    }) {
                        AppText(i18n("ui.intro.start"))
                    }
                    AppText(
                        text = "\n    " + i18n("ui.intro.welcome") + " \n\n    " + i18n("ui.intro.subtitle"),
                        style = AppTheme.type.body_large.copy(
                            fontSize = AppTheme.text.title,
                        ),
                    )
                    AppText(
                        modifier = Modifier.padding(top = INTRO_NAME_LABEL_TOP_PADDING).align(Alignment.CenterHorizontally).width(AppTheme.sizes.form_field_width),
                        text = i18n("ui.intro.choose_name"),
                        style = AppTheme.type.body_large.copy(
                            fontSize = AppTheme.text.body_plus,
                        ),
                    )
                    AppTextField(enabled = true,
                        modifier = Modifier.padding(top = AppTheme.spacing.tiny_plus).align(Alignment.CenterHorizontally).width(AppTheme.sizes.form_field_width).border(width = AppTheme.sizes.border_thin, color = AppTheme.colors.base.outline_soft),
                        readOnly = false,
                        singleLine = true,
                        textStyle = TextStyle(fontSize = AppTheme.text.subtitle),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
                        value = self_name,
                        placeholder = { AppText("") },
                        onValueChange = onSelfNameChange)

                    if (isAskingToClose)
                    {
                        isOpen = false
                    }
                }
            }
        }
    }
}

private const val SHUTDOWN_POLL_DELAY_MS = 100L

/**
 * Stops Tox if it is running and waits until it has stopped. This blocks
 * the caller. Afterwards the app is marked as closing.
 */
private fun stop_tox_and_wait_for_shutdown()
{
    if (tox_running_state_wrapper == "running")
    {
        set_tox_running_state("stopping ...")
        TrifaToxService.stop_me = true
        runBlocking(Dispatchers.Default) {
            Log.i(TAG, "waiting to shutdown ...")
            while (tox_running_state_wrapper != "stopped")
            {
                delay(SHUTDOWN_POLL_DELAY_MS)
                Log.i(TAG, "waiting ...")
            }
        }
    }
    Log.i(TAG, "closing application")
    closing_application = true
}

/**
 * The "close TRIfA?" dialog. "Yes" stops Tox, waits for it, and then calls [onCloseApp].
 */
@Composable
private fun CloseAppDialog(onDismiss: () -> Unit, onCloseApp: () -> Unit)
{
    AppThemeRoot {
        ConfirmDialog(
            title = i18n("ui.close_trifa"),
            question = i18n("ui.close_question"),
            confirm_label = i18n("ui.yes"),
            destructive = false,
            onConfirm = {
                stop_tox_and_wait_for_shutdown()
                onCloseApp()
            },
            onDismiss = onDismiss
        ) {
            // HINT: nothing below the question
        }
    }
}
