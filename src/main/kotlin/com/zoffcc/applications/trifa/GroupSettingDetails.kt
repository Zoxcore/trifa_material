@file:Suppress("LocalVariableName")

package com.zoffcc.applications.trifa

import com.zoffcc.applications.trifa.design.AppTheme
import GroupActions
import MessageRepository
import com.zoffcc.applications.trifa.settings.SettingDetail
import SETTINGS_HEADER_SIZE
import SnackBarToast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.Button
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.ExposedDropdownMenuBox
import androidx.compose.material.ExposedDropdownMenuDefaults
import androidx.compose.material.Switch
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoffcc.applications.trifa.HelperGeneric.get_self_group_role
import com.zoffcc.applications.trifa.HelperGeneric.is_self_group_role_founder
import com.zoffcc.applications.trifa.HelperGroup.dump_saved_offline_peers_to_log
import com.zoffcc.applications.trifa.settings.DetailItem
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun GroupSettingDetails(selectedGroupId: String?)
{
    SettingDetail(i18n("ui.group_settings_headline")) {

        // ---- change own name for group chats ----
        val self_name_in_group = GroupActions.own_name(selectedGroupId)
        var tox_own_name_in_group by remember { mutableStateOf(self_name_in_group) }

        if (!selectedGroupId.isNullOrEmpty())
        {
            GroupDetailItem(selectable_text = true,
                label = "Group ID: " + selectedGroupId.lowercase(), description = "ID of this group")
            Spacer(modifier = Modifier.height(5.dp))
        }

        // ---- notifications of this group ----
        var group_notification_silent by remember { mutableStateOf(MessageRepository.is_group_notification_silent(selectedGroupId)) }
        DetailItem(label = i18n("ui.group_settings.notification_silent"),
            description = (if (group_notification_silent) i18n("enabled") else i18n("disabled"))) {
            Switch(
                checked = group_notification_silent,
                onCheckedChange = {
                    group_notification_silent = it
                    MessageRepository.set_group_notification_silent(selectedGroupId, group_notification_silent)
                },
            )
        }
        // ---- notifications of this group ----

        var group_voice_state by remember { mutableStateOf(ToxVars.Tox_Group_Voice_State.TOX_GROUP_VOICE_STATE_ALL.value) }
        val group_voice_state_tmp = GroupActions.voice_state(selectedGroupId)
        if (group_voice_state_tmp != null)
        {
            group_voice_state = group_voice_state_tmp
        }

        var expanded by remember { mutableStateOf(false) }
        val options = listOf("All", "Moderator", "Founder")
        var selectedVoicestate by remember { mutableStateOf(options[group_voice_state]) }

        DetailItem(
            label = i18n("ui.group_settings.voice_state"),
            description = selectedVoicestate
        ) {
            var is_admin = false
            try
            {
                is_admin = is_self_group_role_founder(get_self_group_role(selectedGroupId!!.lowercase()))
            }
            catch (e: Exception)
            {
                IgnoredErrors.log("GroupSettingDetails.kt:GroupSettingDetails", e)
            }
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { if (is_admin) expanded = !expanded }
            ) {
                TextField(
                    readOnly = true,
                    value = selectedVoicestate,
                    onValueChange = {},
                    colors = ExposedDropdownMenuDefaults.textFieldColors(),
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    options.forEach { selectionOption ->
                        DropdownMenuItem(
                            text = { Text(selectionOption) },
                            onClick = {
                                try
                                {
                                    val is_admin = is_self_group_role_founder(get_self_group_role(selectedGroupId!!.lowercase()))
                                    if (is_admin)
                                    {
                                        selectedVoicestate = selectionOption
                                        expanded = false
                                        var new_value = ToxVars.Tox_Group_Voice_State.TOX_GROUP_VOICE_STATE_ALL.value
                                        if (selectedVoicestate == "Founder")
                                        {
                                            new_value = ToxVars.Tox_Group_Voice_State.TOX_GROUP_VOICE_STATE_FOUNDER.value
                                        } else if (selectedVoicestate == "Moderator")
                                        {
                                            new_value = ToxVars.Tox_Group_Voice_State.TOX_GROUP_VOICE_STATE_MODERATOR.value
                                        }
                                        GroupActions.set_voice_state(selectedGroupId!!, new_value)
                                    }
                                } catch (e: Exception)
                                {
                                    IgnoredErrors.log("GroupSettingDetails.kt:GroupSettingDetails#2", e)
                                }
                            }
                        )
                    }
                }
            }
        }

        var num_messages = "?"
        val saved_message_count = MessageRepository.count_group_messages(selectedGroupId)
        if (saved_message_count != null)
        {
            num_messages = "" + saved_message_count
        }
        GroupDetailItem(label = "Number of Messages: " + num_messages, description = "Number of Messages in this group")
        Spacer(modifier = Modifier.height(5.dp))
        Row(Modifier.wrapContentHeight().fillMaxWidth().padding(start = 15.dp)) {
            TextField(enabled = true, singleLine = true,
                textStyle = TextStyle(fontSize = 16.sp),
                modifier = Modifier.padding(0.dp).weight(1.0f),
                colors = TextFieldDefaults.textFieldColors(backgroundColor = AppTheme.colors.base.text_field_background),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrect = false,
                ), value = tox_own_name_in_group,
                onValueChange = {
                    tox_own_name_in_group = it
                })

            Button(modifier = Modifier.width(300.dp).padding(start = 20.dp, end = 20.dp),
                enabled = true,
                onClick = {
                    if (GroupActions.set_own_name(selectedGroupId, tox_own_name_in_group))
                    {
                        SnackBarToast("You have changed your own peer name")
                    }
                    else
                    {
                        SnackBarToast("Error while trying to set your own peer name")
                    }
                })
            {
                Text("Update your Peer Name")
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Row(Modifier.wrapContentHeight().fillMaxWidth().padding(start = 15.dp)) {
            Button(modifier = Modifier.width(400.dp),
                enabled = true,
                onClick = {
                    dump_saved_offline_peers_to_log(selectedGroupId)
                })
            {
                Text("DEBUG: Dump saved offline peers to logfile")
            }
        }
    }
}

@Composable
fun GroupDetailItem(
    label: String,
    description: String,
    selectable_text: Boolean = false,
) = Box(modifier = Modifier.padding(start = 15.dp, end = 22.dp, top = 5.dp, bottom = 2.dp)) {
        Box(
            modifier = Modifier
                .shadow(
                    elevation = 4.dp,
                    shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
                )
                .background(AppTheme.colors.base.panel_background),
            contentAlignment = Alignment.Center
        ) {
            Row(Modifier.fillMaxWidth()
                .height(SETTINGS_HEADER_SIZE)
                .padding(horizontal = 16.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                if (selectable_text)
                {
                    SelectionContainer(modifier = Modifier.padding(all = 0.dp))
                    {
                        Text(label)
                    }
                } else {
                    Text(label)
                }
            }
        }
}
