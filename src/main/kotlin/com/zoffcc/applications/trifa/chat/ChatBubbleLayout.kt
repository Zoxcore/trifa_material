@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.zoffcc.applications.trifa.design.components.AppText
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoffcc.applications.trifa.HelperFiletransfer.byteCountToDisplaySize
import com.zoffcc.applications.trifa.HelperFiletransfer.check_filename_is_audio
import com.zoffcc.applications.trifa.HelperFiletransfer.check_filename_is_image
import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.ui.Tooltip
import com.zoffcc.applications.trifa.ui.show_open_link_dialog
import org.nibor.autolink.LinkExtractor
import org.nibor.autolink.LinkType
import java.io.File
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

/*
 * What a chat bubble of a friend chat and a chat bubble of a group share.
 * These functions only draw, they do not know what a friend or a group is.
 *
 *     ChatBubbleLayout      the frame: avatar, bubble, time line, hover
 *                           action bar and the "delete?" dialog
 *     SenderNameText        the colored name of the sender
 *     MessageTextWithLinks  the text of a message, links can be clicked
 *     MessageTimeText       the small time with a tooltip
 *     FinishedFileView      a file that is on disk: picture, voice message
 *                           or file card
 *
 * ChatMessage.kt and GroupChatMessage.kt fill the frame.
 */

private val BUBBLE_PADDING_HORIZONTAL = 10.dp
private val BUBBLE_PADDING_VERTICAL = 5.dp
// HINT: the sender name is this much smaller than the message text
private const val SENDER_NAME_SIZE_DIVISOR = 1.285f
// HINT: the pill behind a name (only in looks that have chat.sender_name_on_pill)
private val NAME_PILL_INNER_PADDING = 6.dp
private val NAME_PILL_OUTER_PADDING = 1.dp

/** The user can react to this message with [emojis], but only if [can_react] says yes. */
class BubbleReactions(val emojis: ActionBarEmojis, val can_react: () -> Boolean, val onReact: (String) -> Unit)

