/*
 * Briar Desktop
 * Copyright (C) 2021-2022 The Briar Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
@file:Suppress("LocalVariableName", "ConvertToStringTemplate")

package com.zoffcc.applications.trifa.settings

import com.zoffcc.applications.trifa.MainActivity.Companion.tox_self_get_capabilities
import com.zoffcc.applications.trifa.ToxVars.TOX_CAPABILITY_DECODE
import com.zoffcc.applications.trifa.ToxVars.TOX_CAPABILITY_DECODE_TO_STRING
import androidx.compose.foundation.layout.BoxWithConstraints
import com.zoffcc.applications.trifa.utils.APP_LANGUAGES
import com.zoffcc.applications.trifa.utils.choose_language
import com.zoffcc.applications.trifa.utils.chosen_language
import com.zoffcc.applications.trifa.design.AppLook
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.ALL_LOOKS
import com.zoffcc.applications.trifa.design.chosen_look
import com.zoffcc.applications.trifa.design.choose_look
import com.zoffcc.applications.trifa.design.components.AppDropdownSelector
import com.zoffcc.applications.trifa.design.components.AppSlider
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.IgnoredErrors
import SelfActions
import SnackBarToast
import UIScaleItem
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import avstatestorecallstate
import com.zoffcc.applications.trifa.DatabasePassword
import com.zoffcc.applications.trifa.HelperFriend.get_g_opts
import com.zoffcc.applications.trifa.HelperFriend.set_g_opts
import com.zoffcc.applications.trifa.HelperGeneric.long_to_hex
import com.zoffcc.applications.trifa.HelperNotification
import com.zoffcc.applications.trifa.HelperOSFile.show_containing_dir_in_explorer
import com.zoffcc.applications.trifa.HelperRelay.add_or_update_own_relay
import com.zoffcc.applications.trifa.HelperRelay.get_own_relay_pubkey
import com.zoffcc.applications.trifa.HelperRelay.remove_own_relay_in_db
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.MainActivity
import com.zoffcc.applications.trifa.MainActivity.Companion.DB_PREF__notifications_active
import com.zoffcc.applications.trifa.MainActivity.Companion.DB_PREF__open_files_directly
import com.zoffcc.applications.trifa.MainActivity.Companion.DB_PREF__send_push_notifications
import com.zoffcc.applications.trifa.MainActivity.Companion.DB_PREF__use_other_toxproxies
import com.zoffcc.applications.trifa.MainActivity.Companion.HALT_TOX_THREAD
import com.zoffcc.applications.trifa.MainActivity.Companion.password_hash
import com.zoffcc.applications.trifa.MainActivity.Companion.update_toxid_while_running
import com.zoffcc.applications.trifa.TAG
import global_prefs
import globalstore
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import com.zoffcc.applications.trifa.utils.FilePicker.saveFileUsingDialog
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import savepathstore
import update_bootstrap_nodes_from_internet
import java.io.File
import kotlin.random.Random
import kotlin.random.nextUInt
import ui_density_range
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18nF
import clean_tox_id
import is_valid_tox_id
import is_persistent_peerlist_on
import set_persistent_peerlist

// HINT: sizes that only this file uses
private val WARNING_SCENARIO_STRIPE_WIDTH = 4.dp
// HINT: on a normal screen (0.5 to 3) one step is 0.1
private const val UI_DENSITY_SLIDER_STEPS = 24

/*
 * The settings screen. Each section is its own function: general settings,
 * Tox settings, database, own name and nospam, own relay, passwords.
 */

// HINT: a window at least this wide shows the groups of settings in two
//       columns, a smaller window shows them one below the other
private val SETTINGS_TWO_COLUMNS_MIN_WIDTH = 1100.dp

