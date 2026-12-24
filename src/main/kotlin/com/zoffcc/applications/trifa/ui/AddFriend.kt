package com.zoffcc.applications.trifa.ui

import androidx.compose.foundation.layout.Column
import com.zoffcc.applications.trifa.settings.SettingsGroup
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppTextField
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.AppTheme
import UiTestTextTarget
import ui_test_clickable
import FriendActions
import SnackBarToast
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.ToxVars.TOX_ADDRESS_SIZE
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

/*
 * The "add friend" screen: paste a Tox ID and send a friend request.
 */

@Composable
fun AddFriend()
{
    var add_friend_toxid by remember { mutableStateOf("") }
    UiTestTextTarget("add_friend_toxid") { add_friend_toxid = it }
    AddFriendLayout(
        toxid = add_friend_toxid,
        // HINT: the button works when the text has the length of a Tox ID
        add_enabled = (add_friend_toxid.length == (TOX_ADDRESS_SIZE * 2)),
        onToxidChange = {
            add_friend_toxid = it
        },
        onAdd = ui_test_clickable("add_friend_ok") {
            if (FriendActions.add_friend(add_friend_toxid, i18n("ui.addfriend.add_me"), i18n("ui.addfriend.new_friend")))
            {
                add_friend_toxid = ""
                SnackBarToast(i18n("ui.addfriend.invited_Friend"))
            }
        }
    )
}

/**
 * Draws the "add friend" screen. It only uses its parameters, so its
 * look can be changed without touching what the screen does.
 */
@Composable
fun AddFriendLayout(toxid: String,
                    add_enabled: Boolean,
                    onToxidChange: (String) -> Unit,
                    onAdd: () -> Unit) = Column(Modifier.padding(top = AppTheme.spacing.large)) {
    // HINT: the form sits in a card with a title, like a group of settings
    SettingsGroup(i18n("ui.sidebar.add_friend")) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.large)) {
        Spacer(modifier = Modifier.width(AppTheme.spacing.extra_large_plus))
        AppTextField(singleLine = true,
            textStyle = TextStyle(fontSize = AppTheme.text.body),
            modifier = Modifier.padding(0.dp).width(AppTheme.sizes.form_field_width),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrect = false,
            ), value = toxid, placeholder = {
                AppText(i18n("ui.addfriend.add_friend_toxid"), fontSize = AppTheme.text.body_small)
            }, onValueChange = onToxidChange)
        Spacer(modifier = Modifier.width(AppTheme.spacing.extra_large_plus))
        AppButton(
            onClick = onAdd, enabled = add_enabled) {
            AppText(i18n("ui.addfriend.invite_friend"))
        }
    }
    }
}
