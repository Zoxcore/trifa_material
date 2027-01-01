@file:Suppress("PropertyName", "SpellCheckingInspection")

package com.zoffcc.applications.trifa.design

import androidx.compose.ui.graphics.Color

/*
 * Every color of the app has a name here. No other file contains a color
 * value. The UI reads a color like this:
 *
 *     AppTheme.colors.chat.my_message
 *
 * The values below are the look that the app has today ("light"). To make
 * another look (for example a dark one), create an AppColors with other
 * values and put it into an AppLook (see AppTheme.kt). Values that are not
 * given keep the value from here:
 *
 *     val dark_colors = AppColors(
 *         base = BaseColors(window_background = Color(0xFF202020), text = Color.White),
 *         chat = ChatBubbleColors(my_message = Color(0xFF1F3B38))
 *     )
 */
class AppColors(
    val base: BaseColors = BaseColors(),
    val status: StatusColors = StatusColors(),
    val lists: ListColors = ListColors(),
    val peers: PeerNameColors = PeerNameColors(),
    val chat: ChatBubbleColors = ChatBubbleColors(),
    val roles: GroupRoleColors = GroupRoleColors(),
    val private_lock: PrivateLockColors = PrivateLockColors(),
    val file: FileColors = FileColors(),
    val audio: AudioColors = AudioColors(),
    val call: CallColors = CallColors(),
    val netprof: NetprofColors = NetprofColors()
)

/**
 * Colors that are used all over the app.
 */
class BaseColors(
    // the Material theme of the whole app is made from these (see AppThemeRoot.kt)
    val primary: Color = Color(0xFF6200EE),
    val on_primary: Color = Color.White,
    // HINT: nothing is pure white, that is too bright on a large screen.
    //       Panels and cards have the same grey as the window (cards are
    //       marked by their thin border), text fields are a little lighter
    val window_background: Color = Color(0xFFE7E7E7),
    val text_field_background: Color = Color(0xFFEEEEEE),
    val panel_background: Color = Color(0xFFE7E7E7),
    // HINT: the background of dialogs has a little lilac in it. A pure
    //       grey looked greenish to the eye next to the purple buttons
    val dialog_background: Color = Color(0xFFEAE6EF),

    val text: Color = Color(0xFF1C1B22),
    // less important text: labels above fields, hints, the second line of a row
    val text_soft: Color = Color(0xFF5F5C6B),
    // the thin line around text fields, selectors and cards
    val field_border: Color = Color(0xFFBDBDC4),
    // a soft fill in the main color: the button of the second choice,
    // the selected row of a list, the selected button of the sidebar
    val tonal_background: Color = Color(0xFFE2B9EC),
    val tonal_text: Color = Color(0xFF5B1070),
    // the track of a switch that is off, a button that can not be clicked
    val inactive_background: Color = Color(0xFFD9D9DE),
    val tooltip_text: Color = Color.Black,
    val error_text: Color = Color.Red,
    val link_text: Color = Color(0xFF223DDC),

    val icon: Color = Color.DarkGray,
    val icon_inactive: Color = Color.DarkGray.copy(alpha = 0.7f),
    val icon_warning: Color = Color(0xFF9C7924),

    val outline: Color = Color.Black,
    val outline_soft: Color = Color.Gray,
    val divider: Color = Color(0xFFBDBDC4),

    val ok: Color = Color(0xFF4CAF50),
    val danger: Color = Color(0xFFF44336),
    val danger_dark: Color = Color(0xFFB3261E),
    val neutral: Color = Color(0xFF9E9E9E),
    // a card with good advice, and the text and icon on it
    val advice_background: Color = Color(0xFFDCEBD5),
    val advice_text: Color = Color(0xFF1F4413),

    // the bar of a scrollbar, and the same while the mouse is over it
    val scrollbar: Color = Color.Black.copy(alpha = 0.12f),
    val scrollbar_hover: Color = Color.Black.copy(alpha = 0.50f),
    // the same in a chat, and the thin line around the bar. One of the two must be
    // dark and the other one bright, so that it is visible on every chat background
    val chat_scrollbar: Color = Color(0xFF6B6E73),
    val chat_scrollbar_hover: Color = Color(0xFF3A3D42),
    val chat_scrollbar_line: Color = Color.White,

    val qr_code_dark: Color = Color.Black,
    val qr_code_light: Color = Color.White,
    val qr_code_frame: Color = Color.Blue,
    val about_icon: Color = Color(0xFFFFA500),

    // the "drop files here" area of a chat
    val drop_area_idle: Color = Color.Gray,
    val drop_area_active: Color = Color(29, 117, 223, 255),
    val drop_area_background: Color = Color.LightGray,
    val drop_file_item_background: Color = Color(233, 30, 99, 255),
    val drop_file_item_text: Color = Color.White
)