@Composable
fun SettingDetails()
{
    SettingDetail(i18n("ui.settings_headline")) {
        val global_store by globalstore.stateFlow.collectAsState()
        if (global_store.toxRunning)
        {
            SettingsGroup(i18n("ui.setting.group_profile")) {
                set_own_name()
                set_own_nospam()
                own_capabilities()
                if (global_store.ormaRunning)
                {
                    own_relay_settings()
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= SETTINGS_TWO_COLUMNS_MIN_WIDTH)
            {
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        general_settings_group()
                        tools_settings_group()
                    }
                    Column(Modifier.weight(1f)) {
                        network_settings_group()
                        database_settings_group(global_store.ormaRunning)
                        security_settings_group(global_store.toxRunning && global_store.ormaRunning)
                    }
                }
            }
            else
            {
                Column(Modifier.fillMaxWidth()) {
                    general_settings_group()
                    network_settings_group()
                    database_settings_group(global_store.ormaRunning)
                    tools_settings_group()
                    security_settings_group(global_store.toxRunning && global_store.ormaRunning)
                }
            }
        }
        //
        // --------------------------------------
        // HINT: change locale at runtime:
        //
        // Locale.setDefault(Locale.GERMAN)
        // ResourceBundle.clearCache()
        // --------------------------------------
    }
}

/** What this app can do, as our friends see it. The settings of a friend show the same for the friend. */
@Composable
private fun own_capabilities()
{
    val capabilities = remember { TOX_CAPABILITY_DECODE_TO_STRING(TOX_CAPABILITY_DECODE(tox_self_get_capabilities())) }
    // HINT: the names in this text have spaces between them
    SettingsTagsBox(label = "Capabilities", tags = capabilities.split(" ").filter { it.isNotEmpty() })
}

@Composable
private fun general_settings_group()
{
    SettingsGroup(i18n("ui.setting.group_general")) {
        general_settings()
    }
}

@Composable
private fun network_settings_group()
{
    SettingsGroup(i18n("ui.setting.group_network")) {
        tox_settings()
        ngc_middleware_settings()
    }
}

@Composable
private fun database_settings_group(database_is_running: Boolean)
{
    if (database_is_running && DatabasePassword.is_database_open())
    {
        SettingsGroup(i18n("ui.setting.group_notifications")) {
            database_settings()
        }
    }
}

@Composable
private fun tools_settings_group()
{
    SettingsGroup(i18n("ui.setting.group_tools")) {
        button_settings()
    }
}

@Composable
private fun security_settings_group(can_change_password: Boolean)
{
    if (can_change_password)
    {
        SettingsGroup(i18n("ui.setting.group_security")) {
            change_tox_and_db_pass()
        }
    }
}

@Composable
private fun ngc_middleware_settings()
{
    var persistent_peerlist by remember { mutableStateOf(is_persistent_peerlist_on()) }

    var showWarningDialog by remember { mutableStateOf(false) }

    SwitchSettingRow(
        label = i18n("ui.setting.peerlist_label"),
        description = i18n("ui.setting.peerlist_description"),
        checked = persistent_peerlist,
        onCheckedChange = { isChecked ->
            if (isChecked)
            {
                // HINT: switching it on needs a yes in the warning dialog first
                showWarningDialog = true
            }
            else
            {
                set_persistent_peerlist(false)
                persistent_peerlist = false
            }
        }
    )

    if (showWarningDialog) {
        PersistentPeerlistWarningDialog(
            onDismiss = { showWarningDialog = false },
            onConfirm = {
                set_persistent_peerlist(true)
                persistent_peerlist = true
                showWarningDialog = false
            }
        )
    }
}

