@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.design

import androidx.compose.ui.graphics.Color
import global_prefs

/*
 * The looks that the app has.
 *
 *   DEFAULT_LOOK   the light look (in AppTheme.kt, the values are the
 *                  defaults in AppColors.kt)
 *   DARK_LOOK      a dark look. It is a FIRST DRAFT: the main colors are
 *                  dark, some smaller parts still have their light colors.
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
    display_name = "Dark (first draft)",
    is_light = false,
    colors = AppColors(
        base = BaseColors(
            primary = Color(0xFF8AB4F8),
            on_primary = Color.Black,
            window_background = DARK_WINDOW,
            text_field_background = DARK_PANEL,
            panel_background = DARK_PANEL,
            text = DARK_TEXT,
            tooltip_text = Color.Black,
            link_text = Color(0xFF8AB4F8),
            icon = Color.LightGray,
            icon_inactive = Color.LightGray.copy(alpha = 0.7f),
            outline = Color.LightGray,
            divider = Color(0xFF5F6368),
            drop_area_background = Color(0xFF3C4043)
        ),
        status = StatusColors(
            state_button_background = Color(0xFF3C4043)
        ),
        lists = ListColors(
            avatar_border = Color.LightGray,
            unread_badge_outline = Color.LightGray,
            peer_count_background = Color(0xFF5F6368),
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
            time_text = DARK_TEXT_SOFT,
            message_text = DARK_TEXT,
            synced_text = Color(0xFFE6A8DF),
            private_marker_text = Color(0xFFF0C27A),
            input_icon = Color.LightGray,
            emoji_text = DARK_TEXT,
            emoji_suggestion_border = Color.LightGray,
            emoji_suggestion_divider = Color(0xFF5F6368)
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
