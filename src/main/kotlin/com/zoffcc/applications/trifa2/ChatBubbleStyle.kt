@file:Suppress("FunctionName", "SpellCheckingInspection", "PackageDirectoryMismatch")

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------------------
// Shape and size values shared by the friend and the group chat bubbles.
// Change a value here and both kinds of bubbles follow.
// ---------------------------------------------------------------------------

// Space between the avatar and the bubble of another person.
val BUBBLE_AVATAR_GAP = 6.dp

// Width of the colored border around bubbles of a group founder or moderator.
val BUBBLE_ROLE_BORDER_WIDTH = 2.dp

// Width of a file card inside a bubble. Same as the audio player.
val FILE_CARD_WIDTH = 300.dp

// Size of the square tile with the file extension on the left of a file card.
val FILE_CARD_TILE_SIZE = 36.dp

// Dark pill behind the time that is drawn on top of a picture.
val IMAGE_TIME_CHIP_COLOR = Color.Black.copy(alpha = 0.55f)

// Size of the loading icon, as a part of the picture preview (0.3 = 30 percent).
const val IMAGE_PLACEHOLDER_SCALE = 0.3f

// Corner radius of the picture preview inside a bubble.
val IMAGE_PREVIEW_CORNER_RADIUS = 12.dp

// Radius of a corner where two bubbles of one sender touch.
val BUBBLE_CORNER_RADIUS_JOINED = 6.dp

// Radius of the three round corners of a bubble.
val BUBBLE_CORNER_RADIUS = 16.dp

// Radius of the small corner at the bottom, on the side of the sender.
val BUBBLE_CORNER_RADIUS_SMALL = 4.dp

/**
 * The outline of a chat bubble.
 *
 * Own messages have the small corner at the bottom right.
 * Messages of others have it at the bottom left, next to the avatar.
 *
 * Several messages of one sender in a row form a cluster. Inside a cluster
 * the corners where the bubbles touch are only slightly round: the top
 * corner of every bubble except the first, the bottom corner of every
 * bubble except the last.
 */
fun chat_bubble_shape(isMyMessage: Boolean,
                      isFirstInCluster: Boolean = true,
                      isLastInCluster: Boolean = true): RoundedCornerShape
{
    var side_top_corner = BUBBLE_CORNER_RADIUS
    if (!isFirstInCluster)
    {
        side_top_corner = BUBBLE_CORNER_RADIUS_JOINED
    }
    var side_bottom_corner = BUBBLE_CORNER_RADIUS_SMALL
    if (!isLastInCluster)
    {
        side_bottom_corner = BUBBLE_CORNER_RADIUS_JOINED
    }

    if (isMyMessage)
    {
        return RoundedCornerShape(
            topStart = BUBBLE_CORNER_RADIUS,
            topEnd = side_top_corner,
            bottomEnd = side_bottom_corner,
            bottomStart = BUBBLE_CORNER_RADIUS
        )
    }
    return RoundedCornerShape(
        topStart = side_top_corner,
        topEnd = BUBBLE_CORNER_RADIUS,
        bottomEnd = BUBBLE_CORNER_RADIUS,
        bottomStart = side_bottom_corner
    )
}