@Composable
fun PersistentPeerlistWarningDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = AppTheme.shapes.dialog,
        containerColor = AppTheme.colors.base.dialog_background,
        tonalElevation = 0.dp,
        title = { AppText(i18n("ui.setting.peerlist_title")) },
        text = {
            val scrollState = rememberScrollState()

            // Box allows us to overlay the Scrollbar on the right edge
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .verticalScroll(scrollState)
                        .padding(end = AppTheme.spacing.medium) // Prevents text from hiding under the scrollbar
                ) {
                    AppText(
                        text = "⚠️  " + i18n("ui.setting.peerlist_privacy_warning"),
                        style = AppTheme.type.section_title,
                        color = AppTheme.colors.base.danger_dark,
                        modifier = Modifier.padding(bottom = AppTheme.spacing.medium)
                    )
                    AppText(
                        text = i18n("ui.setting.peerlist_intro"),
                        style = AppTheme.type.body_large,
                        modifier = Modifier.padding(bottom = AppTheme.spacing.large)
                    )

                    PeerlistWarningScenarios()

                    AppText(
                        text = i18n("ui.setting.peerlist_question"),
                        style = AppTheme.type.body_large.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(top = AppTheme.spacing.large_plus, bottom = AppTheme.spacing.small)
                    )
                }

                // The visible Desktop Scrollbar
                VerticalScrollbar(
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                    adapter = rememberScrollbarAdapter(scrollState)
                )
            }
        },
        confirmButton = {
            AppButton(onClick = onConfirm) {
                AppText(i18n("ui.setting.peerlist_enable"))
            }
        },
        dismissButton = {
            AppButton(onClick = onDismiss) {
                AppText(i18n("ui.cancel"))
            }
        }
    )
}

/**
 * What the persistent peer list means for different kinds of users. Also
 * used by the dialog in PeerlistQuestionDialog.kt
 */
@Composable
fun PeerlistWarningScenarios()
{
    WarningScenarioItem(
        color = AppTheme.colors.base.ok,
        title = i18n("ui.setting.peerlist_case1_title"),
        likelihood = i18n("ui.setting.peerlist_case1_likelihood"),
        effect = i18n("ui.setting.peerlist_case1_effect")
    )
    WarningScenarioItem(
        color = AppTheme.colors.base.danger,
        title = i18n("ui.setting.peerlist_case2_title"),
        likelihood = i18n("ui.setting.peerlist_case2_likelihood"),
        effect = i18n("ui.setting.peerlist_case2_effect")
    )
    WarningScenarioItem(
        color = AppTheme.colors.base.neutral,
        title = i18n("ui.setting.peerlist_case3_title"),
        likelihood = i18n("ui.setting.peerlist_case3_likelihood"),
        effect = i18n("ui.setting.peerlist_case3_effect")
    )
}

@Composable
fun WarningScenarioItem(color: Color, title: String, likelihood: String, effect: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = AppTheme.spacing.medium_plus)
            .height(IntrinsicSize.Min) // Allows the color stripe to stretch to the full height of the text
    ) {
        // Severity color stripe
        Box(
            modifier = Modifier
                .width(WARNING_SCENARIO_STRIPE_WIDTH)
                .fillMaxHeight()
                .background(color)
        )
        Spacer(modifier = Modifier.width(AppTheme.spacing.medium))

        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = title,
                style = AppTheme.type.body_large.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(AppTheme.spacing.extra_small))
            AppText(
                text = i18n("ui.setting.peerlist_likelihood") + " " + likelihood,
                style = AppTheme.type.body.copy(fontWeight = FontWeight.Bold),
                color = color
            )
            Spacer(modifier = Modifier.height(AppTheme.spacing.small_minus))
            AppText(
                text = effect,
                style = AppTheme.type.body,
                // 0.75f alpha ensures it acts as secondary text, readable in both light and dark modes
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
            )
        }
    }
}

