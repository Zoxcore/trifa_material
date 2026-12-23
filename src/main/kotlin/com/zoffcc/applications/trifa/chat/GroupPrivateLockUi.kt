@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.design.AppTheme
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
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.MaterialTheme as M3Theme
import androidx.compose.material3.Text as M3Text
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.material3.OutlinedTextField as M3OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults as M3OutlinedTextFieldDefaults
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.zoffcc.applications.trifa.HelperGeneric.PeerPubkeyShort
import com.zoffcc.applications.trifa.HelperGeneric.is_peer_self
import com.zoffcc.applications.trifa.lists.ConnectionIndicator
import com.zoffcc.applications.trifa.lists.GroupPeerItem
import com.zoffcc.applications.trifa.lists.GroupPeerItemRoleCircle
import com.zoffcc.applications.trifa.lists.GroupPeerRoleAsStringLong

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
        return PeerPubkeyShort(peer_pubkey)
    }
    return peer_name.take(20)
}

/**
 * Draws the orange line at the left edge of the peer list row of the
 * locked peer. Does nothing for all other rows.
 */
fun Modifier.privateLockLine(is_locked: Boolean): Modifier
{
    if (!is_locked)
    {
        return this
    }
    return this.drawBehind {
        drawRect(color = AppTheme.colors.private_lock.line, size = Size(3.dp.toPx(), size.height))
    }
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
                fontSize = AppTheme.text.caption,
                maxLines = 1
            )
        }
    }
}

/**
 * The orange strip above the input bar of a locked group. It tells with
 * which peer the private chat is and has the Change and Unlock buttons.
 *
 * If the peer is offline the strip turns grey and says that sending is
 * not possible.
 */
@Composable
fun PrivateLockBanner(peer_pubkey: String, peer_name: String?, peer_online: Boolean,
                      onChange: () -> Unit, onUnlock: () -> Unit, flash: Float = 0f)
{
    var banner_color = AppTheme.colors.private_lock.banner_background
    if (!peer_online)
    {
        banner_color = AppTheme.colors.private_lock.offline_banner_background
    }
    // HINT: flash is 0.0 normally and 1.0 at the peak of the "peer switched" blink
    banner_color = lerp(banner_color, AppTheme.colors.private_lock.unlock_button, flash)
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
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(AppTheme.colors.private_lock.line))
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
                tint = AppTheme.colors.chat.private_marker_text,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label_text,
                color = AppTheme.colors.chat.private_marker_text,
                fontFamily = DefaultFont,
                fontSize = AppTheme.text.body_small,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            PrivateLockButton(
                label = "Change",
                icon = Icons.Filled.SwapHoriz,
                background_color = AppTheme.colors.private_lock.change_button_background,
                text_color = AppTheme.colors.chat.private_marker_text,
                border_color = AppTheme.colors.private_lock.banner_border,
                onClick = onChange
            )
            Spacer(modifier = Modifier.width(6.dp))
            PrivateLockButton(
                label = "Unlock",
                icon = Icons.Filled.LockOpen,
                background_color = AppTheme.colors.private_lock.unlock_button,
                text_color = AppTheme.colors.private_lock.unlock_button_text,
                border_color = AppTheme.colors.private_lock.unlock_button_border,
                onClick = onUnlock
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(AppTheme.colors.private_lock.banner_border))
    }
}

/**
 * Puts the peer picker right aligned above the input bar.
 */
private object PrivatePickerPositionProvider : PopupPositionProvider
{
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize,
                                   layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset
    {
        val x = maxOf(0, anchorBounds.right - popupContentSize.width)
        val y = maxOf(0, anchorBounds.top - popupContentSize.height)
        return IntOffset(x, y)
    }
}

/**
 * The peers of a group that can be picked for a private chat: not
 * ourselves, and matching the search text in the name or the public key.
 */
fun private_pick_list(groupId: String, peers: List<GroupPeerItem>, search_text: String): List<GroupPeerItem>
{
    val query = search_text.trim().lowercase()
    val result = mutableListOf<GroupPeerItem>()
    for (peer in peers)
    {
        if (peer.groupID.lowercase() != groupId.lowercase())
        {
            continue
        }
        if (is_peer_self(peer.groupID, peer.pubkey))
        {
            continue
        }
        if (query.isNotEmpty())
        {
            val found = peer.name.lowercase().contains(query) || peer.pubkey.lowercase().contains(query)
            if (!found)
            {
                continue
            }
        }
        result.add(peer)
    }
    // HINT: online peers first, then offline peers. Both groups sorted by name
    return result.sortedWith(compareBy({ it.connectionStatus == 0 }, { it.name.lowercase() }))
}

/**
 * One row of the peer picker. Offline peers are greyed out and can not be
 * picked, because a private message to them can not be sent.
 */
