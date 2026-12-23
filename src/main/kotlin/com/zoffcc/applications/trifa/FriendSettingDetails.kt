@file:Suppress("LocalVariableName", "ConvertToStringTemplate")

package com.zoffcc.applications.trifa

import com.zoffcc.applications.trifa.design.components.AppOutlinedTextField
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.AppTheme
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.sorm.FriendList
import com.zoffcc.applications.trifa.MainActivity.Companion.get_friend_ip_str
import com.zoffcc.applications.trifa.ToxVars.TOX_CAPABILITY_DECODE
import com.zoffcc.applications.trifa.ToxVars.TOX_CAPABILITY_DECODE_TO_STRING
import com.zoffcc.applications.trifa.ui.VerticallyScrollableArea
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

@Composable
fun FriendSettingDetails(selectedContactPubkey: String?)
{
    FriendSettingDetailV(i18n("ui.friend_settings_headline")) {
        Spacer(modifier = Modifier.height(20.dp))

        var f: FriendList? = null
        try
        {
            f = HelperFriend.main_get_friend(selectedContactPubkey)
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("FriendSettingDetails.kt:FriendSettingDetails", e)
        }

        Row(Modifier.wrapContentHeight().fillMaxWidth().padding(start = 15.dp)) {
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

            val t = "Name: " + f_name + "\n" +
                    "Public Key: " + selectedContactPubkey + "\n" +
                    "Capabilities: " + caps + "\n" +
                    "IP: " + get_friend_ip_str(selectedContactPubkey)
            SelectionContainer(modifier = Modifier.padding(all = 0.dp)) {
                Text(
                    text = t,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = AppTheme.text.body_large, lineHeight = TextUnit.Unspecified),
                    modifier = Modifier.padding(10.dp).weight(1.0f)
                )
            }
        }

        Spacer(modifier = Modifier.height(5.dp))
        FriendAliasSetting(selectedContactPubkey)

        Spacer(modifier = Modifier.height(5.dp))
        var num_messages = "?"
        val saved_message_count = MessageRepository.count_friend_messages(selectedContactPubkey)
        if (saved_message_count != null)
        {
            num_messages = "" + saved_message_count
        }
        GroupDetailItem(selectable_text = true, label = "Number of Messages: " + num_messages, description = "Number of Messages in this chat")

        Spacer(modifier = Modifier.height(5.dp))
        if ((f != null) && (!f.push_url.isNullOrEmpty()))
        {
            GroupDetailItem(selectable_text = true, label = "Push URL: " + f.push_url, description = "This friends Push URL for Notifications")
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

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppOutlinedTextField(
            value = alias_text,
            onValueChange = { new_text ->
                // HINT: the alias is one line and not too long
                alias_text = new_text.replace("\r", " ").replace("\n", " ").take(FriendAlias.MAX_ALIAS_LENGTH)
            },
            singleLine = true,
            label = { Text("Alias name") },
            placeholder = { Text("shown instead of the friend's own name") },
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(10.dp))
        AppButton(onClick = {
            save_friend_alias(friend_pubkey, alias_text)
            // HINT: show the alias as it was saved (for example without spaces at the end)
            alias_text = FriendAlias.get_alias(friend_pubkey)
        }) {
            Text("Save")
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
        SnackBarToast("Saving the alias failed")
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
        SnackBarToast("Alias removed")
    }
    else
    {
        SnackBarToast("Alias saved")
    }
}

@Composable
fun FriendSettingDetailV(header: String, content: @Composable (ColumnScope.() -> Unit)) =
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(AppTheme.sizes.settings_header_size).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween)
        {
            Text(header, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        VerticallyScrollableArea { scrollState ->
            LazyColumn(state = scrollState) {
                item {
                    content()
                }
            }
        }

}

@Composable
fun FriendDetailItem(
    label: String,
    description: String,
    setting: @Composable (RowScope.() -> Unit),
) = Row(Modifier.fillMaxWidth().height(AppTheme.sizes.settings_header_size).padding(horizontal = 16.dp).semantics(mergeDescendants = true) { // it would be nicer to derive the contentDescriptions from the descendants automatically
    // which is currently not supported in Compose for Desktop
    // see https://github.com/JetBrains/compose-jb/issues/2111
    contentDescription = description
}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label)
    setting()
}