// HINT: GlobalScope is wanted here, this must go on when the user leaves the screen
@OptIn(DelicateCoroutinesApi::class)
@Composable
private fun button_settings()
{
    val savepathdata by savepathstore.stateFlow.collectAsState()
    if (!savepathdata.savePathEnabled)
    {
        SettingsButton(text = i18n("ui.setting.open_data"), onClick = {
            show_containing_dir_in_explorer(MainActivity.PREF__tox_savefile_dir + File.separator + ".")
        })

        SettingsButton(text = i18n("ui.setting.export_tox_save"), onClick = {
            saveFileUsingDialog(onCloseRequest = { dir, file ->
                if (dir != null && file != null)
                {
                    val exportPath = dir + File.separator + file
                    GlobalScope.launch {
                        try
                        {
                            MainActivity.export_savedata_file_unsecure(password_hash, exportPath)
                            SnackBarToast(i18n("ui.setting.export_ok"))
                        }
                        catch (e: Exception)
                        {
                            SnackBarToast(i18n("ui.setting.export_error") + " ${e.message}")
                        }
                    }
                }
            })
        })
    }

    SettingsButton(text = i18n("ui.setting.test_notification"), onClick = {
        GlobalScope.launch {
            HelperNotification.displayNotification_with_force_option("test notification öäüß{}?°^!_;:,.-_|<>'1234567890", true)
            SnackBarToast(i18n("ui.setting.notification_triggered"))
        }
    })

    if (!savepathdata.savePathEnabled)
    {
        var loading_nodes by remember { mutableStateOf(false) }
        SettingsButton(text = i18n("ui.setting.update_bootstrap"), enabled = !loading_nodes, onClick = {
            GlobalScope.launch {
                loading_nodes = true
                var result_text = i18n("ui.setting.nodes_updated")
                try
                {
                    update_bootstrap_nodes_from_internet()
                }
                catch (e: Exception)
                {
                    IgnoredErrors.log("SettingDetails.kt:button_settings", e)
                    result_text = i18n("ui.setting.nodes_failed")
                }
                loading_nodes = false
                SnackBarToast(result_text)
            }
        })
    }
}

@Composable
private fun database_settings()
{
    if (DatabasePassword.is_database_open())
    {
        DbSwitchSetting(label = i18n("ui.setting.open_files"),
            option_key = "DB_PREF__open_files_directly", default_value = MainActivity.OPEN_FILES_DIRECTLY_DEFAULT,
            onChanged = { DB_PREF__open_files_directly = it })

        DbSwitchSetting(label = i18n("ui.setting.enable_notifications"),
            option_key = "DB_PREF__notifications_active", default_value = true,
            onChanged = { DB_PREF__notifications_active = it })

        DbSwitchSetting(label = i18n("ui.setting.push_notifications"),
            option_key = "DB_PREF__send_push_notifications", default_value = false,
            onChanged = { DB_PREF__send_push_notifications = it })

        DbSwitchSetting(label = i18n("ui.setting.toxproxies"),
            option_key = "DB_PREF__use_other_toxproxies", default_value = false,
            onChanged = { DB_PREF__use_other_toxproxies = it })
    }
}

