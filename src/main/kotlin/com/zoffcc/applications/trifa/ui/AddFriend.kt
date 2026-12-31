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
import com.zoffcc.applications.trifa.ToxVars.TOX_PUBLIC_KEY_SIZE
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import clean_tox_id
import is_valid_tox_id
import toxdatastore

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
        // HINT: also enabled for a wrong Tox ID, a toast tells what is wrong
        add_enabled = add_friend_toxid.isNotBlank(),
        onToxidChange = {
            add_friend_toxid = it
        },
        onAdd = ui_test_clickable("add_friend_ok") {
            val toxid = clean_tox_id(add_friend_toxid)
            val public_key = toxid.take(TOX_PUBLIC_KEY_SIZE * 2)
            val problem = add_friend_problem(toxid)
            if (problem != null)
            {
                SnackBarToast(problem)
            }
            else if (FriendActions.is_relay_of_a_friend(public_key))
            {
                // HINT: it is in the list already, but as a relay. No friend request is sent
                if (FriendActions.add_relay_as_friend(public_key))
                {
                    add_friend_toxid = ""
                    SnackBarToast(i18n("ui.addfriend.error_already"))
                }
                else
                {
                    SnackBarToast(i18n("ui.addfriend.error_failed"))
                }
            }
            else if (FriendActions.add_friend(toxid, i18n("ui.addfriend.add_me"), i18n("ui.addfriend.new_friend")))
            {
                add_friend_toxid = ""
                SnackBarToast(i18n("ui.addfriend.invited_Friend"))
            }
            else
            {
                SnackBarToast(i18n("ui.addfriend.error_failed"))
            }
        }
    )
}

/**
 * Why this Tox ID can not be added, as text for the user. Returns null if
 * there is no problem.
 */
private fun add_friend_problem(toxid: String): String?
{
    if (!is_valid_tox_id(toxid))
    {
        return i18n("ui.addfriend.error_invalid")
    }
    val public_key = toxid.take(TOX_PUBLIC_KEY_SIZE * 2)
    if (toxdatastore.state.mytoxid.uppercase().startsWith(public_key))
    {
        return i18n("ui.addfriend.error_own")
    }
    if (FriendActions.is_friend(public_key) && !FriendActions.is_relay_of_a_friend(public_key))
    {
        return i18n("ui.addfriend.error_already")
    }
    return null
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
            modifier = Modifier.padding(0.dp).width(AppTheme.sizes.form_field_width)
                .on_enter_key {
                    if (add_enabled)
                    {
                        onAdd()
                    }
                },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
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
