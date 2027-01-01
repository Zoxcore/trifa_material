@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.design

import androidx.compose.ui.graphics.Color
import global_prefs

/*
 * The looks that the app has.
 *
 *   DEFAULT_LOOK   the light look (in AppTheme.kt, the values are the
 *                  defaults in AppColors.kt)
 *   DARK_LOOK      a dark look. Every group of colors has dark values.
 *                  What is not named below keeps the value of the light
 *                  look, because it works on a dark background too
 *                  (for example the red of "decline a call").
 *
 * The user chooses a look in the settings. ALL_LOOKS (below) is the list
 * that is offered there.
 */

// HINT: the setting that remembers the name of the chosen look
private const val PREF_LOOK_NAME = "main.look_name"

private val DARK_WINDOW = Color(0xFF202124)
private val DARK_PANEL = Color(0xFF303134)
private val DARK_TEXT = Color(0xFFE8EAED)
private val DARK_TEXT_SOFT = Color(0xFFB0B4B9)

val DARK_LOOK = AppLook(
    name = "dark",
    display_name = "Dark",
    is_light = false,
    colors = AppColors(
        base = BaseColors(
            primary = Color(0xFF8AB4F8),
            on_primary = Color.Black,
            window_background = DARK_WINDOW,
            text_field_background = DARK_PANEL,
            panel_background = DARK_PANEL,
            dialog_background = DARK_PANEL,
            text = DARK_TEXT,
            text_soft = DARK_TEXT_SOFT,
            field_border = Color(0xFF5F6368),
            tonal_background = Color(0xFF3A4A66),
            tonal_text = Color(0xFFD2E3FC),
            inactive_background = Color(0xFF3C4043),
            tooltip_text = Color.Black,
            error_text = Color(0xFFFF6B6B),
            link_text = Color(0xFF8AB4F8),
            icon = Color.LightGray,
            icon_inactive = Color.LightGray.copy(alpha = 0.7f),
            icon_warning = Color(0xFFE0B84C),
            danger_dark = Color(0xFFEF5350),
            advice_background = Color(0xFF24401F),
            advice_text = Color(0xFFCDE8C3),
            outline = Color.LightGray,
            divider = Color(0xFF5F6368),
            scrollbar = Color.White.copy(alpha = 0.30f),
            scrollbar_hover = Color.White.copy(alpha = 0.65f),
            chat_scrollbar = Color(0xFF9AA0A6),
            chat_scrollbar_hover = Color(0xFFE8EAED),
            chat_scrollbar_line = Color(0xFF202124),
            drop_area_background = Color(0xFF3C4043)
        ),
        status = StatusColors(
            state_button_background = Color(0xFF3C4043),
            database_encrypted = Color(0xFF5BD46B),
            database_not_encrypted = Color(0xFF8FA8E0)
        ),
        lists = ListColors(
            selected_row_background = Color(0x408AB4F8),
            avatar_border = Color.LightGray,
            // HINT: the text on these is light in this look, so the backgrounds are darker
            unread_badge_background = Color(0xFF1E8E3E),
            unread_badge_outline = Color.LightGray,
            peer_count_background = Color(0xFF5F6368),
            peer_role_founder = Color(0xFFB0308F),
            peer_role_moderator = Color(0xFF2E8B57),
            peer_role_observer = Color(0xFF3A6FD8),
            friend_name_in_chat = Color(0xFFFF8FA3)
        ),
        // HINT: 7 light colors that follow the rules above PeerNameColors in
        //       AppColors.kt, checked against the dark bubbles of this look
        peers = PeerNameColors(
            name_colors = listOf(
                Color(0xFFFFA08F), // salmon
                Color(0xFFD0C943), // yellow
                Color(0xFF46B946), // green
                Color(0xFF64D8C7), // turquoise
                Color(0xFF0AA9FF), // blue
                Color(0xFFBFB8FF), // lavender
                Color(0xFFFF66D1)  // pink
            ),
            fallback = Color(0xFF0AA9FF)
        ),
        chat = ChatBubbleColors(
            my_message = Color(0xFF1F3B38),
            others_message = DARK_PANEL,
            others_private_message = Color(0xFF3A2F1B),
            // HINT: small colored names are hard to read on the dark bubbles,
            //       so a name is dark text on a pill in the color of the peer
            sender_name_on_pill = Color(0xFF101214),
            time_text = DARK_TEXT_SOFT,
            message_text = DARK_TEXT,
            delivery_checkmark = Color(0xFF6CC4E3),
            push_checkmark = Color(0xFF6CC4E3),
            synced_text = Color(0xFFE6A8DF),
            private_marker_text = Color(0xFFF0C27A),
            action_bar_border = Color.White.copy(alpha = 0.12f),
            own_reaction_background = Color(0xFF1F4A42),
            own_reaction_border = Color(0xFF3FBFA8),
            friend_reaction_background = Color(0xFF202124),
            friend_reaction_border = Color(0xFF55585C),
            search_mark_background = Color(0xFFF5C842),
            quote_background = Color(0xFF3C4043),
            input_icon = Color.LightGray,
            emoji_text = DARK_TEXT,
            emoji_suggestion_border = Color.LightGray,
            emoji_suggestion_divider = Color(0xFF5F6368)
        ),
        roles = GroupRoleColors(
            founder_border = Color(0xFFE07A5F),
            founder_badge_background = Color(0xFF4A2A20),
            founder_badge_text = Color(0xFFFFB8A0),
            moderator_border = Color(0xFF6FA0E0),
            moderator_badge_background = Color(0xFF1F3350),
            moderator_badge_text = Color(0xFFA9C8F5)
        ),
        private_lock = PrivateLockColors(
            banner_background = Color(0xFF3A2F1B),
            banner_border = Color(0xFF6B5324),
            input_background = Color(0xFF3A2F1B),
            send_text = Color(0xFFFFB877),
            change_button_background = DARK_PANEL,
            offline_banner_background = Color(0xFF3C4043),
            offline_input_background = Color(0xFF3C4043),
            offline_text = DARK_TEXT_SOFT,
            notice_background = Color(0xFF1E3A2A),
            notice_text = Color(0xFF9BE0B4),
            error_background = Color(0xFF4A2523),
            error_text = Color(0xFFFFB4AB)
        ),
        file = FileColors(
            tile_background = Color(0xFF2B4450),
            tile_text = Color(0xFFA8D8EA),
            error_background = Color(0xFF4A2523),
            error_text = Color(0xFFFFB4AB),
            progress_track = Color.White.copy(alpha = 0.12f),
            card_background = DARK_PANEL,
            card_border = Color.White.copy(alpha = 0.16f),
            extension_text = DARK_TEXT,
            extension_border = Color.LightGray
        ),
        audio = AudioColors(
            accent = Color(0xFF6CC4E3),
            play_button_disabled = Color.White.copy(alpha = 0.18f),
            play_icon = Color.Black,
            card_tint = Color.White.copy(alpha = 0.08f),
            waveform_unplayed = Color.White.copy(alpha = 0.22f)
        ),
        call = CallColors(
            video_box_border = Color(0xFF8A8F94),
            // HINT: an option that is off must still be seen on the dark window
            option_off = Color.LightGray,
            bitrate_mode_off = Color.LightGray
        ),
        // HINT: the profiler picks its "..._on_dark" colors by itself when
        //       is_light is false, only the empty packet box is named here
        netprof = NetprofColors(
            heat_none = Color(0xFF3C4043)
        )
    ),
    chat_background = ChatBackgroundLook(
        picture = null,
        color = Color(0xFF0B141A),
        pattern_tile = "chat_pattern_tile_dark.png"
    )
)

