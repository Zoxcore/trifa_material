@file:Suppress("unused", "FunctionName", "SpellCheckingInspection")

import androidx.compose.material.icons.filled.Edit
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.PointerMatcher
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.TooltipPlacement
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// HINT: sizes that only this file uses
private val ACTION_BAR_BORDER_WIDTH = 0.5.dp
private val ACTION_BAR_SEPARATOR_WIDTH = 1.dp
private val ACTION_MARK_BORDER_WIDTH = 1.5.dp
private val ACTION_TOOLTIP_OFFSET_Y = 8.dp

/**
 * Compact floating hover action bar for chat messages (1-on-1 and NGC group chats).
 *
 * HINT: design goals
 *  - buttons that are easy to hit with the mouse
 *  - sits beside the bubble, see MessageActionBarPlace.kt
 *  - still a floating overlay: it must NOT change the size/layout of the message bubble
 *
 * HINT: why not "IconButton"?
 * Material's IconButton applies "minimumInteractiveComponentSize()", which floors the
 * interactive area at 48dp and therefore overrides the requested Modifier.size(28.dp).
 * That floor is what made the old bar ~50dp tall. Here we use an explicitly sized
 * clickable Box instead, so the height is exactly what we ask for.
 */

/** Size of one button. Big enough to hit it easily; the whole bar is 26dp high at ui_scale 1.0. */
private const val ACTION_BUTTON_SIZE = 24f
private const val ACTION_ICON_SIZE = 15f
private const val ACTION_EMOJI_SIZE = 14f
private const val ACTION_SEPARATOR_HEIGHT = 15f

/** Vertical padding of the bar container. Total height = ACTION_BUTTON_SIZE + 2 * this. */
private val BAR_PADDING_VERTICAL = 1.dp
private val BAR_PADDING_HORIZONTAL = 4.dp

/**
 * One compact, exactly sized action button.
 *
 * Uses Box + clickable instead of IconButton to avoid the 48dp minimum touch target.
 */
