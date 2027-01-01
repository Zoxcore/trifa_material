@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection", "PackageDirectoryMismatch")

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppLazyImage
import com.zoffcc.applications.trifa.design.components.picture_cache_key
import androidx.compose.material.icons.filled.Downloading
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.trifa.ui.ConfirmDialog
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Attachment
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.HelperFiletransfer.byteCountToDisplaySize
import com.zoffcc.applications.trifa.HelperGeneric.PeerPubkeyShort
import com.zoffcc.applications.trifa.HelperGroup
import com.zoffcc.applications.trifa.HelperOSFile.show_containing_dir_in_explorer
import com.zoffcc.applications.trifa.HelperOSFile.show_file_in_explorer_or_open
import com.zoffcc.applications.trifa.ToxVars
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.zoffcc.applications.trifa.ui.Tooltip

// HINT: sizes that only this file uses
private val FILE_CANCEL_BUTTON_SIZE = 22.dp
private val FILE_PROGRESS_BAR_HEIGHT = 4.dp
private val FILE_TILE_CORNER_RADIUS = 10.dp
private val PRIVATE_MARKER_DOT_SIZE = 12.dp
private val PRIVATE_RECIPIENT_NAME_MAX_WIDTH = 220.dp

// ---------------------------------------------------------------------------
// Small pieces that are drawn inside a chat bubble.
// ---------------------------------------------------------------------------

/**
 * A small label that tells the role of a group member: i18n("ui.role.founder") or
 * i18n("ui.role.moderator"). For every other role nothing is drawn.
 */
@Composable
fun RoleBadge(peer_role: Int, ui_scale: Float)
{
    var label = ""
    var icon = Icons.Filled.Star
    var back_color = Color.Transparent
    var text_color = AppTheme.colors.file.extension_text

    if (peer_role == ToxVars.Tox_Group_Role.TOX_GROUP_ROLE_FOUNDER.value)
    {
        label = i18n("ui.role.founder")
        icon = Icons.Filled.Star
        back_color = AppTheme.colors.roles.founder_badge_background
        text_color = AppTheme.colors.roles.founder_badge_text
    }
    else if (peer_role == ToxVars.Tox_Group_Role.TOX_GROUP_ROLE_MODERATOR.value)
    {
        label = i18n("ui.role.moderator")
        icon = Icons.Filled.Security
        back_color = AppTheme.colors.roles.moderator_badge_background
        text_color = AppTheme.colors.roles.moderator_badge_text
    }
    else
    {
        return
    }

    Row(
        modifier = Modifier
            .background(back_color, CircleShape)
            .padding(horizontal = AppTheme.spacing.small * ui_scale, vertical = AppTheme.spacing.hairline * ui_scale),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = text_color,
            modifier = Modifier.size(AppTheme.sizes.icon_tiny * ui_scale)
        )
        Spacer(modifier = Modifier.width(AppTheme.spacing.extra_small * ui_scale))
        AppText(
            text = label,
            color = text_color,
            fontFamily = DefaultFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = AppTheme.text.small * ui_scale
        )
    }
}

/**
 * The orange dot with the word i18n("ui.bubble.private"). It marks a group message that was
 * sent to one peer only.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PrivateMarker(ui_scale: Float)
{
    Tooltip(text = i18n("ui.bubble.private_message")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(PRIVATE_MARKER_DOT_SIZE * ui_scale)
                    .border(AppTheme.sizes.border_thin, AppTheme.colors.base.outline, CircleShape)
                    .background(AppTheme.colors.chat.private_marker, CircleShape)
            )
            Spacer(modifier = Modifier.width(AppTheme.spacing.extra_small_plus * ui_scale))
            AppText(
                text = i18n("ui.bubble.private"),
                color = AppTheme.colors.chat.private_marker_text,
                fontFamily = DefaultFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = AppTheme.text.small * ui_scale
            )
        }
    }
}

/**
 * The text after "Private ->". Every private message must name its
 * recipient, so this never returns an empty text:
 * - received message: i18n("ui.bubble.you")
 * - sent message: "name / KEY", or only the short key if the name is unknown
 * - sent message without a stored key: i18n("ui.bubble.unknown_peer")
 */
