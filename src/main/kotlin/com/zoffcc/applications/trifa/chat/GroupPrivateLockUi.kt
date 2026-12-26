@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

import androidx.compose.foundation.border
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppOutlinedTextField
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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

// HINT: sizes that only this file uses
private val PEER_PICKER_CONNECTION_DOT_SIZE = 12.dp
private val PEER_PICKER_LIST_MAX_HEIGHT = 280.dp
private val PEER_PICKER_ROLE_CIRCLE_SIZE = 22.dp
private val PEER_PICKER_ROW_HEIGHT = 56.dp
private val PEER_PICKER_TONAL_ELEVATION = 3.dp
private val PEER_PICKER_WIDTH = 340.dp
private val PRIVATE_LOCK_BANNER_BORDER_HEIGHT = 1.dp
private val PRIVATE_LOCK_BAR_MIN_HEIGHT = 44.dp
private val PRIVATE_LOCK_CHIP_CORNER_RADIUS = 14.dp
private val PRIVATE_LOCK_CHIP_HEIGHT = 28.dp
private val PRIVATE_LOCK_NOTICE_HEIGHT = 32.dp
private val PRIVATE_LOCK_SIDE_LINE_WIDTH = 2.dp
private val PRIVATE_LOCK_TOP_LINE_HEIGHT = 2.dp
private val PRIVATE_LOCK_UNLOCK_BAR_HEIGHT = 40.dp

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
 * Draws an orange line around the peer list row of the locked peer.
 * Does nothing for all other rows.
 * HINT: the line follows the round corners of a list row. A straight
 *       line at the left edge would be cut off by them.
 */
fun Modifier.privateLockLine(is_locked: Boolean): Modifier
{
    if (!is_locked)
    {
        return this
    }
    return this.border(PRIVATE_LOCK_SIDE_LINE_WIDTH, AppTheme.colors.private_lock.line, AppTheme.shapes.large)
}

/**
 * A small round button with an icon and a label, used in the lock banner.
 */
