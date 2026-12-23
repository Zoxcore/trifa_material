package com.zoffcc.applications.trifa.ui

import com.zoffcc.applications.trifa.design.AppTheme
import UiTestTextTarget
import ui_test_clickable
import FriendActions
import SnackBarToast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoffcc.applications.trifa.ToxVars.TOX_ADDRESS_SIZE
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

/*
 * The "add friend" screen: paste a Tox ID and send a friend request.
 */

@Composable
fun AddFriend() = Box {
    var add_friend_toxid by remember { mutableStateOf("") }
    var add_button_enabled by remember { mutableStateOf(false) }
    UiTestTextTarget("add_friend_toxid") {
        add_friend_toxid = it
        add_button_enabled = (it.length == (TOX_ADDRESS_SIZE * 2))
    }
    Row(modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.width(30.dp))
        TextField(singleLine = true,
            textStyle = TextStyle(fontSize = 14.sp),
            modifier = Modifier.padding(0.dp).width(400.dp),
            colors = TextFieldDefaults.textFieldColors(backgroundColor = AppTheme.colors.base.text_field_background),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrect = false,
            ), value = add_friend_toxid, placeholder = {
                Text(i18n("ui.addfriend.add_friend_toxid"), fontSize = 13.sp)
            }, onValueChange = {
                add_friend_toxid = it
                if (it.length == (TOX_ADDRESS_SIZE * 2))
                {
                    // HINT: correct toxid hex length
                    add_button_enabled = true
                } else
                {
                    add_button_enabled = false
                }
            })
        Spacer(modifier = Modifier.width(30.dp))
        Button(
            onClick = ui_test_clickable("add_friend_ok") {
                // HINT: invite Friend
                if (FriendActions.add_friend(add_friend_toxid, i18n("ui.addfriend.add_me"), i18n("ui.addfriend.new_friend")))
                {
                    add_friend_toxid = ""
                    add_button_enabled = false
                    SnackBarToast(i18n("ui.addfriend.invited_Friend"))
                }
            }, colors = ButtonDefaults.buttonColors(), enabled = add_button_enabled) {
            Text(i18n("ui.addfriend.invite_friend"))
        }
    }
}