@Composable
private fun ActionBarItem(
    ui_scale: Float,
    onClick: () -> Unit,
    is_marked: Boolean = false,
    content: @Composable () -> Unit,
) {
    var mark: Modifier = Modifier
    if (is_marked)
    {
        mark = Modifier
            .background(AppTheme.colors.chat.own_reaction_background)
            .border(ACTION_MARK_BORDER_WIDTH, AppTheme.colors.chat.own_reaction_border, CircleShape)
    }
    Box(
        modifier = Modifier
            .size((ACTION_BUTTON_SIZE * ui_scale).dp)
            .clip(CircleShape)
            .then(mark)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * The emojis at the start of the action bar. [own_emoji] is marked, it is our reaction to the
 * message. [with_more] adds a button for all other emojis.
 */
class ActionBarEmojis(val emojis: List<String>, val own_emoji: String, val with_more: Boolean = false)

/** Without reactions an emoji is only put into the input field, together with the message. */
val QUOTE_EMOJIS = ActionBarEmojis(listOf("\uD83D\uDC4D", "\uD83D\uDC4E", "\u2764\uFE0F"), own_emoji = "")

/**
 * The floating action bar.
 *
 * @param emojis null if there is no emoji for this message
 * @param onEditSelected null if this message can not be edited, then there is no button for it
 * @param onDismiss called on right click, so the caller can hide the bar until the next hover
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun MessageActionBar(
    ui_scale: Float,
    isMyMessage: Boolean,
    emojis: ActionBarEmojis?,
    onEmojiSelected: (String) -> Unit,
    onMoreEmojisSelected: () -> Unit,
    onCopySelected: () -> Unit,
    onReplySelected: () -> Unit,
    onEditSelected: (() -> Unit)?,
    onDeleteSelected: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        shadowElevation = AppTheme.sizes.elevation_low,
        shape = AppTheme.shapes.pill,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(ACTION_BAR_BORDER_WIDTH, AppTheme.colors.chat.action_bar_border),
        modifier = Modifier
            .pointerInput(Unit) {
                // Right-click anywhere on the bar container hides it
                detectTapGestures(
                    matcher = PointerMatcher.mouse(PointerButton.Secondary),
                    onTap = { onDismiss() }
                )
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(
                horizontal = BAR_PADDING_HORIZONTAL,
                vertical = BAR_PADDING_VERTICAL
            )
        ) {
            // --- EMOJI REACTIONS SECTION ---
            if (emojis != null)
            {
                for (emoji in emojis.emojis)
                {
                    ActionBarItem(
                        ui_scale = ui_scale,
                        onClick = { onEmojiSelected(emoji) },
                        is_marked = (emoji == emojis.own_emoji)
                    ) {
                        AppText(
                            text = emoji,
                            fontSize = (ACTION_EMOJI_SIZE * ui_scale).sp
                        )
                    }
                }
                if (emojis.with_more)
                {
                    TooltipArea(
                        tooltip = { ActionTooltip(text = i18n("ui.bubble.react"), ui_scale = ui_scale) },
                        tooltipPlacement = TooltipPlacement.CursorPoint(
                            alignment = Alignment.BottomCenter,
                            offset = DpOffset(0.dp, ACTION_TOOLTIP_OFFSET_Y)
                        ),
                        delayMillis = 400
                    ) {
                        ActionBarItem(ui_scale = ui_scale, onClick = onMoreEmojisSelected) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = i18n("ui.bubble.react"),
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                modifier = Modifier.size((ACTION_ICON_SIZE * ui_scale).dp)
                            )
                        }
                    }
                }

                // Subtle vertical separator line between reactions and actions
                Box(
                    modifier = Modifier
                        .padding(horizontal = AppTheme.spacing.tiny_plus)
                        .width(ACTION_BAR_SEPARATOR_WIDTH)
                        .height((ACTION_SEPARATOR_HEIGHT * ui_scale).dp)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                )
            }

            // --- COPY ACTION BUTTON ---
            TooltipArea(
                tooltip = { ActionTooltip(text = i18n("ui.bubble.copy"), ui_scale = ui_scale) },
                tooltipPlacement = TooltipPlacement.CursorPoint(
                    alignment = Alignment.BottomCenter,
                    offset = DpOffset(0.dp, ACTION_TOOLTIP_OFFSET_Y)
                ),
                delayMillis = 400
            ) {
                ActionBarItem(
                    ui_scale = ui_scale,
                    onClick = { onCopySelected() }
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = i18n("ui.bubble.copy"),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier.size((ACTION_ICON_SIZE * ui_scale).dp)
                    )
                }
            }

            // --- REPLY ACTION BUTTON ---
            TooltipArea(
                tooltip = { ActionTooltip(text = i18n("ui.bubble.reply"), ui_scale = ui_scale) },
                tooltipPlacement = TooltipPlacement.CursorPoint(
                    alignment = Alignment.BottomCenter,
                    offset = DpOffset(0.dp, ACTION_TOOLTIP_OFFSET_Y)
                ),
                delayMillis = 400
            ) {
                ActionBarItem(
                    ui_scale = ui_scale,
                    onClick = { onReplySelected() }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Reply,
                        contentDescription = i18n("ui.bubble.reply"),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size((ACTION_ICON_SIZE * ui_scale).dp)
                            .graphicsLayer(
                                scaleX = if (isMyMessage) 1f else -1f
                            )
                    )
                }
            }

            // --- EDIT ACTION BUTTON ---
            if (onEditSelected != null)
            {
                TooltipArea(
                    tooltip = { ActionTooltip(text = i18n("ui.bubble.edit"), ui_scale = ui_scale) },
                    tooltipPlacement = TooltipPlacement.CursorPoint(
                        alignment = Alignment.BottomCenter,
                        offset = DpOffset(0.dp, ACTION_TOOLTIP_OFFSET_Y)
                    ),
                    delayMillis = 400
                ) {
                    ActionBarItem(
                        ui_scale = ui_scale,
                        onClick = { onEditSelected() }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = i18n("ui.bubble.edit"),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.size((ACTION_ICON_SIZE * ui_scale).dp)
                        )
                    }
                }
            }

            // --- DELETE ACTION BUTTON ---
            TooltipArea(
                tooltip = { ActionTooltip(text = i18n("ui.delete"), ui_scale = ui_scale) },
                tooltipPlacement = TooltipPlacement.CursorPoint(
                    alignment = Alignment.BottomCenter,
                    offset = DpOffset(0.dp, ACTION_TOOLTIP_OFFSET_Y)
                ),
                delayMillis = 400
            ) {
                ActionBarItem(
                    ui_scale = ui_scale,
                    onClick = { onDeleteSelected() }
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = i18n("ui.delete"),
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                        modifier = Modifier.size((ACTION_ICON_SIZE * ui_scale).dp)
                    )
                }
            }
        }
    }
}
