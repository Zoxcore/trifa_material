@file:Suppress("SpellCheckingInspection", "ConvertToStringTemplate", "RemoveSingleExpressionStringTemplate", "LocalVariableName")

package com.zoffcc.applications.trifa.ui

import com.zoffcc.applications.trifa.DatabasePassword
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.components.AppIconButton
import com.zoffcc.applications.trifa.IgnoredErrors
import MessageRepository
import SelfActions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment.Companion.CenterStart
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Alignment.Companion.TopStart
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.ffmpegav.AVActivity
import com.zoffcc.applications.jninotifications.NTFYActivity
import com.zoffcc.applications.sorm.OrmaDatabase
import com.zoffcc.applications.sorm.OrmaDatabase.get_current_sqlite_version
import com.zoffcc.applications.trifa.HelperGeneric.get_java_os_name
import com.zoffcc.applications.trifa.HelperGeneric.get_java_os_version
import com.zoffcc.applications.trifa.HelperGeneric.get_trifa_build_str
import com.zoffcc.applications.trifa.MainActivity
import com.zoffcc.applications.trifa.MainActivity.Companion.getNativeLibGITHASH
import com.zoffcc.applications.trifa.MainActivity.Companion.getNativeLibTOXGITHASH
import com.zoffcc.applications.trifa.MainActivity.Companion.jnictoxcore_version
import com.zoffcc.applications.trifa.MainActivity.Companion.libavutil_version
import com.zoffcc.applications.trifa.MainActivity.Companion.libopus_version
import com.zoffcc.applications.trifa.MainActivity.Companion.libsodium_version
import com.zoffcc.applications.trifa.MainActivity.Companion.libvpx_version
import com.zoffcc.applications.trifa.MainActivity.Companion.x264_version
import com.zoffcc.applications.trifa.TRIFAGlobals.TRIFA_GITHUB_NEW_ISSUE_URL
import com.zoffcc.applications.trifa_material.trifa_material.BuildConfig
import globalstore
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import org.sqlite.SQLiteJDBCLoader
import java.net.URLEncoder

/*
 * The "about" screen: versions of the app and its libraries, counters,
 * and the button to report a bug.
 *
 *     AboutScreen         collects the entries and opens the bug report link
 *     about_entries()     makes the list of entries. No Compose in it
 *     bug_report_url()    makes the link for a new bug report
 *     AboutScreenLayout   only draws
 */

private val ABOUT_SCREEN_PADDING = 16.dp
private val ABOUT_HEADER_BOTTOM_PADDING = 16.dp
private val ABOUT_LOGO_HEIGHT = 48.dp
private val ABOUT_TITLE_START_PADDING = 16.dp
private val ABOUT_BUTTON_START_PADDING = 15.dp
private val ABOUT_BUTTON_WIDTH = 200.dp
private val ABOUT_CELL_PADDING = 8.dp
// HINT: how the width is shared between the label column and the value column
private const val ABOUT_LABEL_COLUMN_WEIGHT = 0.3f
private const val ABOUT_VALUE_COLUMN_WEIGHT = 0.7f

/**
 * One line of the about screen. With [showCopy] the line gets a button
 * that copies [value].
 */
data class AboutEntryData(
    val label: String,
    val value: String,
    val showCopy: Boolean = false,
)

@Composable
fun AboutScreen(
    onBackButton: () -> Unit,
) = Box {
    AboutScreen()

    AppIconButton(
        icon = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = i18n("ui.return_to_previous_screen"),
        onClick = onBackButton,
        modifier = Modifier.align(TopStart)
    )
}

