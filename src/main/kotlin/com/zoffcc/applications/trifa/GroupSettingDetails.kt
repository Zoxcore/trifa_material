@file:Suppress("LocalVariableName")

package com.zoffcc.applications.trifa

import com.zoffcc.applications.trifa.design.components.AppTextButton
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.HelperGeneric.PeerPubkeyShort
import com.zoffcc.applications.trifa.design.components.AppDropdownSelector
import com.zoffcc.applications.trifa.settings.SettingsGroup
import GroupActions
import MessageRepository
import com.zoffcc.applications.trifa.settings.SettingDetail
import SnackBarToast
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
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
 * What the user sees for one of the texts in GROUP_VOICE_STATE_OPTIONS.
 */
private fun group_voice_state_display_text(option: String): String
{
    if (option == "Founder")
    {
        return i18n("ui.role.founder")
    }
    if (option == "Moderator")
    {
        return i18n("ui.role.moderator")
    }
    return i18n("ui.group_settings.voice_all")
}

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

        SettingsGroup("") {

        if (!selectedGroupId.isNullOrEmpty())
        {
            InfoSettingRow(selectable_text = true,
                label = i18n("ui.group_settings.group_id") + " " + selectedGroupId.lowercase(), description = "ID of this group")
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

        SilentPeersOfGroup(selectedGroupId)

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
            description = group_voice_state_display_text(selected_voice_state)
        ) {
            GroupVoiceStateSelector(
                options = GROUP_VOICE_STATE_OPTIONS,
                selected_option = selected_voice_state,
                option_text = { group_voice_state_display_text(it) },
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
        InfoSettingRow(label = i18n("ui.friend_settings.messages") + " " + num_messages, description = "Number of Messages in this group")
        Spacer(modifier = Modifier.height(SETTINGS_ITEM_GAP))

        // ---- change own name for this group ----
        SettingsTextFieldRow(value = tox_own_name_in_group, onValueChange = { tox_own_name_in_group = it }) {
            SettingsRowButton(text = i18n("ui.group_settings.update_peer_name"), onClick = {
                if (GroupActions.set_own_name(selectedGroupId, tox_own_name_in_group))
                {
                    SnackBarToast(i18n("ui.group_settings.peer_name_changed"))
                }
                else
                {
                    SnackBarToast(i18n("ui.group_settings.peer_name_error"))
                }
            })
        }
        Spacer(modifier = Modifier.height(SETTINGS_ITEM_GAP))
        SettingsButton(text = "DEBUG: Dump saved offline peers to logfile", onClick = {
            dump_saved_offline_peers_to_log(selectedGroupId)
        })
        }
    }
}

/**
 * All peers of this group that do not create notifications, with a button to switch
 * them on again. Peers who are offline are not always in the peer list, but they are here.
 * Shows nothing if there are no such peers.
 */
@Composable
private fun SilentPeersOfGroup(group_id: String?)
{
    if (group_id.isNullOrEmpty())
    {
        return
    }
    val silent_peers = GroupSilentPeers.get_silent_peers(group_id)
    if (silent_peers.isEmpty())
    {
        return
    }
    SettingsGroup(i18n("ui.group_settings.silent_peers")) {
        for (peer_pubkey in silent_peers)
        {
            // HINT: the name comes from the saved messages, a peer who never wrote has none
            val peer_text = remember(group_id, peer_pubkey) {
                val peer_name = HelperGroup.group_get_last_know_peername(group_id.lowercase(), peer_pubkey)
                if (peer_name.isNullOrEmpty())
                {
                    PeerPubkeyShort(peer_pubkey)
                }
                else
                {
                    peer_name + " / " + PeerPubkeyShort(peer_pubkey)
                }
            }
            DetailItem(label = peer_text, description = peer_text, label_may_wrap = true) {
                AppTextButton(onClick = { GroupSilentPeers.set_silent(group_id, peer_pubkey, false) }) {
                    AppText(i18n("ui.group_settings.silent_peer_switch_on"))
                }
            }
        }
    }
}

/**
 * Draws a selector that shows [selected_option]. With [can_change] a
 * click opens a list with [options], and a click on one of them calls
 * [onSelect]. [option_text] gives the text that the user sees for an option.
 */
@Composable
fun GroupVoiceStateSelector(options: List<String>,
                            selected_option: String,
                            option_text: (String) -> String,
                            can_change: Boolean,
                            onSelect: (String) -> Unit)
{
    // HINT: the same selector as for the look and the language in the settings
    AppDropdownSelector(
        options = options.map { option_text(it) },
        selected_index = options.indexOf(selected_option),
        enabled = can_change,
        onSelect = { index ->
            if ((index >= 0) && (index < options.size))
            {
                onSelect(options[index])
            }
        }
    )
}
