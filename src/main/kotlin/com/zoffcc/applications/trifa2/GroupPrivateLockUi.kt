@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoffcc.applications.trifa.HelperGeneric.PubkeyShort
import org.briarproject.briar.desktop.contact.GroupPeerItem

// ---------------------------------------------------------------------------
// The pieces of the private chat lock that are drawn above the input bar.
// ---------------------------------------------------------------------------

/**
 * Find the peer with this public key in the peer list of this group.
 * Returns null if the group or the key is missing or the peer is not in
 * the list (for example because it is not loaded yet).
 */
fun find_group_peer(peers: List<GroupPeerItem>, groupId: String?, peer_pubkey: String?): GroupPeerItem?
{
    if ((groupId == null) || (peer_pubkey == null))
    {
        return null
    }
    return peers.firstOrNull {
        (it.groupID.lowercase() == groupId.lowercase()) && (it.pubkey.uppercase() == peer_pubkey.uppercase())
    }
}

/**
 * A short name for the placeholder of the input bar: the peer name, or the
 * short public key if the name is not known.
 */
fun private_lock_short_name(peer_pubkey: String, peer_name: String?): String
{
    if (peer_name.isNullOrEmpty())
    {
        return PubkeyShort(peer_pubkey)
    }
    return peer_name.take(20)
}

/**
 * A small round button with an icon and a label, used in the lock banner.
 */
@Composable
fun PrivateLockButton(label: String, icon: ImageVector, background_color: Color,
                      text_color: Color, border_color: Color, onClick: () -> Unit)
{
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = background_color,
        border = BorderStroke(1.dp, border_color),
        modifier = Modifier.height(28.dp).clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = text_color,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                color = text_color,
                fontFamily = DefaultFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1
            )
        }
    }
}

/**
 * The orange strip above the input bar of a locked group. It tells with
 * which peer the private chat is and has the Unlock button.
 *
 * If the peer is offline the strip turns grey and says that sending is
 * not possible.
 */
@Composable
fun PrivateLockBanner(peer_pubkey: String, peer_name: String?, peer_online: Boolean, onUnlock: () -> Unit)
{
    var banner_color = ChatColorsConfig.PRIVATE_LOCK_BANNER_BACKGROUND
    if (!peer_online)
    {
        banner_color = ChatColorsConfig.PRIVATE_LOCK_OFFLINE_BANNER_BACKGROUND
    }
    val recipient_text = private_recipient_text(true, peer_pubkey, peer_name)
    val recipient_color = private_recipient_color(true, peer_pubkey)
    val label_text = buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
        {
            append("Private chat with ")
        }
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = recipient_color))
        {
            append(recipient_text)
        }
        if (!peer_online)
        {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
            {
                append(" is offline. Cannot send.")
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth())
    {
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(ChatColorsConfig.PRIVATE_LOCK_LINE))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .background(banner_color)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "private chat is locked",
                tint = ChatColorsConfig.NGC_PRIVATE_MARKER_TEXT,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label_text,
                color = ChatColorsConfig.NGC_PRIVATE_MARKER_TEXT,
                fontFamily = DefaultFont,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            PrivateLockButton(
                label = "Unlock",
                icon = Icons.Filled.LockOpen,
                background_color = ChatColorsConfig.PRIVATE_LOCK_UNLOCK_BUTTON,
                text_color = ChatColorsConfig.PRIVATE_LOCK_UNLOCK_BUTTON_TEXT,
                border_color = ChatColorsConfig.PRIVATE_LOCK_UNLOCK_BUTTON_BORDER,
                onClick = onUnlock
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(ChatColorsConfig.PRIVATE_LOCK_BANNER_BORDER))
    }
}

/**
 * A one line strip above the input bar that tells what just happened to
 * the lock, for example "Unlocked. Messages go to the whole group again".
 * It is green, or red if the lock opened by itself.
 */
@Composable
fun PrivateLockNoticeStrip(notice: PrivateLockNotice)
{
    var strip_color = ChatColorsConfig.PRIVATE_LOCK_NOTICE_BACKGROUND
    var text_color = ChatColorsConfig.PRIVATE_LOCK_NOTICE_TEXT
    if (notice.is_error)
    {
        strip_color = ChatColorsConfig.PRIVATE_LOCK_ERROR_BACKGROUND
        text_color = ChatColorsConfig.PRIVATE_LOCK_ERROR_TEXT
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .background(strip_color)
            .padding(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.LockOpen,
            contentDescription = "private chat is unlocked",
            tint = text_color,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = notice.text,
            color = text_color,
            fontFamily = DefaultFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
