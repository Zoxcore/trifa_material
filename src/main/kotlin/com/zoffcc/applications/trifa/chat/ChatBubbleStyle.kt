@file:Suppress("FunctionName", "SpellCheckingInspection", "PackageDirectoryMismatch")

import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.shape.RoundedCornerShape

// ---------------------------------------------------------------------------
// The shape of the friend and the group chat bubbles.
// The corner sizes are in AppTheme.sizes (design/AppSizes.kt).
// ---------------------------------------------------------------------------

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
    var side_top_corner = AppTheme.sizes.bubble_corner_radius
    if (!isFirstInCluster)
    {
        side_top_corner = AppTheme.sizes.bubble_corner_radius_joined
    }
    var side_bottom_corner = AppTheme.sizes.bubble_corner_radius_small
    if (!isLastInCluster)
    {
        side_bottom_corner = AppTheme.sizes.bubble_corner_radius_joined
    }

    if (isMyMessage)
    {
        return RoundedCornerShape(
            topStart = AppTheme.sizes.bubble_corner_radius,
            topEnd = side_top_corner,
            bottomEnd = side_bottom_corner,
            bottomStart = AppTheme.sizes.bubble_corner_radius
        )
    }
    return RoundedCornerShape(
        topStart = side_top_corner,
        topEnd = AppTheme.sizes.bubble_corner_radius,
        bottomEnd = AppTheme.sizes.bubble_corner_radius,
        bottomStart = side_bottom_corner
    )
}