/**
 * All looks that the user can choose in the settings, in the order of
 * the list there. To add a look, make an AppLook and add it here.
 */
val ALL_LOOKS: List<AppLook> = listOf(DEFAULT_LOOK, DARK_LOOK)

/**
 * The look that is saved in the settings. If nothing is saved (or the
 * saved look does not exist any more) it is the first look of ALL_LOOKS.
 */
fun chosen_look(): AppLook
{
    var saved_name = ""
    try
    {
        saved_name = global_prefs.get(PREF_LOOK_NAME, "")
    }
    catch (_: Exception)
    {
        // HINT: the settings can not be read, the first look is used
    }
    for (look in ALL_LOOKS)
    {
        if (look.name == saved_name)
        {
            return look
        }
    }
    return ALL_LOOKS[0]
}

/**
 * Saves the choice and switches the app to that look at once.
 */
fun choose_look(look: AppLook)
{
    try
    {
        global_prefs.put(PREF_LOOK_NAME, look.name)
    }
    catch (_: Exception)
    {
        // HINT: the look is still switched, it is only not remembered
    }
    AppTheme.use_look(look)
}

/**
 * Switches the app to the look that is saved in the settings. Call it once when the app starts.
 */
fun use_chosen_look()
{
    AppTheme.use_look(chosen_look())
}
