@file:Suppress("LocalVariableName", "ConvertToStringTemplate")

package com.zoffcc.applications.trifa

import com.zoffcc.applications.trifa.settings.SettingsGroup
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.settings.SettingsInfoBlock
import com.zoffcc.applications.trifa.settings.InfoSettingRow
import com.zoffcc.applications.trifa.settings.SETTINGS_ITEM_GAP
import com.zoffcc.applications.trifa.settings.SettingDetail
import com.zoffcc.applications.trifa.design.components.AppOutlinedTextField
import com.zoffcc.applications.trifa.design.components.AppButton
import FriendActions
import MessageRepository
import SnackBarToast
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import contactstore
import com.zoffcc.applications.trifa.lists.ContactItem
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.sorm.FriendList
import com.zoffcc.applications.trifa.MainActivity.Companion.get_friend_ip_str
import com.zoffcc.applications.trifa.ToxVars.TOX_CAPABILITY_DECODE
import com.zoffcc.applications.trifa.ToxVars.TOX_CAPABILITY_DECODE_TO_STRING
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

private val FRIEND_SETTINGS_TOP_GAP = 20.dp
private val FRIEND_ALIAS_ROW_PADDING = 16.dp
private val FRIEND_ALIAS_BUTTON_GAP = 10.dp

@Composable
fun FriendSettingDetails(selectedContactPubkey: String?)
{
    SettingDetail(i18n("ui.friend_settings_headline")) {
        Spacer(modifier = Modifier.height(FRIEND_SETTINGS_TOP_GAP))

        var f: FriendList? = null
        try
        {
            f = HelperFriend.main_get_friend(selectedContactPubkey)
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("FriendSettingDetails.kt:FriendSettingDetails", e)
        }

        var f_name: String? = FriendActions.friend_name(selectedContactPubkey)
        if ((f_name == null) || (f_name.isEmpty()))
        {
            f_name = ""
        }

        var caps: String = "BASIC"
        if (f != null)
        {
            caps = TOX_CAPABILITY_DECODE_TO_STRING(TOX_CAPABILITY_DECODE(f.capabilities))
        }

        SettingsGroup("") {
        SettingsInfoBlock(
            "Name: " + f_name + "\n" +
                    "Public Key: " + selectedContactPubkey + "\n" +
                    "Capabilities: " + caps + "\n" +
                    "IP: " + get_friend_ip_str(selectedContactPubkey)
        )

        Spacer(modifier = Modifier.height(SETTINGS_ITEM_GAP))
        FriendAliasSetting(selectedContactPubkey)

        Spacer(modifier = Modifier.height(SETTINGS_ITEM_GAP))
        var num_messages = "?"
        val saved_message_count = MessageRepository.count_friend_messages(selectedContactPubkey)
        if (saved_message_count != null)
        {
            num_messages = "" + saved_message_count
        }
        InfoSettingRow(selectable_text = true, label = i18n("ui.friend_settings.messages") + " " + num_messages, description = "Number of Messages in this chat")

        Spacer(modifier = Modifier.height(SETTINGS_ITEM_GAP))
        if ((f != null) && (!f.push_url.isNullOrEmpty()))
        {
            InfoSettingRow(selectable_text = true, label = i18n("ui.friend_settings.push_url") + " " + f.push_url, description = "This friends Push URL for Notifications")
        }
        }
    }
}

/**
 * A text field to set an alias name for a friend, and a Save button.
 * An empty alias removes the alias.
 */
@Composable
fun FriendAliasSetting(friend_pubkey: String?)
{
    var alias_text by remember(friend_pubkey) { mutableStateOf(FriendAlias.get_alias(friend_pubkey)) }

    FriendAliasSettingLayout(
        alias_text = alias_text,
        onAliasChange = { new_text ->
            // HINT: the alias is one line and not too long
            alias_text = new_text.replace("\r", " ").replace("\n", " ").take(FriendAlias.MAX_ALIAS_LENGTH)
        },
        onSave = {
            save_friend_alias(friend_pubkey, alias_text)
            // HINT: show the alias as it was saved (for example without spaces at the end)
            alias_text = FriendAlias.get_alias(friend_pubkey)
        }
    )
}

/**
 * Draws the alias text field and the Save button. It only uses its parameters.
 */
@Composable
fun FriendAliasSettingLayout(alias_text: String, onAliasChange: (String) -> Unit, onSave: () -> Unit)
{
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = FRIEND_ALIAS_ROW_PADDING),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppOutlinedTextField(
            value = alias_text,
            onValueChange = onAliasChange,
            singleLine = true,
            label = { AppText(i18n("ui.friend_settings.alias")) },
            placeholder = { AppText(i18n("ui.friend_settings.alias_hint")) },
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(FRIEND_ALIAS_BUTTON_GAP))
        AppButton(onClick = onSave) {
            AppText(i18n("ui.save"))
        }
    }
}

/**
 * Saves the alias and updates the friend's name in the contact list,
 * the chat title and the chat messages.
 */
fun save_friend_alias(friend_pubkey: String?, alias_text: String)
{
    if (friend_pubkey.isNullOrEmpty())
    {
        return
    }

    val saved = FriendAlias.set_alias(friend_pubkey, alias_text)
    if (!saved)
    {
        SnackBarToast(i18n("ui.friend_settings.alias_failed"))
        return
    }

    val tox_name: String? = FriendActions.friend_name(friend_pubkey)

    // HINT: find the friend in the contact list and give it the new name.
    //       The chat messages are reloaded when the contact list changes.
    var contact: ContactItem? = null
    try
    {
        for (item in contactstore.state.contacts)
        {
            if (item.pubkey.uppercase() == friend_pubkey.uppercase())
            {
                contact = item
            }
        }
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("FriendSettingDetails.kt:save_friend_alias", e)
    }
    if (contact != null)
    {
        contactstore.update(item = contact.copy(name = FriendAlias.display_name(friend_pubkey, tox_name)))
    }

    if (FriendAlias.get_alias(friend_pubkey).isEmpty())
    {
        SnackBarToast(i18n("ui.friend_settings.alias_removed"))
    }
    else
    {
        SnackBarToast(i18n("ui.friend_settings.alias_saved"))
    }
}