@Composable
fun AboutScreen(modifier: Modifier = Modifier.padding(ABOUT_SCREEN_PADDING))
{
    var show_link_click by remember { mutableStateOf(false) }
    var link_str by remember { mutableStateOf("") }
    show_open_link_dialog(show_link_click, link_str) { show_link_click_, link_str_ ->
        show_link_click = show_link_click_
        link_str = link_str_
    }

    val global_store by globalstore.stateFlow.collectAsState()
    val clipboardManager = LocalClipboardManager.current
    AboutScreenLayout(
        entries = about_entries(orma_running = global_store.ormaRunning, tox_running = global_store.toxRunning),
        onReportBug = {
            try
            {
                link_str = bug_report_url()
                show_link_click = true
            }
            catch (e: Exception)
            {
                IgnoredErrors.log("AboutScreen.kt:AboutScreen", e)
            }
        },
        onCopy = { text ->
            clipboardManager.setText(AnnotatedString(text))
        },
        modifier = modifier
    )
}

/**
 * The text that [text_source] gives, made safe for a link. [fallback]
 * when that does not work.
 */
private fun url_encoded_or(text_source: () -> String, fallback: String): String
{
    try
    {
        return URLEncoder.encode(text_source(), "UTF-8")
    }
    catch (e: java.lang.Exception)
    {
        return fallback
    }
}

/**
 * The link that opens a new bug report on GitHub, with the app version,
 * the operating system and the build already filled in.
 */
fun bug_report_url(): String
{
    var url: String = TRIFA_GITHUB_NEW_ISSUE_URL
    url = "$url?labels=bug"
    url = "$url&title=Bug:%20"
    url = "$url&template=bug.yaml"
    url = url + "&trifa_material_version=" + url_encoded_or({ BuildConfig.APP_VERSION }, "unknown")
    url = url + "&os_detail=" + url_encoded_or({ get_java_os_name() + " " + get_java_os_version() }, "unknown")
    url = url + "&build=" + url_encoded_or({ get_trifa_build_str() }, "unknown")
    return url
}

// HINT: shown instead of a version that only the open database can tell
private const val ABOUT_DATABASE_NOT_OPEN_TEXT = "database not open"

/**
 * The lines of the about screen. The message and friend counters need the
 * database ([orma_running]), the group counter needs Tox ([tox_running]).
 */