@Composable
fun PrivateLockButton(label: String, icon: ImageVector, background_color: Color,
                      text_color: Color, border_color: Color, onClick: () -> Unit)
{
    val chip_shape = RoundedCornerShape(PRIVATE_LOCK_CHIP_CORNER_RADIUS)
    Surface(
        shape = chip_shape,
        color = background_color,
        border = BorderStroke(AppTheme.sizes.border_thin, border_color),
        // HINT: clip before clickable, so that the highlight under the mouse is round too
        modifier = Modifier.height(PRIVATE_LOCK_CHIP_HEIGHT).clip(chip_shape).clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = AppTheme.spacing.small_plus)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = text_color,
                modifier = Modifier.size(AppTheme.sizes.icon_small)
            )
            Spacer(modifier = Modifier.width(AppTheme.spacing.extra_small_plus))
            AppText(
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
            append(i18n("ui.lock.private_chat_with") + " ")
        }
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = recipient_color))
        {
            append(recipient_text)
        }
        if (!peer_online)
        {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
            {
                append(" " + i18n("ui.lock.peer_offline"))
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth())
    {
        Box(modifier = Modifier.fillMaxWidth().height(PRIVATE_LOCK_TOP_LINE_HEIGHT).background(AppTheme.colors.private_lock.line))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PRIVATE_LOCK_BAR_MIN_HEIGHT)
                .background(banner_color)
                .padding(horizontal = AppTheme.spacing.medium, vertical = AppTheme.spacing.small_minus)
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "private chat is locked",
                tint = AppTheme.colors.chat.private_marker_text,
                modifier = Modifier.size(AppTheme.sizes.icon_medium)
            )
            Spacer(modifier = Modifier.width(AppTheme.spacing.small))
            AppText(
                text = label_text,
                color = AppTheme.colors.chat.private_marker_text,
                fontFamily = DefaultFont,
                fontSize = AppTheme.text.body_small,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(AppTheme.spacing.small))
            PrivateLockButton(
                label = i18n("ui.lock.change"),
                icon = Icons.Filled.SwapHoriz,
                background_color = AppTheme.colors.private_lock.change_button_background,
                text_color = AppTheme.colors.chat.private_marker_text,
                border_color = AppTheme.colors.private_lock.banner_border,
                onClick = onChange
            )
            Spacer(modifier = Modifier.width(AppTheme.spacing.small_minus))
            PrivateLockButton(
                label = i18n("ui.lock.unlock"),
                icon = Icons.Filled.LockOpen,
                background_color = AppTheme.colors.private_lock.unlock_button,
                text_color = AppTheme.colors.private_lock.unlock_button_text,
                border_color = AppTheme.colors.private_lock.unlock_button_border,
                onClick = onUnlock
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(PRIVATE_LOCK_BANNER_BORDER_HEIGHT).background(AppTheme.colors.private_lock.banner_border))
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
        row_color = MaterialTheme.colorScheme.secondaryContainer
    }
    var row_modifier = Modifier.fillMaxWidth().height(PEER_PICKER_ROW_HEIGHT).clip(AppTheme.shapes.dialog).background(row_color)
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
            row_modifier = row_modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        }
    }
    row_modifier = row_modifier.padding(horizontal = AppTheme.spacing.medium)

    var status_text = i18n("ui.lock.online")
    var status_color = AppTheme.colors.private_lock.notice_text
    var status_weight = FontWeight.SemiBold
    var name_weight = FontWeight.Medium
    if (!is_online)
    {
        status_text = i18n("ui.lock.offline")
        status_color = MaterialTheme.colorScheme.onSurfaceVariant
        status_weight = FontWeight.Normal
        name_weight = FontWeight.Normal
    }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = row_modifier)
    {
        // HINT: the same role circle as in the peer list (founder, moderator, ...)
        GroupPeerItemRoleCircle(false, peer, Modifier.size(PEER_PICKER_ROLE_CIRCLE_SIZE))
        Spacer(modifier = Modifier.width(AppTheme.spacing.medium))
        Column(modifier = Modifier.weight(1f))
        {
            AppText(
                text = peer_name,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = name_weight,
                style = AppTheme.type.body_large,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically)
            {
                AppText(
                    text = status_text,
                    color = status_color,
                    fontWeight = status_weight,
                    style = AppTheme.type.body_small,
                    maxLines = 1
                )
                AppText(
                    text = " \u00B7 " + GroupPeerRoleAsStringLong(peer.peerRole) + " \u00B7 " + PeerPubkeyShort(peer.pubkey),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = AppTheme.type.body_small,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        // HINT: the same green (TCP) or yellow (UDP) dot as in the peer list
        Spacer(modifier = Modifier.width(AppTheme.spacing.small))
        ConnectionIndicator(modifier = Modifier.size(PEER_PICKER_CONNECTION_DOT_SIZE), isConnected = peer.connectionStatus)
        if (is_current)
        {
            Spacer(modifier = Modifier.width(AppTheme.spacing.small))
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "current private chat peer",
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(AppTheme.sizes.icon_large)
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
        Surface(
            shape = AppTheme.shapes.sheet,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = PEER_PICKER_TONAL_ELEVATION,
            shadowElevation = AppTheme.sizes.elevation_popup
        ) {
            Column(modifier = Modifier.width(PEER_PICKER_WIDTH).padding(AppTheme.spacing.large))
            {
                AppText(
                    text = i18n("ui.lock.private_chat_with"),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = AppTheme.type.subtitle,
                    modifier = Modifier.padding(start = AppTheme.spacing.extra_small, bottom = AppTheme.spacing.medium)
                )
                AppOutlinedTextField(
                    value = search_text,
                    onValueChange = { search_text = it },
                    singleLine = true,
                    shape = CircleShape,
                    placeholder = { AppText(text = i18n("ui.lock.search_peer")) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "search"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(AppTheme.spacing.small))
                if (shown_peers.isEmpty())
                {
                    AppText(
                        text = i18n("ui.lock.no_other_peers"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = AppTheme.type.body,
                        modifier = Modifier.padding(AppTheme.spacing.medium)
                    )
                }
                val picker_list_state = rememberLazyListState()
                Box(modifier = Modifier.heightIn(max = PEER_PICKER_LIST_MAX_HEIGHT))
                {
                    LazyColumn(state = picker_list_state, modifier = Modifier.fillMaxWidth().padding(end = AppTheme.spacing.medium))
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
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(AppTheme.sizes.scrollbar_width)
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
            .height(PRIVATE_LOCK_NOTICE_HEIGHT)
            .background(strip_color)
            .padding(horizontal = AppTheme.spacing.medium)
    ) {
        Icon(
            imageVector = Icons.Filled.LockOpen,
            contentDescription = "private chat is unlocked",
            tint = text_color,
            modifier = Modifier.size(AppTheme.sizes.icon_small)
        )
        Spacer(modifier = Modifier.width(AppTheme.spacing.small))
        AppText(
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
            .height(PRIVATE_LOCK_UNLOCK_BAR_HEIGHT)
            .background(AppTheme.colors.private_lock.unlock_button)
            .padding(horizontal = AppTheme.spacing.medium)
    ) {
        Icon(
            imageVector = Icons.Filled.SwapHoriz,
            contentDescription = "private chat peer switched",
            tint = AppTheme.colors.private_lock.unlock_button_text,
            modifier = Modifier.size(AppTheme.sizes.icon_large)
        )
        Spacer(modifier = Modifier.width(AppTheme.spacing.small))
        AppText(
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