/**
 * Draws one message: [avatar] on the left of a message of somebody else,
 * then the bubble with [content] and below it [time_line].
 *
 * While the mouse is over the message a small action bar is shown. It
 * calls [onEmoji], [onReply] and [onDelete] ([onDelete] only after the
 * user said yes in a dialog). "Copy" copies [message_text]. The edit button
 * calls [onEdit]. It is only there if [can_edit] says yes, this is asked in
 * the background each time the mouse comes over the message. With [reactions]
 * it is the same for the emojis: if the message can not have reactions then
 * the emojis call [onEmoji].
 *
 * @param border_color the color of a border around the bubble, null for no border
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ChatBubbleLayout(isMyMessage: Boolean,
                     bubble_color: Color,
                     bubble_shape: Shape,
                     border_color: Color?,
                     message_text: String,
                     ui_scale: Float,
                     modifier: Modifier = Modifier,
                     avatar: @Composable () -> Unit,
                     onReply: () -> Unit,
                     onDelete: () -> Unit,
                     onEmoji: (String) -> Unit,
                     onEdit: (() -> Unit)? = null,
                     can_edit: () -> Boolean = { false },
                     reactions: BubbleReactions? = null,
                     time_line: @Composable RowScope.() -> Unit,
                     content: @Composable ColumnScope.() -> Unit)
{
    var isRowHovered by remember { mutableStateOf(false) }
    var isBarHovered by remember { mutableStateOf(false) }
    val isHovered = isRowHovered || isBarHovered
    val bubble_place = remember { PlaceOnScreen() }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current

    // HINT: right-click on the floating action bar hides it until the next hover
    var isForceHidden by remember { mutableStateOf(false) }
    LaunchedEffect(isHovered) {
        if (!isHovered)
        {
            isForceHidden = false
        }
    }

    var show_edit_button by remember { mutableStateOf(false) }
    LaunchedEffect(isHovered) {
        if (isHovered && (onEdit != null))
        {
            show_edit_button = withContext(Dispatchers.IO) { can_edit() }
        }
    }
    var show_all_emojis by remember { mutableStateOf(false) }
    // HINT: null means that we do not know it yet
    var can_react by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(isHovered) {
        if (isHovered && (reactions != null))
        {
            can_react = withContext(Dispatchers.IO) { reactions.can_react() }
        }
    }
    var emojis: ActionBarEmojis? = QUOTE_EMOJIS
    var on_emoji_selected = onEmoji
    if (reactions != null)
    {
        if (can_react == null)
        {
            // HINT: show no emojis until we know what a click on them does
            emojis = null
        }
        else if (can_react == true)
        {
            emojis = reactions.emojis
            on_emoji_selected = reactions.onReact
        }
    }
    var on_edit_selected: (() -> Unit)? = null
    if (show_edit_button)
    {
        on_edit_selected = onEdit
    }

    var row_alignment = Alignment.CenterStart
    var time_line_arrangement = Arrangement.Start
    var time_line_alignment = Alignment.Start
    if (isMyMessage)
    {
        row_alignment = Alignment.CenterEnd
        time_line_arrangement = Arrangement.End
        time_line_alignment = Alignment.End
    }

    var bubble_modifier: Modifier = Modifier
    if (border_color != null)
    {
        bubble_modifier = Modifier.border(width = AppTheme.sizes.bubble_role_border_width,
            color = border_color, shape = bubble_shape)
    }

    Box(
        modifier = modifier.fillMaxWidth()
            .onPointerEvent(PointerEventType.Enter) { isRowHovered = true }
            .onPointerEvent(PointerEventType.Exit) { isRowHovered = false },
        contentAlignment = row_alignment,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            if (!isMyMessage)
            {
                Column {
                    avatar()
                }
                Spacer(Modifier.size(AppTheme.sizes.bubble_avatar_gap))
            }
            Column {
                Box(
                    bubble_modifier
                        .onPlaced { bubble_place.coordinates = it }
                        .clip(bubble_shape)
                        .background(color = bubble_color)
                        .padding(horizontal = BUBBLE_PADDING_HORIZONTAL, vertical = BUBBLE_PADDING_VERTICAL),
                ) {
                    Column(Modifier.randomDebugBorder()) {
                        content()
                        // HINT: the time line is always below the content, also for pictures
                        Row(
                            horizontalArrangement = time_line_arrangement,
                            modifier = Modifier.randomDebugBorder().align(time_line_alignment),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            time_line()
                        }
                    }
                }
                Box(Modifier.size(AppTheme.sizes.message_box_bottom_padding))
            }
        }

        // HINT: the floating hover action bar is a child of the full-width message row Box,
        //       NOT of the message bubble, so it is never clipped by a short bubble
        HoverMessageActionBar(
            visible = isHovered && !isForceHidden,
            ui_scale = ui_scale,
            isMyMessage = isMyMessage,
            bubble_place = bubble_place,
            emojis = emojis,
            onHoverChanged = { isBarHovered = it },
            onEmojiSelected = on_emoji_selected,
            onMoreEmojisSelected = { show_all_emojis = true },
            onCopySelected = { clipboardManager.setText(AnnotatedString(message_text)) },
            onReplySelected = onReply,
            onEditSelected = on_edit_selected,
            onDeleteSelected = { showDeleteDialog = true },
            onDismiss = { isForceHidden = true }
        )
        if (show_all_emojis)
        {
            EmojiPickerPopup(
                isMyMessage = isMyMessage,
                onPick = { emoji ->
                    show_all_emojis = false
                    reactions?.onReact(emoji)
                },
                onDismiss = { show_all_emojis = false }
            )
        }
    }

    if (showDeleteDialog)
    {
        DeleteMessageDialog(
            message_text = message_text,
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            },
            onDismiss = {
                showDeleteDialog = false
            }
        )
    }
}

/**
 * The name of the sender at the top of a bubble.
 */
@Composable
fun SenderNameText(name: String, color: Color, ui_scale: Float)
{
    NameTag(
        name = name,
        color = color,
        font_size = ((AppTheme.sizes.msg_text_font_size_mixed * ui_scale / SENDER_NAME_SIZE_DIVISOR).toDouble()).sp,
        ui_scale = ui_scale
    )
}

/**
 * A name in the color of its owner. How it is drawn depends on the look:
 * colored text, or (when the look has chat.sender_name_on_pill) text on
 * a small pill that is filled with [color]. A pill has one line, a name
 * that is too long for it ends with "...".
 */