fun private_recipient_text(isMyMessage: Boolean, recipient_pubkey: String?, peer_name: String?): String
{
    if (!isMyMessage)
    {
        return i18n("ui.bubble.you")
    }
    if (recipient_pubkey.isNullOrEmpty())
    {
        return i18n("ui.bubble.unknown_peer")
    }
    val short_key = PeerPubkeyShort(recipient_pubkey)
    if (peer_name.isNullOrEmpty())
    {
        return short_key
    }
    return peer_name + " / " + short_key
}

/**
 * The last name this peer used in this group, taken from the saved
 * messages. Returns null if there is none. Reads the database, so only
 * call it from a background thread.
 */
fun private_recipient_find_name(groupId: String, recipient_pubkey: String?): String?
{
    if (recipient_pubkey.isNullOrEmpty())
    {
        return null
    }
    try
    {
        return HelperGroup.group_get_last_know_peername(groupId, recipient_pubkey)
    }
    catch(_: Exception)
    {
        return null
    }
}

/**
 * The color of the recipient name. A known peer gets the same color as in
 * the sender line, everything else gets the color of the i18n("ui.bubble.private") label.
 */
fun private_recipient_color(isMyMessage: Boolean, recipient_pubkey: String?): Color
{
    if (!isMyMessage || recipient_pubkey.isNullOrEmpty())
    {
        return AppTheme.colors.chat.private_marker_text
    }
    return peer_name_color(recipient_pubkey)
}

/**
 * An arrow and the name of the peer that gets a private message. It is
 * drawn on every private message, because the reader must always see who
 * can read it. The name is looked up in the background, until then the
 * short key is shown.
 */
@Composable
fun PrivateRecipient(groupmessage: UIGroupMessage, isMyMessage: Boolean, ui_scale: Float)
{
    val recipient_pubkey = groupmessage.sent_privately_to_tox_group_peer_pubkey
    val peer_name by produceState<String?>(initialValue = null, groupmessage.groupId, recipient_pubkey, isMyMessage)
    {
        if (isMyMessage)
        {
            value = withContext(Dispatchers.IO)
            {
                private_recipient_find_name(groupmessage.groupId, recipient_pubkey)
            }
        }
    }
    val name_color = private_recipient_color(isMyMessage, recipient_pubkey)
    val name_modifier = Modifier.widthIn(max = PRIVATE_RECIPIENT_NAME_MAX_WIDTH * ui_scale)
    Row(verticalAlignment = Alignment.CenterVertically)
    {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = "sent privately to",
            tint = AppTheme.colors.chat.private_marker_text,
            modifier = Modifier.size(AppTheme.sizes.icon_tiny * ui_scale)
        )
        Spacer(modifier = Modifier.width(AppTheme.spacing.extra_small * ui_scale))
        NameTag(
            name = private_recipient_text(isMyMessage, recipient_pubkey, peer_name),
            color = name_color,
            font_size = AppTheme.text.small * ui_scale,
            ui_scale = ui_scale,
            modifier = name_modifier,
            max_lines = 1
        )
    }
}

/**
 * The name of a file for the file card. Uses the real file name when the
 * path is known, otherwise the [fallback] text of the message.
 */
fun file_card_name(fullpath: String?, fallback: String): String
{
    if (fullpath != null)
    {
        try
        {
            val name = File(fullpath).name
            if (name.isNotEmpty())
            {
                return name
            }
        }
        catch(e: Exception)
        {
            IgnoredErrors.log("ChatBubbleParts.kt:file_card_name", e)
        }
    }
    return fallback
}

/**
 * The file extension in capital letters, at most 4 characters.
 * Files without an extension get "FILE".
 */
