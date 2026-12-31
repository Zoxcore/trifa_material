@file:Suppress("LocalVariableName", "SimplifyBooleanWithConstants", "LiftReturnOrAssignment")

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.zoffcc.applications.trifa.HelperFiletransfer.get_incoming_filetransfer_local_filename
import com.zoffcc.applications.trifa.HelperGeneric.max_message_bytes_for_friend
import com.zoffcc.applications.trifa.HelperMessage.getImageFromClipboard
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.MainActivity.Companion.add_outgoing_file
import com.zoffcc.applications.trifa.TRIFAGlobals
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/*
 * The input field of a friend chat, with emoji popup, reply preview and sending on Enter.
 */

private const val TAG = "trifa.SendMessage"

@Composable
fun SendMessage(focusRequester: FocusRequester, selectedContactPubkey: String?,
                replyingTo: UIMessage?,
                onCancelReply: () -> Unit,
                emojiingTo: UIMessage?,
                emojiText: String?,
                onCancelEmoji: () -> Unit,
                editing: MessageEditing?,
                onEditLastMessage: () -> Unit,
                sendMessage: (String) -> Boolean)
{
    // HINT: a friend can use another Tox client the next time, so look again when he goes online
    val contacts by contactstore.stateFlow.collectAsState()
    val is_connected = contacts.contacts.find { it.pubkey == selectedContactPubkey }?.isConnected
    val max_message_bytes = remember(selectedContactPubkey, is_connected) {
        max_message_bytes_for_friend(selectedContactPubkey)
    }
    MessageInputField(
        focusRequester = focusRequester,
        chatKey = selectedContactPubkey,
        style = MessageInputStyle(
            background = AppTheme.colors.base.text_field_background,
            placeholder = i18n("ui.chat.type_message")
        ),
        testNamePrefix = "friend",
        replyingTo = replyingTo,
        replyingToText = replyingTo?.text,
        onCancelReply = onCancelReply,
        emojiingTo = emojiingTo,
        emojiingToText = emojiingTo?.text,
        emojiText = emojiText,
        onCancelEmoji = onCancelEmoji,
        onPasteImage = { paste_clipboard_image_to_friend(selectedContactPubkey) },
        max_message_bytes = max_message_bytes,
        editing = editing,
        onEditLastMessage = onEditLastMessage,
        sendText = sendMessage
    )
}

/**
 * If the clipboard holds a picture, saves it as a PNG file and sends it
 * to the friend. Returns true if a picture was sent. Never throws.
 */
fun paste_clipboard_image_to_friend(friend_pubkey: String?): Boolean
{
    Log.i(TAG, "PasteOccured...")
    val img = getImageFromClipboard() as BufferedImage?
    if (img != null)
    {
        Log.i(TAG, "PasteOccured...Image")
        try
        {
            Log.i(TAG, "PasteOccured...Image:002")
            Log.i(TAG, "PasteOccured...Image:003:" + friend_pubkey)
            val friend_pubkey_str: String? = friend_pubkey
            if (friend_pubkey_str != null)
            {
                val wanted_full_filename_path: String = TRIFAGlobals.VFS_FILE_DIR + "/" + friend_pubkey_str
                File(wanted_full_filename_path).mkdirs()
                var filename_local_corrected = get_incoming_filetransfer_local_filename("clip.png",
                    friend_pubkey_str)
                filename_local_corrected = "$wanted_full_filename_path/$filename_local_corrected"
                Log.i(TAG, "PasteOccured...Image:004:$filename_local_corrected")
                val f_send = File(filename_local_corrected)
                val res = ImageIO.write(img, "png", f_send)
                Log.i(TAG, "PasteOccured...Image:004:$filename_local_corrected res=$res")
                // send file
                add_outgoing_file(f_send.absoluteFile.parent, f_send.absoluteFile.name, friend_pubkey_str)
                return true
            }
        } catch (e2: Exception)
        {
            e2.printStackTrace()
            Log.i(TAG, "PasteOccured...EE:" + e2.message)
        }
    }
    return false
}

val Int.pxAsDp
    @ReadOnlyComposable
    @Composable
    get() = with(LocalDensity.current) { toFloat().toDp() }

val Dp.DpAsPx
@ReadOnlyComposable
@Composable
get() = LocalDensity.current.density * value