@Composable
fun NameTag(name: String, color: Color, font_size: TextUnit, ui_scale: Float,
            modifier: Modifier = Modifier, max_lines: Int = Int.MAX_VALUE)
{
    val text_on_pill = AppTheme.colors.chat.sender_name_on_pill
    var text_color = color
    var tag_modifier = modifier
    var tag_max_lines = max_lines
    if (text_on_pill != null)
    {
        // HINT: a pill is always one line
        tag_max_lines = 1
        text_color = text_on_pill
        tag_modifier = modifier
            .padding(vertical = NAME_PILL_OUTER_PADDING * ui_scale)
            .background(color, AppTheme.shapes.pill)
            .padding(horizontal = NAME_PILL_INNER_PADDING * ui_scale)
    }
    AppText(
        text = name,
        fontFamily = DefaultFont,
        style = AppTheme.type.body_large.copy(
            fontWeight = FontWeight.SemiBold,
            lineHeight = TextUnit.Unspecified,
            letterSpacing = 0.sp,
            fontSize = font_size
        ),
        color = text_color,
        maxLines = tag_max_lines,
        overflow = TextOverflow.Ellipsis,
        modifier = tag_modifier
    )
}

/**
 * The text of a message. The user can mark and copy it. A click on a
 * link in the text opens the "Open this URL ?" dialog.
 * A text that is only emoji is drawn very large.
 */
@Composable
fun MessageTextWithLinks(text: String, ui_scale: Float)
{
    var show_link_click by remember { mutableStateOf(false) }
    var link_str by remember { mutableStateOf("") }

    // HINT: only looked at again when the text changes
    val text_is_only_emoji = remember(text) { is_only_emojis(text) }
    var msg_fontsize = AppTheme.sizes.msg_text_font_size_mixed
    var msg_font = DefaultFont
    if (text_is_only_emoji)
    {
        msg_fontsize = AppTheme.sizes.msg_text_font_size_emoji_only
        msg_font = NotoEmojiFont
    }

    SelectionContainer {
        UrlHighlightTextView(
            text = text,
            modifier = Modifier.randomDebugBorder(),
            style = AppTheme.type.body_large.copy(
                fontSize = ((msg_fontsize * ui_scale).toDouble()).sp,
                fontFamily = msg_font,
                lineHeight = TextUnit.Unspecified,
                letterSpacing = 0.sp
            )
        ) { clicked_link ->
            link_str = clicked_link
            show_link_click = true
        }
    }
    show_open_link_dialog(show_link_click, link_str) { show_link_click_, link_str_ ->
        show_link_click = show_link_click_
        link_str = link_str_
    }
}

/**
 * The small time below the content of a bubble. [tooltip] has the details.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageTimeText(time_text: String, tooltip: String, text_color: Color = AppTheme.colors.chat.time_text)
{
    Tooltip(tooltip) {
        AppText(
            text = time_text,
            textAlign = TextAlign.End,
            style = message_time_style(),
            color = text_color
        )
    }
}

/** How the small texts in the time line of a bubble look. */
@Composable
fun message_time_style(): TextStyle
{
    return AppTheme.type.subtitle.copy(fontSize = AppTheme.text.very_small, lineHeight = TextUnit.Unspecified)
}

/**
 * The tooltip lines about the file of a file message. Never throws.
 */
fun file_message_tooltip_lines(fullpath: String?): String
{
    var lines = i18n("ui.tip.file") + " ???" + "\n"
    if (!fullpath.isNullOrEmpty())
    {
        lines = i18n("ui.tip.file") + " " + fullpath + "\n"
    }
    try
    {
        lines = lines + i18n("ui.tip.file_size_bytes") + " " + File(fullpath!!).length() + "\n"
    }
    catch (_: Exception)
    {
        lines = lines + i18n("ui.tip.file_size_bytes") + " ???" + "\n"
    }
    return lines
}

/**
 * The size of a text in bytes for a tooltip, "unknown" for an empty text.
 */
fun message_size_tooltip_text(text: String): String
{
    var message_size_in_bytes = 0
    try
    {
        message_size_in_bytes = text.toByteArray().size
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("ChatBubbleLayout.kt:message_size_tooltip_text", e)
    }
    if (message_size_in_bytes == 0)
    {
        return "unknown"
    }
    return "" + message_size_in_bytes
}