@Composable
private fun general_settings()
{
    // HINT: the custom font has color emoji AND normal text
    PrefSwitchSetting(label = i18n("ui.setting.custom_font"),
        pref_key = "main.use_custom_font_with_color_emoji", default_value = true)

    PrefSwitchSetting(label = i18n("ui.setting.av_status_info"),
        pref_key = "main.display_status_info_for_av_calls", default_value = false,
        onChanged = { avstatestorecallstate.display_av_stats(it) })

    // ---- look (theme) ----
    var look_index by remember { mutableStateOf(ALL_LOOKS.indexOf(chosen_look())) }
    DetailItem(label = i18n("ui.setting.look"),
        description = i18n("ui.setting.look"), label_may_wrap = true) {
        AppDropdownSelector(
            options = ALL_LOOKS.map { look_display_name(it) },
            selected_index = look_index,
            onSelect = {
                look_index = it
                choose_look(ALL_LOOKS[it])
            }
        )
    }
    // ---- look (theme) ----

    ChatBackgroundSetting()

    // ---- language ----
    // HINT: the first entry of the list is "follow the operating system"
    val chosen = chosen_language()
    var language_index by remember { mutableStateOf(APP_LANGUAGES.indexOf(chosen) + 1) }
    DetailItem(label = i18n("ui.setting.language"),
        description = i18n("ui.setting.language"), label_may_wrap = true) {
        AppDropdownSelector(
            options = listOf(i18n("ui.setting.language_system")) + APP_LANGUAGES.map { it.own_name },
            selected_index = language_index,
            onSelect = {
                language_index = it
                if (it == 0)
                {
                    choose_language(null)
                }
                else
                {
                    choose_language(APP_LANGUAGES[it - 1])
                }
            }
        )
    }
    // ---- language ----

    PrefSwitchSetting(label = i18n("ui.setting.auto_connect_tox_with_default_profile"),
        pref_key = "main.auto_connect_tox_with_default_profile", default_value = false)

    // ---- set global density to scale the whole UI ----
    var ui_density by remember { mutableStateOf(globalstore.getUiDensity()) }
    DetailItem(label = i18n("ui.ui_density"),
        description = i18n("ui.ui_density")) {
        UIScaleItem(
            label = "" + "%06.2f".format(ui_density),
            description = i18n("ui.drag_slider_to_change")) {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.tiny),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.FormatSize, null, Modifier.scale(0.7f))
                AppSlider(value = ui_density, onValueChange = {
                    ui_density = it
                }, onValueChangeFinished = {
                    globalstore.updateUiDensity(ui_density)
                    Log.i(TAG, "updateUiDensity:ui_density:1: $ui_density")
                }, valueRange = ui_density_range(globalstore.state.default_density), steps = UI_DENSITY_SLIDER_STEPS)
                Icon(Icons.Default.FormatSize, null)
            }
        }
    }

    // ---- set global density to scale the whole UI ----

}

/**
 * The name of a look in the language of the user (key "ui.look." + the
 * name of the look). A look without a translation shows its own name.
 */
private fun look_display_name(look: AppLook): String
{
    val key = "ui.look." + look.name
    val translated = i18n(key)
    if (translated == key)
    {
        return look.display_name
    }
    return translated
}

/**
 * Tox reads the network settings only when it starts. Returns true if one
 * of them was changed since then, so what Tox does now is something else
 * than what the switches show.
 */
private fun network_settings_need_tox_restart(): Boolean
{
    val tor_proxy = read_boolean_pref("tox.settings.tor_proxy", false)
    val ipv6 = read_boolean_pref("tox.settings.ipv6", true)
    // HINT: with the Tor proxy Tox never uses UDP and LAN discovery
    val udp = read_boolean_pref("tox.settings.udp", true) && !tor_proxy
    val lan_discovery = read_boolean_pref("tox.settings.local_lan_discovery", true) && !tor_proxy
    return (udp != (MainActivity.PREF__udp_enabled == 1))
            || (lan_discovery != (MainActivity.PREF__local_discovery_enabled == 1))
            || (ipv6 != (MainActivity.PREF__ipv6_enabled == 1))
            || (tor_proxy != (MainActivity.PREF__orbot_enabled_to_int == 1))
}

@Composable
private fun tox_settings()
{
    val global_store by globalstore.stateFlow.collectAsState()
    // HINT: looks again when Tox was stopped or started
    var needs_tox_restart by remember(global_store.toxRunning) { mutableStateOf(network_settings_need_tox_restart()) }
    val on_switch_changed: (Boolean) -> Unit = {
        needs_tox_restart = network_settings_need_tox_restart()
    }

    PrefSwitchSetting(label = i18n("ui.setting.udp_mode"),
        pref_key = "tox.settings.udp", default_value = true,
        text_on = i18n("ui.setting.udp_enabled"), text_off = i18n("ui.setting.udp_disabled"),
        onChanged = on_switch_changed)

    PrefSwitchSetting(label = i18n("ui.setting.lan_discovery"),
        pref_key = "tox.settings.local_lan_discovery", default_value = true,
        text_on = i18n("ui.setting.lan_enabled"), text_off = i18n("ui.setting.lan_disabled"),
        onChanged = on_switch_changed)

    PrefSwitchSetting(label = i18n("ui.setting.ipv6"),
        pref_key = "tox.settings.ipv6", default_value = true,
        text_on = i18n("ui.setting.ipv6_enabled"), text_off = i18n("ui.setting.ipv6_disabled"),
        onChanged = on_switch_changed)

    PrefSwitchSetting(label = i18n("ui.setting.tor_proxy"),
        pref_key = "tox.settings.tor_proxy", default_value = false,
        onChanged = on_switch_changed)

    if (global_store.toxRunning && needs_tox_restart)
    {
        SettingsErrorText(i18nF("ui.setting.needs_tox_restart",
            i18n("ui.start_button.stop"), i18n("ui.start_button.start")))
    }
}