/**
 * Colors that show a state: online or not, how healthy the connection is.
 */
class StatusColors(
    // the round "online" button in the top bar
    val self_offline: Color = Color(0xFF9A9AA8),
    val self_online_udp: Color = Color(0xFF1FA64A),
    val self_online_tcp: Color = Color(0xFFE0B400),
    val self_online_tcp_tor: Color = Color.Magenta,
    val self_online_unknown: Color = Color.Red,

    // the health buttons in the top bar, from best to worst
    val health_unknown: Color = Color.Gray,
    val health_very_good: Color = Color(0xFF388E3C),
    val health_good: Color = Color(0xFF689F38),
    val health_medium: Color = Color(0xFFFBC02D),
    val health_bad: Color = Color(0xFFF57C00),
    val health_very_bad: Color = Color(0xFFD32F2F),
    val health_none: Color = Color(0xFF616161),

    // the dot next to a friend, a group or a peer
    val connected_udp: Color = Color(0xFF1FA64A),
    val connected_tcp: Color = Color(0xFFE0B400),

    // the button around the "online" dot in the top bar
    // HINT: clearly darker than the top bar, or the button can not be seen
    val state_button_background: Color = Color(0xFFC6C6CE),
    val state_button_noise_border: Color = Color.Red,

    // the database icon in the status bar
    val database_encrypted: Color = Color(0xFF116B1B),
    val database_not_encrypted: Color = Color(0xFF6685C4)
)

/**
 * Friend list, group list, peer list and the sidebar.
 */
class ListColors(
    // the row of the friend or group whose chat is open
    val selected_row_background: Color = Color(0xFFE2B9EC),
    val relay_row_background: Color = Color(0x448ABEB9),
    val own_relay_row_background: Color = Color(0x44FFFFB9),
    val self_peer_row_background: Color = Color(0x12FF00FF),

    val avatar_border: Color = Color.Black,
    val avatar_push_border: Color = Color(0xFFFFC300),

    val unread_badge_background: Color = Color.Green,
    val unread_badge_outline: Color = Color.Black,
    val peer_count_background: Color = Color.LightGray,

    // the role dot in the peer list
    val peer_role_founder: Color = Color.Magenta,
    val peer_role_moderator: Color = Color.Green,
    val peer_role_observer: Color = Color.Blue,

    val friend_name_in_chat: Color = Color(0xFFC8244F)
)

/**
 * The colors of the peer names in a group chat. Every peer gets one of
 * these colors, chosen by its public key. The head icon next to the
 * message gets the same color.
 *
 * RULES for these colors, so that everybody can read the names (also
 * people with weak eyes or who can not see all colors):
 *
 * 1. Readable: the contrast to every bubble background is at least 4.5 to 1
 *    (the WCAG AA rule for text). contrast_ratio() in ColorContrast.kt
 *    calculates it. The values here have 5.1 to 7.3 on the grey bubble.
 * 2. Not too dark: a color must not look like black text. The contrast to
 *    black is at least 2.6 to 1.
 * 3. Few and different: 7 colors that are clearly different for normal
 *    eyes and stay different for the 3 common kinds of color blindness
 *    (checked with a simulation of protanopia, deuteranopia and
 *    tritanopia). No shades of one color.
 *
 * A color is only a hint. Two peers can get the same color, so the name
 * line always also shows the start of the public key.
 */
