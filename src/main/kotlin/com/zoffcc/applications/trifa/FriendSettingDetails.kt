@file:Suppress("LocalVariableName", "ConvertToStringTemplate")

package com.zoffcc.applications.trifa

import SETTINGS_HEADER_SIZE
import SnackBarToast
import androidx.compose.foundation.layout.width
import androidx.compose.material.Button
import androidx.compose.material.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import contactstore
import org.briarproject.briar.desktop.contact.ContactItem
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
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoffcc.applications.sorm.FriendList
import com.zoffcc.applications.trifa.MainActivity.Companion.get_friend_ip_str
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_by_public_key
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_friend_get_name
import com.zoffcc.applications.trifa.ToxVars.TOX_CAPABILITY_DECODE
import com.zoffcc.applications.trifa.ToxVars.TOX_CAPABILITY_DECODE_TO_STRING
import org.briarproject.briar.desktop.ui.VerticallyScrollableArea
import org.briarproject.briar.desktop.utils.InternationalizationUtils.i18n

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
        catch (_: Exception)
        {
        }

        Row(Modifier.wrapContentHeight().fillMaxWidth().padding(start = 15.dp)) {
            val f_num = tox_friend_by_public_key(selectedContactPubkey)
            var f_name: String? = ""
            try
            {
                f_name = tox_friend_get_name(f_num)
            }
            catch (_: Exception)
            {
            }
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
                    style = MaterialTheme.typography.subtitle1.copy(fontSize = 16.sp, lineHeight = TextUnit.Unspecified),
                    modifier = Modifier.padding(10.dp).weight(1.0f)
                )
            }
        }

        Spacer(modifier = Modifier.height(5.dp))
        FriendAliasSetting(selectedContactPubkey)

        Spacer(modifier = Modifier.height(5.dp))
        var num_messages = "?"
        try
        {
            num_messages = "" + TrifaToxService.orma!!.selectFromMessage().tox_friendpubkeyEq(selectedContactPubkey!!.uppercase()).count()
        }
        catch(_: Exception)
        {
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
        OutlinedTextField(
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
        Button(onClick = {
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

    var tox_name: String? = null
    try
    {
        tox_name = tox_friend_get_name(tox_friend_by_public_key(friend_pubkey))
    }
    catch (_: Exception)
    {
    }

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
    catch (_: Exception)
    {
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
        Row(Modifier.fillMaxWidth().height(SETTINGS_HEADER_SIZE).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween)
        {
            Text(header, style = MaterialTheme.typography.h4, color = MaterialTheme.colors.onSurface)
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
) = Row(Modifier.fillMaxWidth().height(SETTINGS_HEADER_SIZE).padding(horizontal = 16.dp).semantics(mergeDescendants = true) { // it would be nicer to derive the contentDescriptions from the descendants automatically
    // which is currently not supported in Compose for Desktop
    // see https://github.com/JetBrains/compose-jb/issues/2111
    contentDescription = description
}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label)
    setting()
}