/**
 * Reads a yes/no setting from the settings file. Never throws: when the
 * setting can not be read the result is [default_value].
 */
private fun read_boolean_pref(pref_key: String, default_value: Boolean): Boolean
{
    try
    {
        return global_prefs.getBoolean(pref_key, default_value)
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("SettingDetails.kt:read_boolean_pref", e)
    }
    return default_value
}

/**
 * A switch for a yes/no setting that is kept in the settings file under
 * [pref_key]. [onChanged] is called after the new value was saved.
 * [text_on] and [text_off] are read by screen readers.
 */
@Composable
private fun PrefSwitchSetting(label: String,
                              pref_key: String,
                              default_value: Boolean,
                              text_on: String = i18n("ui.setting.enabled"),
                              text_off: String = i18n("ui.setting.disabled"),
                              onChanged: (Boolean) -> Unit = {})
{
    var checked by remember { mutableStateOf(read_boolean_pref(pref_key, default_value)) }
    var description = text_off
    if (checked)
    {
        description = text_on
    }
    SwitchSettingRow(label = label, description = description, checked = checked, onCheckedChange = {
        global_prefs.putBoolean(pref_key, it)
        checked = it
        onChanged(it)
    })
}

/**
 * Reads a yes/no option from the database ("true" or "false" as text).
 * Never throws: when there is no such option the result is [default_value].
 */
private fun read_boolean_db_option(option_key: String, default_value: Boolean): Boolean
{
    try
    {
        val value = get_g_opts(option_key)
        if (value != null)
        {
            if (value.equals("true"))
            {
                return true
            }
            if (value.equals("false"))
            {
                return false
            }
        }
    }
    catch (e: java.lang.Exception)
    {
        e.printStackTrace()
    }
    return default_value
}

/**
 * A switch for a yes/no option that is kept in the database under
 * [option_key]. [onChanged] is called after the new value was saved.
 */
@Composable
private fun DbSwitchSetting(label: String,
                            option_key: String,
                            default_value: Boolean,
                            onChanged: (Boolean) -> Unit)
{
    var checked by remember { mutableStateOf(read_boolean_db_option(option_key, default_value)) }
    var description = i18n("ui.setting.disabled")
    if (checked)
    {
        description = i18n("ui.setting.enabled")
    }
    SwitchSettingRow(label = label, description = description, checked = checked, onCheckedChange = {
        set_g_opts(option_key, it.toString().lowercase())
        println(option_key + "=" + it.toString().lowercase())
        checked = it
        onChanged(it)
    })
}

@Composable
private fun set_own_name()
{
    // ---- change own name for one-on-one chats ----
    val tox_self_name = SelfActions.own_name()
    var tox_own_name by remember { mutableStateOf(tox_self_name) }

    SettingsTextFieldRow(value = tox_own_name, label = i18n("ui.setting.label_name"), onValueChange = { tox_own_name = it }) {
        SettingsRowButton(text = i18n("ui.setting.update_name"), onClick = {
            if (SelfActions.set_own_name(tox_own_name))
            {
                SnackBarToast(i18n("ui.setting.changed_name"))
            }
            else
            {
                SnackBarToast(i18n("ui.setting.error_while_trying"))
            }
        })
    }
}