fun about_entries(orma_running: Boolean, tox_running: Boolean): List<AboutEntryData>
{
    return buildList {
        add(AboutEntryData(i18n("about.trifa_material_version"), BuildConfig.APP_VERSION))
        add(AboutEntryData(i18n("about.git_commit_branch"), BuildConfig.GIT_BRANCH))
        add(AboutEntryData(i18n("about.git_commit_hash"), BuildConfig.GIT_COMMIT_HASH))
        add(AboutEntryData(i18n("about.git_commit_date"), BuildConfig.GIT_COMMIT_DATE))
        add(AboutEntryData(i18n("about.git_commit_msg"), BuildConfig.GIT_COMMIT_MSG))
        add(AboutEntryData(i18n("about.website"), "https://github.com/Zoxcore/trifa_material", true))
        if (orma_running)
        {
            val friend_message_count = MessageRepository.count_all_friend_messages()
            if (friend_message_count != null)
            {
                add(AboutEntryData(i18n("about.number_of_friend_messages"), friend_message_count.toString()))
            }
            val group_message_count = MessageRepository.count_all_group_messages()
            if (group_message_count != null)
            {
                add(AboutEntryData(i18n("about.number_of_group_messages"), group_message_count.toString()))
            }
            val friend_count = MessageRepository.count_friends()
            if (friend_count != null)
            {
                add(AboutEntryData(i18n("about.number_of_friends"), friend_count.toString()))
            }
        }

        try
        {
            if (tox_running)
            {
                add(AboutEntryData(i18n("about.number_of_groups"), SelfActions.number_of_groups().toString()))
            }
        } catch (e: Exception)
        {
            IgnoredErrors.log("AboutScreen.kt:GeneralInfo", e)
        }

        try
        {
            add(AboutEntryData(i18n("about.compose_version"), BuildConfig.COMPOSE_VERSION))
        } catch(e: Exception) {
            IgnoredErrors.log("AboutScreen.kt:GeneralInfo#2", e)
        }
        try
        {
            add(AboutEntryData(i18n("about.kotlin_compiler_used_version"), BuildConfig.KOTLIN_VERSION))
        } catch(e: Exception) {
            IgnoredErrors.log("AboutScreen.kt:GeneralInfo#3", e)
        }
        try
        {
            add(AboutEntryData(i18n("about.kotlin_runtime_version"), kotlin.KotlinVersion.CURRENT.toString()))
        } catch(e: Exception) {
            IgnoredErrors.log("AboutScreen.kt:GeneralInfo#4", e)
        }
        try
        {
            add(AboutEntryData(i18n("about.java_runtime_version"), Runtime.version().toString()))
        } catch(e: Exception) {
            IgnoredErrors.log("AboutScreen.kt:GeneralInfo#5", e)
        }

        add(AboutEntryData(i18n("about.toxcore_version"), SelfActions.toxcore_version()))
        add(AboutEntryData(i18n("about.toxcore_commit_hash"), "" + getNativeLibTOXGITHASH()))

        add(AboutEntryData(i18n("about.jnictoxcore_version"), "" + jnictoxcore_version()))
        add(AboutEntryData(i18n("about.jnictoxcore_commit_hash"), "" + getNativeLibGITHASH()))
        var libavutil_version = "???"
        var libopus_version = "???"
        var libvpx_version = "???"
        var x264_version = "???"
        var libsodium_version = "???"
        try
        {
            libavutil_version = libavutil_version()!!
            libopus_version = libopus_version()!!
            libvpx_version = libvpx_version()!!
            x264_version = x264_version()!!
            libsodium_version = libsodium_version()!!
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("AboutScreen.kt:GeneralInfo#6", e)
        }
        add(AboutEntryData(i18n("about.libavutil_version"), libavutil_version))
        add(AboutEntryData(i18n("about.libopus_version"), libopus_version))
        add(AboutEntryData(i18n("about.libvpx_version"), libvpx_version))
        add(AboutEntryData(i18n("about.x264_version"), x264_version))
        add(AboutEntryData(i18n("about.libsodium_version"), libsodium_version))
        var ffmpegav_libavutil_version = "???"
        var ffmpegav_version = "???"
        var ffmpegav_git_hash = "???"
        if (MainActivity.native_ffmpegav_lib_loaded_error == 0)
        {
            try
            {
                ffmpegav_libavutil_version = AVActivity.ffmpegav_libavutil_version()
                ffmpegav_version = AVActivity.ffmpegav_version()
                ffmpegav_git_hash = AVActivity.ffmpegav_GITHASH()
            } catch (e: Exception)
            {
                IgnoredErrors.log("AboutScreen.kt:GeneralInfo#7", e)
            }
        }
        else
        {
            ffmpegav_libavutil_version = "JNI lib not loaded"
            ffmpegav_version = "JNI lib not loaded"
            ffmpegav_git_hash = "JNI lib not loaded"
        }
        add(AboutEntryData(i18n("about.ffmpegav_libavutil_version"), ffmpegav_libavutil_version))
        add(AboutEntryData(i18n("about.ffmpegav_version"), ffmpegav_version))
        add(AboutEntryData(i18n("about.ffmpegav_commit_hash"), ffmpegav_git_hash))
        var jninotifications_version = "???"

        if (MainActivity.native_notification_lib_loaded_error == 0)
        {
            try
            {
                jninotifications_version = NTFYActivity.jninotifications_version()
            } catch (e: Exception)
            {
                IgnoredErrors.log("AboutScreen.kt:GeneralInfo#8", e)
            }
        }
        else
        {
            jninotifications_version = "JNI lib not loaded"
        }
        add(AboutEntryData(i18n("about.jninotifications_version"), jninotifications_version))
        // HINT: the two versions below are asked from the open database. Before
        //       the start button was pressed there is no open database, and
        //       asking anyway wrote an error with a stack trace into the log
        val database_is_open = DatabasePassword.is_database_open()
        var sqlite_version: String? = ABOUT_DATABASE_NOT_OPEN_TEXT
        if (database_is_open)
        {
            sqlite_version = get_current_sqlite_version() //SQLiteJDBCLoader.getVersion()))
        }
        add(AboutEntryData(i18n("about.sqlitejdbc"), sqlite_version ?: ""))

        var debug__cipher_version: String? = "unknown"
        if (database_is_open)
        {
            try
            {
                debug__cipher_version = OrmaDatabase.run_query_for_single_result("PRAGMA cipher_version")
            } catch (e: java.lang.Exception)
            {
                e.printStackTrace()
            }
        }
        if (!debug__cipher_version.isNullOrEmpty())
        {
            add(AboutEntryData(i18n("about.sqlcipher"), debug__cipher_version))
        }
    }

}