@Composable
fun PrivatePeerPickerRow(peer: GroupPeerItem, is_current: Boolean, onPick: () -> Unit)
{
    val is_online = (peer.connectionStatus != 0)
    val peer_name = peer.name.ifEmpty { PeerPubkeyShort(peer.pubkey) }

    // HINT: the current peer gets a rounded "selected" background like in Material 3 lists
    var row_color = Color.Transparent
    if (is_current)
    {
        row_color = M3Theme.colorScheme.secondaryContainer
    }
    var row_modifier = Modifier.fillMaxWidth().height(56.dp).clip(AppTheme.shapes.dialog).background(row_color)
    if (is_online)
    {
        row_modifier = row_modifier.clickable { onPick() }
    }
    else
    {
        // HINT: offline peers are clearly faded and have a grey background
        row_modifier = row_modifier.alpha(0.55f)
        if (!is_current)
        {
            row_modifier = row_modifier.background(M3Theme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        }
    }
    row_modifier = row_modifier.padding(horizontal = 12.dp)

    var status_text = "Online"
    var status_color = AppTheme.colors.private_lock.notice_text
    var status_weight = FontWeight.SemiBold
    var name_weight = FontWeight.Medium
    if (!is_online)
    {
        status_text = "Offline"
        status_color = M3Theme.colorScheme.onSurfaceVariant
        status_weight = FontWeight.Normal
        name_weight = FontWeight.Normal
    }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = row_modifier)
    {
        // HINT: the same role circle as in the peer list (founder, moderator, ...)
        GroupPeerItemRoleCircle(false, peer, Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f))
        {
            M3Text(
                text = peer_name,
                color = M3Theme.colorScheme.onSurface,
                fontWeight = name_weight,
                style = M3Theme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically)
            {
                M3Text(
                    text = status_text,
                    color = status_color,
                    fontWeight = status_weight,
                    style = M3Theme.typography.bodySmall,
                    maxLines = 1
                )
                M3Text(
                    text = " \u00B7 " + GroupPeerRoleAsStringLong(peer.peerRole) + " \u00B7 " + PeerPubkeyShort(peer.pubkey),
                    color = M3Theme.colorScheme.onSurfaceVariant,
                    style = M3Theme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        // HINT: the same green (TCP) or yellow (UDP) dot as in the peer list
        Spacer(modifier = Modifier.width(8.dp))
        ConnectionIndicator(modifier = Modifier.size(12.dp), isConnected = peer.connectionStatus)
        if (is_current)
        {
            Spacer(modifier = Modifier.width(8.dp))
            M3Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "current private chat peer",
                tint = M3Theme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * A list of the peers of a group with a search field. Picking a peer
 * calls [onPick] with its public key, a click outside calls [onDismiss].
 */
@Composable
fun PrivatePeerPicker(groupId: String, peers: List<GroupPeerItem>, current_pubkey: String,
                      onPick: (String) -> Unit, onDismiss: () -> Unit)
{
    var search_text by remember { mutableStateOf("") }
    val shown_peers = private_pick_list(groupId, peers, search_text)

    Popup(
        popupPositionProvider = PrivatePickerPositionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        M3Surface(
            shape = AppTheme.shapes.sheet,
            color = M3Theme.colorScheme.surface,
            tonalElevation = 3.dp,
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.width(340.dp).padding(16.dp))
            {
                M3Text(
                    text = "Private chat with",
                    color = M3Theme.colorScheme.onSurface,
                    style = M3Theme.typography.titleMedium,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                )
                M3OutlinedTextField(
                    value = search_text,
                    onValueChange = { search_text = it },
                    singleLine = true,
                    shape = CircleShape,
                    placeholder = { M3Text(text = "Search peer") },
                    leadingIcon = {
                        M3Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "search"
                        )
                    },
                    colors = M3OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = M3Theme.colorScheme.primary,
                        unfocusedBorderColor = M3Theme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (shown_peers.isEmpty())
                {
                    M3Text(
                        text = "No other peers",
                        color = M3Theme.colorScheme.onSurfaceVariant,
                        style = M3Theme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                val picker_list_state = rememberLazyListState()
                Box(modifier = Modifier.heightIn(max = 280.dp))
                {
                    LazyColumn(state = picker_list_state, modifier = Modifier.fillMaxWidth().padding(end = 12.dp))
                    {
                        items(items = shown_peers, key = { peer -> peer.pubkey })
                        { peer ->
                            PrivatePeerPickerRow(
                                peer = peer,
                                is_current = (peer.pubkey.uppercase() == current_pubkey.uppercase()),
                                onPick = { onPick(peer.pubkey) }
                            )
                        }
                    }
                    VerticalScrollbar(
                        adapter = rememberScrollbarAdapter(picker_list_state),
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(10.dp)
                    )
                }
            }
        }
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
    var strip_color = AppTheme.colors.private_lock.notice_background
    var text_color = AppTheme.colors.private_lock.notice_text
    if (notice.is_error)
    {
        strip_color = AppTheme.colors.private_lock.error_background
        text_color = AppTheme.colors.private_lock.error_text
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
            fontSize = AppTheme.text.caption,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * A strong orange strip that is shown for a few seconds after the locked
 * peer was switched, so nobody can miss that private messages now go
 * to somebody else.
 */
@Composable
fun PrivateSwitchStrip(text: String)
{
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(AppTheme.colors.private_lock.unlock_button)
            .padding(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.SwapHoriz,
            contentDescription = "private chat peer switched",
            tint = AppTheme.colors.private_lock.unlock_button_text,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = AppTheme.colors.private_lock.unlock_button_text,
            fontFamily = DefaultFont,
            fontWeight = FontWeight.Bold,
            fontSize = AppTheme.text.body,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