// HINT: a Tox nospam value is 8 hex characters
private const val TOX_NOSPAM_HEX_LENGTH = 8
private val TOX_NOSPAM_HEX_PATTERN = "[A-F0-9]*".toRegex()

private fun is_valid_nospam_text(text: String): Boolean
{
    return (text.length == TOX_NOSPAM_HEX_LENGTH) && text.uppercase().matches(TOX_NOSPAM_HEX_PATTERN)
}

@Composable
private fun set_own_nospam()
{
    // ---- change own nospam value ----
    var tox_self_nospam = ""
    val tmp_nospam_long = SelfActions.nospam()
    if (tmp_nospam_long != null)
    {
        tox_self_nospam = long_to_hex(tmp_nospam_long)
    }
    var errorMessage by remember { mutableStateOf("") }
    var tox_own_nospam by remember { mutableStateOf(tox_self_nospam) }

    Column {
        SettingsTextFieldRow(
            value = tox_own_nospam,
            label = i18n("ui.setting.label_nospam"),
            is_error = errorMessage.isNotEmpty(),
            placeholder = i18n("ui.setting.nospam_invalid"),
            onValueChange = {
                tox_own_nospam = it.uppercase()
                errorMessage = ""
                if (!is_valid_nospam_text(it))
                {
                    errorMessage = i18n("ui.setting.nospam_invalid")
                }
            }) {
            SettingsRowButton(text = i18n("ui.setting.update_tox_nospam"), onClick = {
                try
                {
                    if (is_valid_nospam_text(tox_own_nospam))
                    {
                        val new_value = tox_own_nospam.toLong(radix = 16)
                        SelfActions.set_nospam(new_value)
                        update_toxid_while_running()
                        SnackBarToast(i18n("ui.setting.new_nospam_set"))
                    }
                }
                catch (e: Exception)
                {
                    IgnoredErrors.log("SettingDetails.kt:set_own_nospam", e)
                }
            })
            SettingsRowButton(text = i18n("ui.setting.update_random_nospam"), onClick = {
                try
                {
                    val rnd_value = Random.nextUInt()
                    tox_own_nospam = long_to_hex(rnd_value.toLong()).uppercase()
                    SelfActions.set_nospam(rnd_value.toLong())
                    update_toxid_while_running()
                    SnackBarToast(i18n("ui.setting.new_nospam_set"))
                }
                catch (e: Exception)
                {
                    IgnoredErrors.log("SettingDetails.kt:set_own_nospam#2", e)
                }
            })
        }
        SettingsErrorText(errorMessage)
    }
}

@Composable
private fun change_tox_and_db_pass()
{
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    SettingsButton(text = i18n("ui.setting.change_tox_and_db_pass"), onClick = { showChangePasswordDialog = true })

    if (showChangePasswordDialog)
    {
        ChangePasswordDialog(onDismiss = {
            HALT_TOX_THREAD = false
            showChangePasswordDialog = false
        })
    }
}

@Composable
private fun own_relay_settings()
{
    var own_relay_toxid by remember { mutableStateOf(get_own_relay_pubkey() ?: "") }

    SettingsTextFieldRow(value = own_relay_toxid, label = i18n("ui.setting.label_relay"), onValueChange = { own_relay_toxid = it }) {
        SettingsRowButton(text = i18n("ui.setting.add_toxproxy"), onClick = {
            // HINT: the functions of HelperRelay show a toast when they did something
            val toxid = clean_tox_id(own_relay_toxid)
            if (toxid.isEmpty())
            {
                remove_own_relay_in_db()
            }
            else if (is_valid_tox_id(toxid))
            {
                add_or_update_own_relay(toxid)
            }
            else
            {
                SnackBarToast(i18n("ui.addfriend.error_invalid"))
            }
        })
    }
}
