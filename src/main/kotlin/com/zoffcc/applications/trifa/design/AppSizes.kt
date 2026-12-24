@file:Suppress("PropertyName")

package com.zoffcc.applications.trifa.design

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The sizes of the main parts of the UI. The UI reads a size like this:
 *
 *     Modifier.width(AppTheme.sizes.contact_column_width)
 *
 * Sizes that only one small part needs are constants in the file of that part.
 */
class AppSizes(
    // sizes that many parts share
    // icons, from smallest to largest
    val icon_tiny: Dp = 12.dp,
    val icon_small: Dp = 14.dp,
    val icon_medium: Dp = 16.dp,
    val icon_medium_plus: Dp = 18.dp,
    val icon_large: Dp = 20.dp,
    // the icon of a button next to the message input
    val icon_button: Dp = 25.dp,
    // the icon of a sidebar button
    val icon_sidebar: Dp = 30.dp,
    // the thin line around circles, cards and boxes
    val border_thin: Dp = 1.dp,
    // every AppButton and AppTextButton is at least this high
    val button_height: Dp = 40.dp,
    // how far a part is lifted from what is behind it (its shadow), from lowest to highest
    val elevation_low: Dp = 2.dp,
    val elevation_medium: Dp = 4.dp,
    val elevation_high: Dp = 6.dp,
    val elevation_popup: Dp = 8.dp,
    // the scrollbar of the message list and of other long lists
    val scrollbar_width: Dp = 10.dp,
    // a text field of a form (add friend, add group, the welcome window)
    val form_field_width: Dp = 400.dp,
    // a square button next to the message input (emoji, attach file)
    val input_button_size: Dp = 40.dp,

    // the three lists on the left
    val contact_column_width: Dp = 230.dp,
    val contactitem_height: Dp = 50.dp,
    val groups_column_width: Dp = 190.dp,
    val groups_collapsed_column_width: Dp = 50.dp,
    val groupitem_height: Dp = 50.dp,
    val group_peer_column_width: Dp = 165.dp,
    val group_collapsed_peer_column_width: Dp = 45.dp,
    val group_peer_height: Dp = 33.dp,

    // the top bar and the status bar
    val main_top_tab_height: Dp = 172.dp,
    // HINT: the two video boxes, the bar with the call options and the
    //       block of the six selectors all have this height, so that the
    //       top bar looks tidy. It is the height of three selectors with
    //       their two gaps (3 x 36 + 2 x 8)
    val top_bar_media_height: Dp = 124.dp,
    // the six selectors together are never wider than this
    val av_selectors_max_width: Dp = 520.dp,
    // HINT: the small top bar (top bar hidden, or the network profiler is
    //       open). High enough for the row with the start button (48) and
    //       the space above it (8), or that row would move when the top
    //       bar is hidden and shown
    val main_top_tab_mapmode_height: Dp = 58.dp,
    val main_status_bar_height: Dp = 18.dp,
    val uiscale_item_height: Dp = 30.dp,
    val savedata_path_width: Dp = 200.dp,
    val savedata_path_height: Dp = 50.dp,
    val mytoxid_width: Dp = 200.dp,
    val mytoxid_height: Dp = 50.dp,
    val settings_header_size: Dp = 56.dp,

    // the video boxes of a call
    // the incoming video box has a fixed size, it does not grow with the window
    val video_in_box_width: Dp = 198.dp,
    val video_stats_text_height: Dp = 20.dp,
    val video_out_box_width_small: Dp = 165.dp,
    val video_out_box_height_small: Dp = 124.dp,
    val video_out_box_width_big: Dp = 500.dp,
    val video_out_box_height_big: Dp = 500.dp,
    val video_placeholder_alpha: Float = 0.2f,

    // a chat: the list of messages and the input line
    val message_input_line_height: Dp = 58.dp,
    val space_before_first_message: Dp = 10.dp,
    val space_after_last_message: Dp = 2.dp,
    val message_box_bottom_padding: Dp = 4.dp,
    val avatar_size: Float = 40f,
    val max_avatar_size: Float = 70f,
    val msg_text_font_size_mixed: Float = 14.0f,
    val msg_text_font_size_emoji_only: Float = 55.0f,
    val message_checkmarks_icon_size: Dp = 12.dp,
    val message_checkmarks_container_size: Dp = 12.dp,

    // a chat bubble
    // radius of the three round corners of a bubble
    val bubble_corner_radius: Dp = 16.dp,
    // radius of a corner where two bubbles of one sender touch
    val bubble_corner_radius_joined: Dp = 6.dp,
    // radius of the small corner at the bottom, on the side of the sender
    val bubble_corner_radius_small: Dp = 4.dp,
    // space between the avatar and the bubble of another person
    val bubble_avatar_gap: Dp = 6.dp,
    // width of the colored border around bubbles of a group founder or moderator
    val bubble_role_border_width: Dp = 2.dp,
    val image_preview_size: Float = 140f,
    // corner radius of the picture preview inside a bubble
    val image_preview_corner_radius: Dp = 12.dp,
    // size of the loading icon, as a part of the picture preview (0.3 = 30 percent)
    val image_placeholder_scale: Float = 0.3f,
    // width of a file card inside a bubble. Same as the audio player
    val file_card_width: Dp = 300.dp,
    // size of the square tile with the file extension on the left of a file card
    val file_card_tile_size: Dp = 36.dp
)
