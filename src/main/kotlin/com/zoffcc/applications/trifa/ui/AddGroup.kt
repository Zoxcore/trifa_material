package com.zoffcc.applications.trifa.ui

import com.zoffcc.applications.trifa.design.AppTheme
import UiTestTextTarget
import ui_test_clickable
import GroupActions
import SnackBarToast
import androidx.compose.desktop.ui.tooling.preview.Preview
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.material.TextFieldDefaults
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

/*
 * The "add group" screen: join a group by id, join the public info group, or create a new group.
 */

@Composable
@Preview
fun AddGroup() = Box {
    var join_group_id by remember { mutableStateOf("") }
    var join_group_button_enabled by remember { mutableStateOf(false) }
    var new_public_group_name by remember { mutableStateOf("") }
    UiTestTextTarget("add_group_new_name") { new_public_group_name = it }
    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.width(30.dp))
            TextField(singleLine = true,
                textStyle = TextStyle(fontSize = AppTheme.text.body),
                modifier = Modifier.padding(0.dp).width(400.dp),
                colors = TextFieldDefaults.textFieldColors(backgroundColor = AppTheme.colors.base.text_field_background),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrect = false,
                ), value = join_group_id, placeholder = {
                    Text(i18n("ui.group.enter_groupid"), fontSize = AppTheme.text.body_small)
                }, onValueChange = {
                    join_group_id = it
                    if (it.length == (ToxVars.TOX_GROUP_CHAT_ID_SIZE * 2))
                    {
                        // HINT: correct group id hex length
                        join_group_button_enabled = true
                    } else
                    {
                        join_group_button_enabled = false
                    }
                })
            Spacer(modifier = Modifier.width(30.dp))
            Button(
                onClick = {
                    // HINT: join Group
                    val group_id_to_join = join_group_id
                    if (GroupActions.join_group(group_id_to_join, i18n("ui.group.new_group")))
                    {
                        join_group_id = ""
                        join_group_button_enabled = false
                        SnackBarToast(i18n("ui.group.joined_new_group"))
                    }
                    else
                    {
                        SnackBarToast(i18n("ui.group.error_joining"))
                    }
                }, colors = ButtonDefaults.buttonColors(), enabled = join_group_button_enabled) {
                Text(i18n("ui.group.join_group"))
            }
        }
        Spacer(modifier = Modifier.height(30.dp))
        Row {
            Spacer(modifier = Modifier.width(50.dp))
            Text("or")
        }
        Spacer(modifier = Modifier.height(30.dp))
        Row {
            Spacer(modifier = Modifier.width(30.dp))
            Button(
                onClick = {
                    // HINT: join the public TRIfA info Group
                    if (GroupActions.join_group(TRIFAGlobals.TOX_TRIFA_PUBLIC_GROUPID, "TRIfA Info Group"))
                    {
                        SnackBarToast(i18n("ui.group.joined_the"))
                    }
                    else
                    {
                        SnackBarToast(i18n("ui.group.error_joining_public"))
                    }
                }, colors = ButtonDefaults.buttonColors()) {
                Text(i18n("ui.group.join_public"))
            }
        }
        Spacer(modifier = Modifier.height(30.dp))
        Row {
            Spacer(modifier = Modifier.width(35.dp))
            Text(fontWeight = FontWeight.ExtraBold,
                fontSize = AppTheme.text.body_large,
                text =i18n("ui.group.important_notice") + " ")
            Text(fontWeight = FontWeight.Normal,
                fontSize = AppTheme.text.body_large,
                text =i18n("ui.group.joining_minutes"))
        }
        Spacer(modifier = Modifier.height(30.dp))
        Row {
            Spacer(modifier = Modifier.width(50.dp))
            Text("or")
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.width(30.dp))
            TextField(singleLine = true,
                textStyle = TextStyle(fontSize = AppTheme.text.body),
                modifier = Modifier.padding(0.dp).width(400.dp),
                colors = TextFieldDefaults.textFieldColors(backgroundColor = AppTheme.colors.base.text_field_background),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrect = false,
                ), value = new_public_group_name, placeholder = {
                    Text(i18n("ui.group.enter_group_name"), fontSize = AppTheme.text.body_small)
                }, onValueChange = {
                    new_public_group_name = it
                })
            Spacer(modifier = Modifier.width(30.dp))
            Button(
                onClick = ui_test_clickable("add_group_create") {
                    // HINT: create a new public Group
                    if (GroupActions.create_public_group(new_public_group_name))
                    {
                        new_public_group_name = ""
                        SnackBarToast(i18n("ui.group.created_new_public"))
                    }
                    else
                    {
                        SnackBarToast("Error creating new public Group")
                    }
                }, colors = ButtonDefaults.buttonColors(), enabled = new_public_group_name.isNotEmpty()) {
                Text(i18n("ui.group.created_public"))
            }
        }
        Spacer(modifier = Modifier.height(30.dp))
    }
}
