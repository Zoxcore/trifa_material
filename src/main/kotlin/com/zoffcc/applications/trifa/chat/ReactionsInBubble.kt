@file:Suppress("FunctionName", "LocalVariableName")

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoffcc.applications.trifa.HelperMessageReaction
import com.zoffcc.applications.trifa.app.timeToString
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.ui.Tooltip
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

/*
 * The emoji reactions in the time line of a bubble in a friend chat. First
 * our own one, then the one of the friend.
 */

// thumbs up, red heart, tears of joy, open mouth, crying, folded hands
private val QUICK_EMOJIS = listOf("\uD83D\uDC4D", "\u2764\uFE0F", "\uD83D\uDE02", "\uD83D\uDE2E", "\uD83D\uDE22",
    "\uD83D\uDE4F")

private const val PILL_HEIGHT = 20f
private const val PILL_EMOJI_SIZE = 12f
private const val CLOCK_SIZE = 11f
private val PILL_PADDING_HORIZONTAL = 6.dp
private val GAP_BEFORE_CLOCK = 3.dp
private val GAP_AFTER_PILL = 5.dp
private val OWN_BORDER_WIDTH = 1.5.dp
private val FRIEND_BORDER_WIDTH = 1.dp

/** The emojis in the action bar of a friend message. Our own emoji is always one of them. */
fun reaction_emojis(own_emoji: String): ActionBarEmojis
{
    var emojis = QUICK_EMOJIS
    if (own_emoji.isNotEmpty() && (own_emoji !in QUICK_EMOJIS))
    {
        emojis = listOf(own_emoji) + QUICK_EMOJIS
    }
    return ActionBarEmojis(emojis, own_emoji, with_more = true)
}

/** A click on our own emoji removes it. */
fun react_with(message: UIMessage, emoji: String)
{
    var new_emoji = emoji
    if (emoji == message.reactions.own_emoji)
    {
        new_emoji = ""
    }
    HelperMessageReaction.react_to_message(message.id, new_emoji)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReactionsInBubble(message: UIMessage, ui_scale: Float)
{
    val reactions = message.reactions
    if (reactions.own_emoji.isNotEmpty())
    {
        var tooltip = i18n("ui.bubble.you") + ", " + timeToString(reactions.own_time_ms)
        if (!reactions.own_is_delivered)
        {
            tooltip = tooltip + ", " + i18n("ui.edit.not_delivered")
        }
        Tooltip(text = tooltip) {
            ReactionPill(reactions.own_emoji, is_own = true, with_clock = !reactions.own_is_delivered, ui_scale = ui_scale)
        }
    }
    if (reactions.friend_emoji.isNotEmpty())
    {
        val friend_name = contactstore.state.contacts.find { it.pubkey == message.toxpk }?.name ?: ""
        Tooltip(text = friend_name + ", " + timeToString(reactions.friend_time_ms)) {
            ReactionPill(reactions.friend_emoji, is_own = false, with_clock = false, ui_scale = ui_scale)
        }
    }
}

@Composable
private fun ReactionPill(emoji: String, is_own: Boolean, with_clock: Boolean, ui_scale: Float)
{
    var background = AppTheme.colors.chat.friend_reaction_background
    var border = AppTheme.colors.chat.friend_reaction_border
    var border_width = FRIEND_BORDER_WIDTH
    if (is_own)
    {
        background = AppTheme.colors.chat.own_reaction_background
        border = AppTheme.colors.chat.own_reaction_border
        border_width = OWN_BORDER_WIDTH
    }
    Row(
        modifier = Modifier
            .padding(end = GAP_AFTER_PILL)
            .height((PILL_HEIGHT * ui_scale).dp)
            .background(background, CircleShape)
            .border(border_width, border, CircleShape)
            .padding(horizontal = PILL_PADDING_HORIZONTAL),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GAP_BEFORE_CLOCK)
    ) {
        AppText(text = emoji, fontSize = (PILL_EMOJI_SIZE * ui_scale).sp, maxLines = 1)
        if (with_clock)
        {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = i18n("ui.edit.not_delivered"),
                tint = AppTheme.colors.chat.time_text,
                modifier = Modifier.size((CLOCK_SIZE * ui_scale).dp)
            )
        }
    }
}
