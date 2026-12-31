package com.zoffcc.applications.trifa.ui

import com.zoffcc.applications.trifa.settings.SettingsGroup
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppTextField
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.AppTheme
import UiTestTextTarget
import ui_test_clickable
import GroupActions
import SnackBarToast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.TRIFAGlobals
import com.zoffcc.applications.trifa.ToxVars
import com.zoffcc.applications.trifa.ToxVars.TOX_GROUP_CHAT_ID_SIZE
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import java.util.*

// HINT: sizes that only this file uses
private val ADD_GROUP_NOTICE_INDENT = 35.dp
private val ADD_GROUP_OR_TEXT_INDENT = 50.dp

/*
 * The "add group" screen: join a group by id, join the public info group, or create a new group.
 */

@Composable
fun AddGroup()
{
    var join_group_id by remember { mutableStateOf("") }
    var new_public_group_name by remember { mutableStateOf("") }
    UiTestTextTarget("add_group_new_name") { new_public_group_name = it }
    AddGroupLayout(
        join_group_id = join_group_id,
        // HINT: the button works when the text has the length of a group id
        join_enabled = (join_group_id.length == (ToxVars.TOX_GROUP_CHAT_ID_SIZE * 2)),
        new_group_name = new_public_group_name,
        create_enabled = new_public_group_name.isNotEmpty(),
        onJoinGroupIdChange = {
            join_group_id = it
        },
        onJoinGroup = {
            if (GroupActions.join_group(join_group_id, i18n("ui.group.new_group")))
            {
                join_group_id = ""
                SnackBarToast(i18n("ui.group.joined_new_group"))
            }
            else
            {
                SnackBarToast(i18n("ui.group.error_joining"))
            }
        },
        onJoinPublicInfoGroup = {
            if (GroupActions.join_group(TRIFAGlobals.TOX_TRIFA_PUBLIC_GROUPID, "TRIfA Info Group"))
            {
                SnackBarToast(i18n("ui.group.joined_the"))
            }
            else
            {
                SnackBarToast(i18n("ui.group.error_joining_public"))
            }
        },
        onNewGroupNameChange = {
            new_public_group_name = it
        },
        onCreateGroup = ui_test_clickable("add_group_create") {
            if (GroupActions.create_public_group(new_public_group_name))
            {
                new_public_group_name = ""
                SnackBarToast(i18n("ui.group.created_new_public"))
            }
            else
            {
                SnackBarToast(i18n("ui.group.error_creating"))
            }
        }
    )
}

/**
 * Draws the "add group" screen. It only uses its parameters, so its
 * look can be changed without touching what the screen does.
 */
@Composable
fun AddGroupLayout(join_group_id: String,
                   join_enabled: Boolean,
                   new_group_name: String,
                   create_enabled: Boolean,
                   onJoinGroupIdChange: (String) -> Unit,
                   onJoinGroup: () -> Unit,
                   onJoinPublicInfoGroup: () -> Unit,
                   onNewGroupNameChange: (String) -> Unit,
                   onCreateGroup: () -> Unit) = Column(Modifier.padding(top = AppTheme.spacing.large)) {
    // HINT: the form sits in a card with a title, like a group of settings
    SettingsGroup(i18n("ui.sidebar.add_group")) {
        Spacer(modifier = Modifier.height(AppTheme.spacing.large))
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.width(AppTheme.spacing.extra_large_plus))
            AppTextField(singleLine = true,
                textStyle = TextStyle(fontSize = AppTheme.text.body),
                modifier = Modifier.padding(0.dp).width(AppTheme.sizes.form_field_width),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                ), value = join_group_id, placeholder = {
                    AppText(i18n("ui.group.enter_groupid"), fontSize = AppTheme.text.body_small)
                }, onValueChange = onJoinGroupIdChange)
            Spacer(modifier = Modifier.width(AppTheme.spacing.extra_large_plus))
            AppButton(
                onClick = onJoinGroup, enabled = join_enabled) {
                AppText(i18n("ui.group.join_group"))
            }
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.extra_large_plus))
        Row {
            Spacer(modifier = Modifier.width(ADD_GROUP_OR_TEXT_INDENT))
            AppText(i18n("ui.group.or"))
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.extra_large_plus))
        Row {
            Spacer(modifier = Modifier.width(AppTheme.spacing.extra_large_plus))
            AppButton(
                onClick = onJoinPublicInfoGroup) {
                AppText(i18n("ui.group.join_public"))
            }
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.extra_large_plus))
        Row {
            Spacer(modifier = Modifier.width(ADD_GROUP_NOTICE_INDENT))
            AppText(fontWeight = FontWeight.ExtraBold,
                fontSize = AppTheme.text.body_large,
                text =i18n("ui.group.important_notice") + " ")
            AppText(fontWeight = FontWeight.Normal,
                fontSize = AppTheme.text.body_large,
                text =i18n("ui.group.joining_minutes"))
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.extra_large_plus))
        Row {
            Spacer(modifier = Modifier.width(ADD_GROUP_OR_TEXT_INDENT))
            AppText(i18n("ui.group.or"))
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.width(AppTheme.spacing.extra_large_plus))
            AppTextField(singleLine = true,
                textStyle = TextStyle(fontSize = AppTheme.text.body),
                modifier = Modifier.padding(0.dp).width(AppTheme.sizes.form_field_width),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                ), value = new_group_name, placeholder = {
                    AppText(i18n("ui.group.enter_group_name"), fontSize = AppTheme.text.body_small)
                }, onValueChange = onNewGroupNameChange)
            Spacer(modifier = Modifier.width(AppTheme.spacing.extra_large_plus))
            AppButton(
                onClick = onCreateGroup, enabled = create_enabled) {
                AppText(i18n("ui.group.created_public"))
            }
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.extra_large_plus))
    }
}