fun file_card_extension(file_name: String): String
{
    val dot = file_name.lastIndexOf('.')
    if ((dot < 0) || (dot == (file_name.length - 1)))
    {
        return "FILE"
    }
    return file_name.substring(dot + 1).uppercase().take(4)
}

/**
 * The size of a file on disk as text, for example "1.8 MB".
 * Returns an empty text when the file can not be read.
 */
fun file_card_size_text(fullpath: String?): String
{
    if (fullpath == null)
    {
        return ""
    }
    try
    {
        return byteCountToDisplaySize(File(fullpath).length())
    }
    catch(e: Exception)
    {
        IgnoredErrors.log("ChatBubbleParts.kt:file_card_size_text", e)
    }
    return ""
}

/**
 * The small square tile on the left of a file card. It shows the file
 * extension, or a broken image icon when the file is not available.
 */
@Composable
fun FileExtensionTile(extension: String, is_missing: Boolean, ui_scale: Float)
{
    var tile_color = AppTheme.colors.file.tile_background
    if (is_missing)
    {
        tile_color = AppTheme.colors.file.error_background
    }
    Box(
        modifier = Modifier
            .size(AppTheme.sizes.file_card_tile_size * ui_scale)
            .background(tile_color, RoundedCornerShape(FILE_TILE_CORNER_RADIUS * ui_scale)),
        contentAlignment = Alignment.Center
    ) {
        if (is_missing)
        {
            Icon(
                imageVector = Icons.Filled.BrokenImage,
                contentDescription = i18n("ui.file.not_available"),
                tint = AppTheme.colors.file.error_text,
                modifier = Modifier.size(AppTheme.sizes.icon_medium_plus * ui_scale)
            )
        }
        else
        {
            AppText(
                text = extension,
                color = AppTheme.colors.file.tile_text,
                fontFamily = DefaultFont,
                fontWeight = FontWeight.Bold,
                fontSize = AppTheme.text.very_small * ui_scale,
                maxLines = 1
            )
        }
    }
}

/**
 * The card for a file inside a bubble: extension tile, file name and a
 * second line with a short status.
 *
 * [progress] is 0..1 while a transfer is running. A value below 0 hides the
 * progress bar. [on_click] opens the file, [on_long_click] shows its folder.
 * [on_cancel] adds a round cancel button on the right.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileCard(file_name: String,
             sub_text: String,
             ui_scale: Float,
             sub_color: Color = AppTheme.colors.chat.time_text,
             is_missing: Boolean = false,
             progress: Float = -1f,
             on_click: (() -> Unit)? = null,
             on_long_click: (() -> Unit)? = null,
             on_cancel: (() -> Unit)? = null)
{
    var click_modifier: Modifier = Modifier
    if (on_click != null)
    {
        click_modifier = Modifier.combinedClickable(
            onClick = {
                on_click()
            },
            onLongClick = {
                if (on_long_click != null)
                {
                    on_long_click()
                }
            }
        )
    }

    Row(
        modifier = Modifier
            .width(AppTheme.sizes.file_card_width * ui_scale)
            .then(click_modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FileExtensionTile(file_card_extension(file_name), is_missing, ui_scale)
        Spacer(modifier = Modifier.width(AppTheme.spacing.small_plus * ui_scale))
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = with_search_marks(AnnotatedString(file_name)),
                fontFamily = DefaultFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = AppTheme.text.body_small * ui_scale,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AppText(
                text = sub_text,
                fontFamily = DefaultFont,
                fontSize = AppTheme.text.small * ui_scale,
                color = sub_color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (progress >= 0f)
            {
                Spacer(modifier = Modifier.height(AppTheme.spacing.extra_small * ui_scale))
                LinearProgressIndicator(
                    progress = {
                        progress
                    },
                    color = AppTheme.colors.audio.accent,
                    trackColor = AppTheme.colors.file.progress_track,
                    strokeCap = StrokeCap.Round,
                    drawStopIndicator = {},
                    modifier = Modifier.fillMaxWidth().height(FILE_PROGRESS_BAR_HEIGHT * ui_scale)
                )
            }
        }
        if (on_cancel != null)
        {
            Spacer(modifier = Modifier.width(AppTheme.spacing.small * ui_scale))
            Surface(
                shape = CircleShape,
                color = AppTheme.colors.file.card_background,
                border = BorderStroke(AppTheme.sizes.border_thin, AppTheme.colors.file.card_border),
                modifier = Modifier
                    .size(FILE_CANCEL_BUTTON_SIZE * ui_scale)
                    .clickable {
                        on_cancel()
                    }
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "cancel",
                    tint = AppTheme.colors.file.error_text,
                    modifier = Modifier.padding(AppTheme.spacing.extra_small_plus * ui_scale)
                )
            }
        }
        else if ((on_click != null) && !is_missing)
        {
            Spacer(modifier = Modifier.width(AppTheme.spacing.small * ui_scale))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "open",
                tint = AppTheme.colors.chat.time_text,
                modifier = Modifier.size(AppTheme.sizes.icon_medium * ui_scale)
            )
        }
    }
}

/**
 * A finished file as a card. When [fullpath] is null the file is not
 * available and the card says so.
 */
