@file:Suppress("LocalVariableName")

package com.zoffcc.applications.trifa

import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppTextField
import GroupActions
import MessageRepository
import com.zoffcc.applications.trifa.settings.SettingDetail
import SnackBarToast
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.zoffcc.applications.trifa.HelperGeneric.get_self_group_role
import com.zoffcc.applications.trifa.HelperGeneric.is_self_group_role_founder
import com.zoffcc.applications.trifa.HelperGroup.dump_saved_offline_peers_to_log
import com.zoffcc.applications.trifa.settings.DetailItem
import com.zoffcc.applications.trifa.settings.InfoSettingRow
import com.zoffcc.applications.trifa.settings.SETTINGS_ITEM_GAP
import com.zoffcc.applications.trifa.settings.SettingsButton
import com.zoffcc.applications.trifa.settings.SettingsRowButton
import com.zoffcc.applications.trifa.settings.SettingsTextFieldRow
import com.zoffcc.applications.trifa.settings.SwitchSettingRow
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

/*
 * The settings page of one group.
 *
 *     GroupSettingDetails         reads and changes the settings of the group
 *     GroupVoiceStateSelector     only draws the "who may write" selector
 *
 * The other parts of the page come from settings/SettingParts.kt
 */

private val GROUP_VOICE_STATE_OPTIONS = listOf("All", "Moderator", "Founder")

/**
 * The Tox value for one of the texts in GROUP_VOICE_STATE_OPTIONS.
 */
private fun group_voice_state_value(option: String): Int
{
    if (option == "Founder")
    {
        return ToxVars.Tox_Group_Voice_State.TOX_GROUP_VOICE_STATE_FOUNDER.value
    }
    if (option == "Moderator")
    {
        return ToxVars.Tox_Group_Voice_State.TOX_GROUP_VOICE_STATE_MODERATOR.value
    }
    return ToxVars.Tox_Group_Voice_State.TOX_GROUP_VOICE_STATE_ALL.value
}

/**
 * True when we are the founder of the group. Never throws.
 */
private fun is_self_founder_of_group(group_id: String?): Boolean
{
    try
    {
        return is_self_group_role_founder(get_self_group_role(group_id!!.lowercase()))
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("GroupSettingDetails.kt:is_self_founder_of_group", e)
    }
    return false
}

@Composable
fun GroupSettingDetails(selectedGroupId: String?)
{
    SettingDetail(i18n("ui.group_settings_headline")) {
        val self_name_in_group = GroupActions.own_name(selectedGroupId)
        var tox_own_name_in_group by remember { mutableStateOf(self_name_in_group) }

        if (!selectedGroupId.isNullOrEmpty())
        {
            InfoSettingRow(selectable_text = true,
                label = "Group ID: " + selectedGroupId.lowercase(), description = "ID of this group")
            Spacer(modifier = Modifier.height(SETTINGS_ITEM_GAP))
        }

        // ---- notifications of this group ----
        var group_notification_silent by remember { mutableStateOf(MessageRepository.is_group_notification_silent(selectedGroupId)) }
        var silent_description = i18n("disabled")
        if (group_notification_silent)
        {
            silent_description = i18n("enabled")
        }
        SwitchSettingRow(label = i18n("ui.group_settings.notification_silent"),
            description = silent_description,
            checked = group_notification_silent,
            onCheckedChange = {
                group_notification_silent = it
                MessageRepository.set_group_notification_silent(selectedGroupId, group_notification_silent)
            })

        // ---- who may write in this group ----
        var group_voice_state = ToxVars.Tox_Group_Voice_State.TOX_GROUP_VOICE_STATE_ALL.value
        val group_voice_state_tmp = GroupActions.voice_state(selectedGroupId)
        if (group_voice_state_tmp != null)
        {
            group_voice_state = group_voice_state_tmp
        }
        var selected_voice_state by remember {
            mutableStateOf(GROUP_VOICE_STATE_OPTIONS[group_voice_state.coerceIn(0, GROUP_VOICE_STATE_OPTIONS.size - 1)])
        }
        DetailItem(
            label = i18n("ui.group_settings.voice_state"),
            description = selected_voice_state
        ) {
            GroupVoiceStateSelector(
                options = GROUP_VOICE_STATE_OPTIONS,
                selected_option = selected_voice_state,
                can_change = is_self_founder_of_group(selectedGroupId),
                onSelect = { option ->
                    try
                    {
                        // HINT: ask again, the role can have changed while the menu was open
                        if (is_self_founder_of_group(selectedGroupId))
                        {
                            selected_voice_state = option
                            GroupActions.set_voice_state(selectedGroupId!!, group_voice_state_value(option))
                        }
                    }
                    catch (e: Exception)
                    {
                        IgnoredErrors.log("GroupSettingDetails.kt:GroupSettingDetails#2", e)
                    }
                }
            )
        }

        var num_messages = "?"
        val saved_message_count = MessageRepository.count_group_messages(selectedGroupId)
        if (saved_message_count != null)
        {
            num_messages = "" + saved_message_count
        }
        InfoSettingRow(label = "Number of Messages: " + num_messages, description = "Number of Messages in this group")
        Spacer(modifier = Modifier.height(SETTINGS_ITEM_GAP))

        // ---- change own name for this group ----
        SettingsTextFieldRow(value = tox_own_name_in_group, onValueChange = { tox_own_name_in_group = it }) {
            SettingsRowButton(text = "Update your Peer Name", is_first = true, onClick = {
                if (GroupActions.set_own_name(selectedGroupId, tox_own_name_in_group))
                {
                    SnackBarToast("You have changed your own peer name")
                }
                else
                {
                    SnackBarToast("Error while trying to set your own peer name")
                }
            })
        }
        Spacer(modifier = Modifier.height(SETTINGS_ITEM_GAP))
        SettingsButton(text = "DEBUG: Dump saved offline peers to logfile", onClick = {
            dump_saved_offline_peers_to_log(selectedGroupId)
        })
    }
}

/**
 * Draws a field that shows [selected_option]. With [can_change] a click
 * opens a menu with [options], and a click on one of them calls [onSelect].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupVoiceStateSelector(options: List<String>,
                            selected_option: String,
                            can_change: Boolean,
                            onSelect: (String) -> Unit)
{
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = {
            if (can_change)
            {
                expanded = !expanded
            }
        }
    ) {
        AppTextField(
            readOnly = true,
            value = selected_option,
            onValueChange = {},
            colors = ExposedDropdownMenuDefaults.textFieldColors()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            for (option in options)
            {
                DropdownMenuItem(
                    text = { AppText(option) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}