/**
 * Draws the about screen: logo and name, the "report a bug" button and
 * the table of [entries]. It only uses its parameters.
 */
@Composable
fun AboutScreenLayout(entries: List<AboutEntryData>,
                      onReportBug: () -> Unit,
                      onCopy: (String) -> Unit,
                      modifier: Modifier = Modifier)
{
    Column(modifier) {
        Row(
            modifier = Modifier.padding(bottom = ABOUT_HEADER_BOTTOM_PADDING).fillMaxWidth(),
            verticalAlignment = CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            TrifaLogo(modifier = Modifier.height(ABOUT_LOGO_HEIGHT))
            AppText(
                "TRIfA Material",
                style = AppTheme.type.page_title,
                modifier = Modifier.padding(start = ABOUT_TITLE_START_PADDING),
                maxLines = 1,
            )
        }

        Row(Modifier.wrapContentHeight().padding(start = ABOUT_BUTTON_START_PADDING)) {
            AppButton(modifier = Modifier.width(ABOUT_BUTTON_WIDTH),
                enabled = true,
                onClick = onReportBug)
            {
                AppText(i18n("ui.about.report_bug"))
            }
        }

        VerticallyScrollableArea { scrollState ->
            LazyColumn(
                modifier = Modifier.semantics {
                    contentDescription = i18n("ui.about.list_general")
                },
                state = scrollState
            ) {
                item {
                    HorizontalDivider()
                }
                items(entries) {
                    AboutEntry(it, onCopy)
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun AboutEntry(entry: AboutEntryData, onCopy: (String) -> Unit)
{
    Row(
        Modifier
            .fillMaxWidth()
            // this is required for Divider between Boxes to have appropriate size
            .height(IntrinsicSize.Min)
            .semantics(mergeDescendants = true) {
                // manual text setting can be removed if Compose issue resolved
                // https://github.com/JetBrains/compose-jb/issues/2111
                text = buildAnnotatedString { append("${entry.label}: ${entry.value}") }
            }
    ) {
        Box(modifier = Modifier.weight(ABOUT_LABEL_COLUMN_WEIGHT).fillMaxHeight()) {
            AppText(
                text = entry.label,
                modifier = Modifier.fillMaxWidth().padding(ABOUT_CELL_PADDING).align(CenterStart)
            )
        }
        VerticalDivider()
        Box(modifier = Modifier.weight(ABOUT_VALUE_COLUMN_WEIGHT).fillMaxHeight()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = CenterVertically
            ) {
                SelectionContainer {
                    AppText(
                        text = entry.value,
                        modifier = Modifier.padding(ABOUT_CELL_PADDING)
                    )
                }
                if (entry.showCopy)
                {
                    AppIconButton(
                        icon = Icons.Filled.ContentCopy,
                        contentDescription = i18n("ui.copy"),
                        onClick = { onCopy(entry.value) }
                    )
                }
            }
        }
    }
}