class PeerNameColors(
    val name_colors: List<Color> = listOf(
        Color(0xFF8F4700), // brown
        Color(0xFF1B6A4E), // green
        Color(0xFF0065B8), // blue
        Color(0xFF3B0AFF), // indigo
        Color(0xFF9800EB), // purple
        Color(0xFF793285), // mauve
        Color(0xFFCC0052)  // crimson
    ),
    // HINT: used when name_colors is empty or the key is not usable
    val fallback: Color = Color(0xFF0065B8)
)
{
    /**
     * The color for a peer. The same public key always gives the same
     * color. Never throws.
     */
    fun color_for(peer_pubkey: String?): Color
    {
        if (peer_pubkey.isNullOrEmpty() || name_colors.isEmpty())
        {
            return fallback
        }
        // HINT: upper and lower case of the same key must give the same color
        var sum = 0
        for (character in peer_pubkey.uppercase())
        {
            sum = (sum + character.code) % PEER_COLOR_SUM_LIMIT
        }
        return name_colors[sum % name_colors.size]
    }
}

// HINT: keeps the sum of the characters small, it has no other meaning
private const val PEER_COLOR_SUM_LIMIT = 1000000

/**
 * Chat bubbles and what is inside them.
 */
class ChatBubbleColors(
    val my_message: Color = Color(0xFFE5FEFB),
    val others_message: Color = Color(0xFFF3F3F3),
    val others_private_message: Color = Color(0xFFFFF8E9),
    // HINT: null = the name of a sender is colored text. With a color here the
    //       name is drawn in this color on a small pill that has the name color
    //       (for looks where colored text on the bubbles is hard to read)
    val sender_name_on_pill: Color? = null,
    val time_text: Color = Color(0xFF707070),
    val message_text: Color = Color.Black,

    val delivery_checkmark: Color = Color(0xFF2684A7),
    val push_checkmark: Color = Color(0xFF2684A7),
    val synced_text: Color = Color(0xFF9C1F8F),
    val synced_icon: Color = Color.Magenta,
    val private_marker_text: Color = Color(0xFF7A4B00),
    val private_marker: Color = Color(0xFFFFA255),

    // the dark pill behind the time on top of a picture
    val image_time_chip: Color = Color.Black.copy(alpha = 0.55f),
    val image_time_chip_text: Color = Color.White,

    // the bar with reply, emoji and delete that appears over a message
    val action_bar_border: Color = Color.Black.copy(alpha = 0.08f),

    // the emoji reactions in a bubble, and our own emoji in the action bar
    val own_reaction_background: Color = Color(0xFFD5EEE9),
    val own_reaction_border: Color = Color(0xFF168574),
    val friend_reaction_background: Color = Color(0xFFE8E8E8),
    val friend_reaction_border: Color = Color(0xFFC4C4C4),

    // the found text in a message while the user searches
    val search_mark_background: Color = Color(0xFFFFE14D),
    val search_mark_text: Color = Color.Black,

    // a quoted message inside a group bubble
    val quote_background: Color = Color(0xFF2C2C2C),
    val quote_text: Color = Color.White,

    // the input field and the emoji popup
    val input_icon: Color = Color.DarkGray,
    val emoji_text: Color = Color.Black,
    val emoji_suggestion_border: Color = Color.Black,
    val emoji_suggestion_divider: Color = Color.LightGray,

    val call_button_active: Color = Color.Red
)

/**
 * The colors of the group roles (founder, moderator).
 */
class GroupRoleColors(
    val founder_border: Color = Color(0xFFAD3E1E),
    val founder_badge_background: Color = Color(0xFFFBE9E3),
    val founder_badge_text: Color = Color(0xFF8F2E12),
    val moderator_border: Color = Color(0xFF4474B6),
    val moderator_badge_background: Color = Color(0xFFE4EEFA),
    val moderator_badge_text: Color = Color(0xFF285A9A)
)

/**
 * The private chat lock of a group: banner, input bar and notices.
 */