@Composable
fun FinishedFileCard(fullpath: String?, fallback_name: String, ui_scale: Float)
{
    val name = file_card_name(fullpath, fallback_name)
    if (fullpath == null)
    {
        FileCard(
            file_name = name,
            sub_text = i18n("ui.file.not_available"),
            ui_scale = ui_scale,
            sub_color = AppTheme.colors.file.error_text,
            is_missing = true
        )
        return
    }

    var sub_text = file_card_extension(name) + " \u00B7 " + i18n("ui.file.click_to_open")
    val size_text = file_card_size_text(fullpath)
    if (size_text.isNotEmpty())
    {
        sub_text = size_text + " \u00B7 " + sub_text
    }
    FileCard(
        file_name = name,
        sub_text = sub_text,
        ui_scale = ui_scale,
        on_click = {
            show_file_in_explorer_or_open(fullpath)
        },
        on_long_click = {
            show_containing_dir_in_explorer(fullpath)
        }
    )
}

/**
 * A pill shaped button under a file card. A [filled] button has a solid
 * [color], the other one only an outline in that color.
 */
@Composable
fun FileActionButton(label: String,
                     icon: ImageVector,
                     color: Color,
                     filled: Boolean,
                     ui_scale: Float,
                     on_click: () -> Unit)
{
    var content_color = color
    var back_color = Color.Transparent
    var border: BorderStroke? = BorderStroke(AppTheme.sizes.border_thin, color)
    if (filled)
    {
        content_color = AppTheme.colors.file.button_text
        back_color = color
        border = null
    }
    Surface(
        shape = CircleShape,
        color = back_color,
        border = border,
        modifier = Modifier.clickable {
            on_click()
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppTheme.spacing.medium_plus * ui_scale, vertical = AppTheme.spacing.small_minus * ui_scale),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = content_color,
                modifier = Modifier.size(AppTheme.sizes.icon_small * ui_scale)
            )
            Spacer(modifier = Modifier.width(AppTheme.spacing.small_minus * ui_scale))
            AppText(
                text = label,
                color = content_color,
                fontFamily = DefaultFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = AppTheme.text.caption * ui_scale
            )
        }
    }
}

/**
 * An outgoing file that waits for the user: a file card with the buttons
 * i18n("ui.file.send") and i18n("ui.cancel") below it.
 */