/**
 * A file that is on disk (sent, received, or the transfer was stopped):
 * a picture is shown as a preview, a voice message gets a player,
 * everything else gets a file card. [fullpath] is null when the file is
 * not there, then the card shows [fallback_name].
 *
 * [small_icons] draws a small icon instead of a large one for a picture
 * that can not be shown.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FinishedFileView(fullpath: String?, fallback_name: String, ui_scale: Float, small_icons: Boolean)
{
    if (fullpath == null)
    {
        FinishedFileCard(null, fallback_name, ui_scale)
    }
    else if (check_filename_is_image(fullpath))
    {
        var file_name_without_path = ""
        var file_size_in_bytes = "???"
        var file_size_human = "???"
        try
        {
            val file = File(fullpath)
            file_name_without_path = file.name
            file_size_human = byteCountToDisplaySize(file.length())
            file_size_in_bytes = file.length().toString()
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("ChatBubbleLayout.kt:FinishedFileView", e)
        }
        Tooltip(text = i18n("ui.tip.file") + " " + file_name_without_path + "\n"
                + file_size_human + "\n"
                + i18n("ui.tip.file_size_bytes") + " " + file_size_in_bytes,
            textcolor = AppTheme.colors.base.tooltip_text) {
            show_filetransfer_image(ui_scale = ui_scale, small_icons = small_icons, clickable = true,
                fullpath = fullpath, description = "Image")
        }
    }
    else if (check_filename_is_audio(fullpath))
    {
        AudioBubble(fullpath = fullpath, ui_scale = ui_scale)
    }
    else
    {
        FinishedFileCard(fullpath, fallback_name, ui_scale)
    }
}

@Composable
fun UrlHighlightTextView(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle,
    onClick: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val textStyle = SpanStyle(color = colorScheme.onBackground)
    val urlStyle = SpanStyle(color = AppTheme.colors.base.link_text)

    // Configure the high-performance link extractor
    val linkExtractor = remember {
        LinkExtractor.builder()
            .linkTypes(setOf(LinkType.URL, LinkType.WWW))
            .build()
    }

    // Build the annotated string efficiently
    val annotatedString = remember(text, textStyle, urlStyle) {
        buildAnnotatedString {
            val spans = linkExtractor.extractLinks(text)
            var lastIndex = 0

            for (span in spans) {
                // 1. Append preceding plain text block
                if (span.beginIndex > lastIndex) {
                    withStyle(style = textStyle) {
                        append(text.substring(lastIndex, span.beginIndex))
                    }
                }

                // 2. Append link block with a built-in modern Clickable Annotation
                val linkText = text.substring(span.beginIndex, span.endIndex)
                val linkAnnotation = LinkAnnotation.Url(
                    url = linkText,
                    linkInteractionListener = {
                        onClick(linkText)
                    }
                )

                // HINT: the color is not in "linkAnnotation", there it would win over a search mark
                withLink(linkAnnotation) {
                    withStyle(style = urlStyle) {
                        append(linkText)
                    }
                }

                lastIndex = span.endIndex
            }

            // 3. Append remaining trailing text block
            if (lastIndex < text.length) {
                withStyle(style = textStyle) {
                    append(text.substring(lastIndex, text.length))
                }
            }
        }
    }

    // BasicText seamlessly handles modern native LinkAnnotations out-of-the-box
    BasicText(
        text = with_search_marks(annotatedString),
        modifier = modifier,
        style = style
    )
}

fun formatSpeed(speedKbps: Float): String {
    if (speedKbps < 0)
    {
        return "0"
    }
    else if (speedKbps < 1f)
    {
        // Display in bytes/sec
        val bytesPerSec = speedKbps * 1024
        return String.format("%.0f B/sec", bytesPerSec)
    } else if (speedKbps > 1000f) {
        // Display in MB/sec
        val bytesPerSec = speedKbps / 1024
        return String.format("%.1f MiB/sec", bytesPerSec)
    } else {
        // Display in KB/sec
        return String.format("%.1f kiB/sec", speedKbps)
    }
}