class PrivateLockColors(
    val banner_background: Color = Color(0xFFFFF8E9),
    val banner_border: Color = Color(0xFFF0DDB0),
    val line: Color = Color(0xFFFFA255),
    val input_background: Color = Color(0xFFFFF1D6),
    val send_text: Color = Color(0xFFB86A1F),
    val change_button_background: Color = Color.White,
    val unlock_button: Color = Color(0xFFFFA255),
    val unlock_button_text: Color = Color(0xFF3B2400),
    val unlock_button_border: Color = Color(0xFFB86A1F),
    val offline_banner_background: Color = Color(0xFFEFEDE8),
    val offline_input_background: Color = Color(0xFFEDEDED),
    val offline_text: Color = Color(0xFF888888),
    val notice_background: Color = Color(0xFFEAF5EE),
    val notice_text: Color = Color(0xFF1E6B3A),
    val error_background: Color = Color(0xFFFDECEA),
    val error_text: Color = Color(0xFF8F1E17)
)

/**
 * A file inside a chat bubble.
 */
class FileColors(
    val tile_background: Color = Color(0xFFE4EEF2),
    val tile_text: Color = Color(0xFF1F5F7A),
    val error_background: Color = Color(0xFFFBE4E1),
    val error_text: Color = Color(0xFF8F1E17),
    val send_button: Color = Color(0xFF1B7A3E),
    val cancel_button: Color = Color(0xFFB3261E),
    val button_text: Color = Color.White,
    val progress_track: Color = Color.Black.copy(alpha = 0.08f),
    val card_background: Color = Color.White,
    val card_border: Color = Color.Black.copy(alpha = 0.12f),
    val extension_text: Color = Color.Black,
    val extension_border: Color = Color.Black
)

/**
 * The player of a voice message inside a chat bubble.
 */
class AudioColors(
    val accent: Color = Color(0xFF2684A7),
    val play_button_disabled: Color = Color.Black.copy(alpha = 0.18f),
    val play_icon: Color = Color.White,
    val card_tint: Color = Color.Black.copy(alpha = 0.06f),
    val waveform_unplayed: Color = Color.Black.copy(alpha = 0.13f)
)

/**
 * Calls: the call panel in the top bar and the video boxes.
 */
class CallColors(
    val incoming_call_border: Color = Color.Red,
    val accept: Color = Color.Green,
    val decline: Color = Color.Red,
    val video_box_border: Color = Color.Gray,
    // HINT: fully transparent. The grey of the background is kept in the value just in case
    val video_box_background: Color = Color(0x00E7E7E7),
    val option_on: Color = Color.Red,
    val option_off: Color = Color.DarkGray,
    val bitrate_mode_off: Color = Color.DarkGray,
    val bitrate_mode_1: Color = Color.Green,
    val bitrate_mode_2: Color = Color.Red,
    val bitrate_mode_3: Color = Color(0xFFF900FF),
    val recording_indicator: Color = Color.Red
)

/**
 * The Tox profiler screen.
 */
class NetprofColors(
    val sent_accent: Color = Color(0xFF0D47A1),
    val sent_accent_on_dark: Color = Color(0xFF82B1FF),
    val received_accent: Color = Color(0xFF1B5E20),
    val received_accent_on_dark: Color = Color(0xFF69F0AE),
    val uptime_accent: Color = Color(0xFF00695C),
    val uptime_accent_on_dark: Color = Color(0xFF64FFDA),

    val middleware_box: Color = Color(0xFF9C27B0),
    val heat_none: Color = Color(0xFF2C2C2E),
    val heat_low_1: Color = Color(0xFF1A237E),
    val heat_low_2: Color = Color(0xFF0288D1),
    val heat_medium: Color = Color(0xFF4CAF50),
    val heat_high: Color = Color(0xFFFFEB3B),
    val heat_max: Color = Color(0xFFF44336),
    val box_text_on_light: Color = Color.Black,
    val box_text_on_dark: Color = Color.White,

    val chart_sent: Color = Color(0xFF2196F3),
    val chart_received: Color = Color(0xFFFF5722),
    val chart_iteration: Color = Color(0xFF9C27B0),
    val chart_sleep: Color = Color(0xFFFF9800),
    val chart_background: Color = Color(0xFFF5F5F5),
    val chart_background_on_dark: Color = Color(0xFF1E1E1E)
)