@Composable
fun WaitingFileCard(fullpath: String,
                    fallback_name: String,
                    ui_scale: Float,
                    on_start: () -> Unit,
                    on_cancel: () -> Unit)
{
    var sub_text = i18n("ui.file.waiting")
    val size_text = file_card_size_text(fullpath)
    if (size_text.isNotEmpty())
    {
        sub_text = size_text + " \u00B7 " + sub_text
    }
    Column {
        FileCard(
            file_name = file_card_name(fullpath, fallback_name),
            sub_text = sub_text,
            ui_scale = ui_scale
        )
        Spacer(modifier = Modifier.height(AppTheme.spacing.small * ui_scale))
        Row {
            FileActionButton(i18n("ui.file.send"), Icons.Filled.Check, AppTheme.colors.file.send_button, true, ui_scale, on_start)
            Spacer(modifier = Modifier.width(AppTheme.spacing.small * ui_scale))
            FileActionButton(i18n("ui.cancel"), Icons.Filled.Close, AppTheme.colors.file.cancel_button, false, ui_scale, on_cancel)
        }
    }
}

/**
 * A file that is being sent or received: a file card with the percent,
 * the speed and the size, a progress bar and a cancel button.
 */
@Composable
fun TransferFileCard(file_name: String,
                     filesize: Long,
                     currentfilepos: Long,
                     speed_text: String,
                     ui_scale: Float,
                     on_cancel: () -> Unit)
{
    var progress = 0.0f
    if (filesize > 0L)
    {
        progress = currentfilepos.toFloat() / filesize.toFloat()
    }
    if (progress.isNaN() || (progress < 0f))
    {
        progress = 0.0f
    }
    if (progress > 1f)
    {
        progress = 1f
    }

    var sub_text = (progress * 100.0f).toInt().toString() + "% \u00B7 " + speed_text
    try
    {
        sub_text = sub_text + " \u00B7 " + byteCountToDisplaySize(filesize)
    }
    catch(e: Exception)
    {
        IgnoredErrors.log("ChatBubbleParts.kt:TransferFileCard", e)
    }
    FileCard(
        file_name = file_name,
        sub_text = sub_text,
        ui_scale = ui_scale,
        progress = progress,
        on_cancel = on_cancel
    )
}

private val FILETRANSFER_SMALL_ICON_SIZE = 16.dp
// HINT: pictures in a bubble are shown small, they are kept in memory with at most this many pixels per side
private const val CHAT_PICTURE_MAX_SIDE = 512

/**
 * What a chat bubble shows for a file: the picture itself, or [icon]
 * for a file that is not a picture, or a "broken image" icon when
 * [fullpath] is null.
 *
 * A click opens the file, a long click shows its directory.
 * [small_icons] draws the paperclip and the broken image icon small
 * (the friend chat does this).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun show_filetransfer_image(ui_scale: Float,
                            clickable: Boolean = false,
                            icon: ImageVector? = null,
                            tint: Color = MaterialTheme.colorScheme.primary,
                            fullpath: String? = null,
                            description: String = "failed",
                            small_icons: Boolean = false)
{
    val isPaperclip = (icon == Icons.Default.Attachment)
    val isBrokenImage = (fullpath == null)
    var imgSize = AppTheme.sizes.image_preview_size.dp * ui_scale
    if (small_icons && (isPaperclip || isBrokenImage))
    {
        imgSize = FILETRANSFER_SMALL_ICON_SIZE
    }
    if (fullpath == null) {
        Icon(
            modifier = Modifier.size(imgSize),
            imageVector = Icons.Default.BrokenImage,
            contentDescription = description,
            tint = tint
        )
    } else if (icon != null) {
        Icon(
            modifier = Modifier.size(imgSize).combinedClickable(
                onClick = { show_file_in_explorer_or_open(fullpath) },
                onLongClick = { show_containing_dir_in_explorer(fullpath) }),
            imageVector = icon,
            contentDescription = description,
            tint = tint
        )
    } else
    {
        val picture_file = File(fullpath)
        AppLazyImage(
            cache_key = picture_cache_key(picture_file, CHAT_PICTURE_MAX_SIDE),
            max_side = CHAT_PICTURE_MAX_SIDE,
            load_encoded = { picture_file.readBytes() },
            contentDescription = description,
            placeholder = {
                // HINT: the loading icon only fills part of the reserved space
                Box(modifier = Modifier.size(imgSize), contentAlignment = Alignment.Center)
                {
                    Icon(
                        modifier = Modifier.fillMaxSize(AppTheme.sizes.image_placeholder_scale),
                        imageVector = Icons.Default.Downloading,
                        contentDescription = "loading ...",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            },
            modifier = Modifier.size(imgSize).clip(RoundedCornerShape(AppTheme.sizes.image_preview_corner_radius)).combinedClickable(
                onClick = {
                    if (clickable)
                    {
                        show_file_in_explorer_or_open(fullpath)
                    }
                },
                onLongClick = {
                    if (clickable)
                    {
                        show_containing_dir_in_explorer(fullpath)
                    }
                }))
    }
}

private val DELETE_MESSAGE_DIALOG_CONTENT_SPACING = 12.dp
private const val MESSAGE_ACTION_BAR_ANIMATION_SCALE = 0.9f

/**
 * Asks if a message should really be deleted and shows the start of its text.
 */
@Composable
fun DeleteMessageDialog(message_text: String, onConfirm: () -> Unit, onDismiss: () -> Unit)
{
    ConfirmDialog(
        title = i18n("ui.bubble.delete_title"),
        question = i18n("ui.bubble.delete_question"),
        confirm_label = i18n("ui.delete"),
        destructive = true,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        content_spacing = DELETE_MESSAGE_DIALOG_CONTENT_SPACING
    ) {
        Surface(
            shape = AppTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = androidx.compose.ui.Modifier.fillMaxWidth()
        ) {
            AppText(
                text = message_text.ifBlank { i18n("ui.bubble.empty_message") },
                style = AppTheme.type.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = androidx.compose.ui.Modifier.padding(AppTheme.spacing.medium),
                maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * floating hover action bar.
 * It is a child of the full-width message row Box, NOT of the message bubble,
 * so it is never clipped by a short bubble. PlaceMessageActionBar() finds the
 * right place for it, beside the bubble in [bubble_place].
 * [onHoverChanged] tells if the mouse is over the bar.
 */
@Composable
fun BoxScope.HoverMessageActionBar(visible: Boolean,
                                   ui_scale: Float,
                                   isMyMessage: Boolean,
                                   bubble_place: PlaceOnScreen,
                                   emojis: ActionBarEmojis?,
                                   onHoverChanged: (Boolean) -> Unit,
                                   onEmojiSelected: (String) -> Unit,
                                   onMoreEmojisSelected: () -> Unit,
                                   onCopySelected: () -> Unit,
                                   onReplySelected: () -> Unit,
                                   onEditSelected: (() -> Unit)?,
                                   onDeleteSelected: () -> Unit,
                                   onDismiss: () -> Unit)
{
    PlaceMessageActionBar(isMyMessage = isMyMessage, bubble_place = bubble_place) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn() + scaleIn(initialScale = MESSAGE_ACTION_BAR_ANIMATION_SCALE),
            exit = fadeOut() + scaleOut(targetScale = MESSAGE_ACTION_BAR_ANIMATION_SCALE)
        ) {
            HoverWatcher(onHoverChanged = onHoverChanged) {
                MessageActionBar(
                    ui_scale = ui_scale,
                    isMyMessage = isMyMessage,
                    emojis = emojis,
                    onEmojiSelected = onEmojiSelected,
                    onMoreEmojisSelected = onMoreEmojisSelected,
                    onCopySelected = onCopySelected,
                    onReplySelected = onReplySelected,
                    onEditSelected = onEditSelected,
                    onDeleteSelected = onDeleteSelected,
                    onDismiss = onDismiss
                )
            }
        }
    }
}
