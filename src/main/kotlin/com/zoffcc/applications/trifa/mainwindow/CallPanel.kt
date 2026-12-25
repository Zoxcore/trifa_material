@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.OpenInFull
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppIconButton
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.IgnoredErrors
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.NoiseAware
import androidx.compose.material.icons.filled.RawOff
import androidx.compose.material.icons.filled.VideoLabel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import com.zoffcc.applications.ffmpegav.AVActivity
import com.zoffcc.applications.trifa.AVState
import com.zoffcc.applications.trifa.HelperGeneric.ngc_video_frame_last_incoming_ts
import com.zoffcc.applications.trifa.MainActivity.Companion.PREF__audio_input_filter
import com.zoffcc.applications.trifa.MainActivity.Companion.PREF__do_not_sync_av
import com.zoffcc.applications.trifa.MainActivity.Companion.PREF__v4l2_capture_force_mjpeg
import com.zoffcc.applications.trifa.MainActivity.Companion.PREF__video_bitrate_mode
import com.zoffcc.applications.trifa.MainActivity.Companion.accept_incoming_av_call
import com.zoffcc.applications.trifa.MainActivity.Companion.decline_incoming_av_call
import com.zoffcc.applications.trifa.MainActivity.Companion.set_toxav_video_sending_quality
import com.zoffcc.applications.trifa.TAG
import com.zoffcc.applications.trifa.VideoBox
import com.zoffcc.applications.trifa.ui.Tooltip
import com.zoffcc.applications.trifa.mainwindow.TopBarCard
import androidx.compose.ui.text.style.TextOverflow

/*
 * The call area in the top bar.
 *
 * Incoming call: shows who calls, with an accept and a decline button.
 * Otherwise:     shows the incoming video, the small call option icons and our own video.
 *
 * Each part is split in two: the function with the short name reads the
 * call state and does what a click asks for, the ...Layout function
 * only draws.
 */

private const val TAG = "trifa.CallPanel"

private val VIDEO_PLACEHOLDER_ICON_SIZE = 26.dp
// HINT: the space between the edge of the call card and its parts.
//       The card is 124 high, so 106 are left inside: a video box (88),
//       a gap (4) and the info text (14). Five option icons (18 each)
//       with four gaps (4 each) are 106 too
private val CALL_CARD_PADDING = 9.dp
private val CALL_OPTION_ICON_GAP = 4.dp
private val VIDEO_INFO_TEXT_GAP = 4.dp
// between the two parts of an info text: a dot in the middle of the line
private const val VIDEO_INFO_TEXT_SEPARATOR = " \u00B7 "
private val CALL_OPTION_OWN_VIDEO_ICON_INNER_PADDING = 2.dp
private val VIDEO_BOX_BORDER_WIDTH = 1.dp
private val VIDEO_POPOUT_ICON_SIZE = 20.dp

// HINT: as wide as the call card, so that the selectors next to it do
//       not move when a call comes in. The card is: 2 x 9 padding,
//       2 x 6 level bars, 174 + 141 video, 2 x 28 options, 4 x 8 gaps
private val INCOMING_CALL_BOX_WIDTH = 433.dp
private val INCOMING_CALL_BORDER_WIDTH = 5.dp
private val INCOMING_CALL_BORDER_CORNER_RADIUS = 25.dp
private val INCOMING_CALL_ROW_PADDING = 15.dp
private val INCOMING_CALL_ROW_PADDING_VERTICAL = 4.dp
private val INCOMING_CALL_BUTTON_SIDE_GAP = 70.dp
private val INCOMING_CALL_BUTTON_ICON_SIZE = 30.dp
private const val INCOMING_CALL_SPACER_WEIGHT = 0.3f

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CallPanel(videoInProcessor: VideoStreamProcessor)
{
    val current_callstate2 by avstatestorecallstate.stateFlow.collectAsState()
    when (current_callstate2.call_state)
    {
        AVState.CALL_STATUS.CALL_STATUS_INCOMING ->
        {
            IncomingCallBox()
        }
        AVState.CALL_STATUS.CALL_STATUS_NONE,
        AVState.CALL_STATUS.CALL_STATUS_CALLING,
        AVState.CALL_STATUS.CALL_STATUS_ENDING ->
        {
            // HINT: the level bars are only drawn while there is audio to show
            val show_audio_levels = !no_call_and_no_group_video(current_callstate2.call_state)
            // HINT: one card. The parts stand side by side with the same top edge:
            //       level bar | incoming video | call options | own video | level bar
            TopBarCard(modifier = Modifier.randomDebugBorder().height(AppTheme.sizes.top_bar_media_height)) {
                Row(modifier = Modifier.padding(CALL_CARD_PADDING),
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)) {
                    AudioLevelBarUpright(kind = AudioLevelKind.HEARD,
                        height = AppTheme.sizes.top_bar_video_height, active = show_audio_levels)
                    IncomingVideoBox(call_state = current_callstate2.call_state, videoInProcessor = videoInProcessor)
                    CallOptionIcons()
                    OwnVideoBox(call_state = current_callstate2.call_state,
                        in_popout_window = current_callstate2.video_out_popout)
                    AudioLevelBarUpright(kind = AudioLevelKind.SENT,
                        height = AppTheme.sizes.top_bar_video_height, active = show_audio_levels)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// incoming call
// ---------------------------------------------------------------------

@Composable
private fun IncomingCallBox()
{
    val caller_name: String? = CallActions.calling_friend_display_name()
    var title = i18n("ui.call.incoming")
    if ((caller_name != null) && (caller_name != ""))
    {
        title = i18n("ui.call.incoming_from") + " " + caller_name
    }
    IncomingCallLayout(
        title = title,
        onAccept = {
            val calling_friend_pk = avstatestore.state.call_with_friend_pubkey_get()
            if (calling_friend_pk != null)
            {
                accept_incoming_av_call(calling_friend_pk)
            }
        },
        onDecline = {
            if (avstatestore.state.call_with_friend_pubkey_get() != null)
            {
                decline_incoming_av_call()
            }
        }
    )
}

/**
 * Draws the box of an incoming call: who calls, an accept and a decline
 * button. It only uses its parameters.
 */
@Composable
fun IncomingCallLayout(title: String, onAccept: () -> Unit, onDecline: () -> Unit)
{
    Row {
        // HINT: as high as the video boxes and the selectors next to it
        Column(modifier = Modifier.height(AppTheme.sizes.top_bar_media_height).width(INCOMING_CALL_BOX_WIDTH)
            .dashedBorder(color = AppTheme.colors.call.incoming_call_border,
                strokeWidth = INCOMING_CALL_BORDER_WIDTH,
                cornerRadiusDp = INCOMING_CALL_BORDER_CORNER_RADIUS),
            verticalArrangement = Arrangement.Center) {
            Row(modifier = Modifier.padding(horizontal = INCOMING_CALL_ROW_PADDING, vertical = INCOMING_CALL_ROW_PADDING_VERTICAL)) {
                Spacer(Modifier.weight(INCOMING_CALL_SPACER_WEIGHT))
                AppText(modifier = Modifier.align(Alignment.CenterVertically),
                    fontSize = AppTheme.text.title_small,
                    textAlign = TextAlign.Center,
                    text = title)
                Spacer(Modifier.weight(INCOMING_CALL_SPACER_WEIGHT))
            }
            Row(modifier = Modifier.padding(horizontal = INCOMING_CALL_ROW_PADDING, vertical = INCOMING_CALL_ROW_PADDING_VERTICAL)) {
                Spacer(Modifier.width(INCOMING_CALL_BUTTON_SIDE_GAP))
                AppIconButton(
                    icon = Icons.Filled.Check,
                    iconTint = AppTheme.colors.call.accept,
                    iconSize = INCOMING_CALL_BUTTON_ICON_SIZE,
                    contentDescription = "start",
                    onClick = onAccept
                )
                Spacer(Modifier.weight(INCOMING_CALL_SPACER_WEIGHT))
                AppIconButton(
                    icon = Icons.Filled.Cancel,
                    iconTint = AppTheme.colors.call.decline,
                    iconSize = INCOMING_CALL_BUTTON_ICON_SIZE,
                    contentDescription = "cancel",
                    onClick = onDecline
                )
                Spacer(Modifier.width(INCOMING_CALL_BUTTON_SIDE_GAP))
            }
        }
    }
}

// ---------------------------------------------------------------------
// incoming video
// ---------------------------------------------------------------------

/**
 * What the box of the incoming video shows.
 */
enum class IncomingVideoKind
{
    // no call: the test picture
    PLACEHOLDER,
    // the video is shown in its own window: a check mark
    IN_POPOUT_WINDOW,
    // the running video
    VIDEO
}

@Composable
private fun IncomingVideoBox(call_state: AVState.CALL_STATUS, videoInProcessor: VideoStreamProcessor)
{
    var kind = IncomingVideoKind.VIDEO
    if (no_call_and_no_group_video(call_state))
    {
        kind = IncomingVideoKind.PLACEHOLDER
    }
    else if (avstatestorecallstate.state.video_in_popout)
    {
        kind = IncomingVideoKind.IN_POPOUT_WINDOW
    }
    // !! IMPORTANT !!
    // because for some reason the whole UI and all chat messages will repaint when this
    // element changes. i do not know why :-(
    val current_vplayfps_state by avstatestorevplayfpsstate.stateFlow.collectAsState()
    IncomingVideoBoxLayout(
        kind = kind,
        resolution_text = "" + current_vplayfps_state.incomingResolution,
        video = { video_modifier ->
            // HINT: round corners and the calm background of the placeholder,
            //       so the box does not look broken before the first picture
            VideoBox(processor = videoInProcessor,
                backgroundColor = AppTheme.colors.base.inactive_background,
                modifier = video_modifier.clip(AppTheme.shapes.medium_plus))
        }
    )
}

/**
 * Draws the box of the incoming video with the resolution below it.
 * [video] draws the running video, it gets the size of the box as a Modifier.
 */
@Composable
fun IncomingVideoBoxLayout(kind: IncomingVideoKind,
                           resolution_text: String,
                           video: @Composable (Modifier) -> Unit)
{
    Column {
        // HINT: a fixed size, the box does not grow when the window gets wider
        val box_modifier = Modifier.size(AppTheme.sizes.video_in_box_width, AppTheme.sizes.top_bar_video_height)
        val framed_box_modifier = box_modifier
            .clip(AppTheme.shapes.medium_plus)
            .border(VIDEO_BOX_BORDER_WIDTH, color = AppTheme.colors.call.video_box_border, AppTheme.shapes.medium_plus)
        if (kind == IncomingVideoKind.PLACEHOLDER)
        {
            // HINT: the Tooltip gets the size of the video box, the tile fills it
            Tooltip(text = i18n("ui.incoming_video"), modifier = box_modifier) {
                VideoPlaceholderTile(
                    modifier = Modifier.fillMaxSize()
                        .clip(AppTheme.shapes.medium_plus)
                        .border(VIDEO_BOX_BORDER_WIDTH, color = AppTheme.colors.call.video_box_border, AppTheme.shapes.medium_plus),
                    description = i18n("ui.incoming_video")
                )
            }
        }
        else if (kind == IncomingVideoKind.IN_POPOUT_WINDOW)
        {
            AppIconButton(
                modifier = framed_box_modifier,
                icon = Icons.Filled.Check,
                iconTint = AppTheme.colors.chat.delivery_checkmark,
                enabled = false,
                iconSize = VIDEO_POPOUT_ICON_SIZE,
                contentDescription = "Video in popout Window",
                onClick = {}
            )
        }
        else
        {
            video(box_modifier)
        }
        var info_text = resolution_text
        if (kind == IncomingVideoKind.PLACEHOLDER)
        {
            // HINT: no call, so there is nothing to tell
            info_text = ""
        }
        VideoInfoText(text = info_text, width = AppTheme.sizes.video_in_box_width)
    }
}

/**
 * A calm tile with a camera icon. It is shown in a video box while
 * there is no call.
 */
@Composable
private fun VideoPlaceholderTile(modifier: Modifier, description: String)
{
    Box(modifier = modifier.background(AppTheme.colors.base.inactive_background), contentAlignment = Alignment.Center) {
        Icon(
            modifier = Modifier.size(VIDEO_PLACEHOLDER_ICON_SIZE),
            imageVector = Icons.Default.Videocam,
            tint = AppTheme.colors.base.text_soft,
            contentDescription = description
        )
    }
}

/**
 * One small line of text below a video box (resolution, format). It is
 * as wide as the box and keeps its height with an empty [text], so
 * nothing moves when a call starts.
 */
@Composable
private fun VideoInfoText(text: String, width: Dp)
{
    AppText(text,
        fontSize = AppTheme.text.very_small,
        lineHeight = AppTheme.text.caption,
        color = AppTheme.colors.base.text_soft,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = VIDEO_INFO_TEXT_GAP)
            .size(width, AppTheme.sizes.video_stats_text_height),
        overflow = TextOverflow.Ellipsis,
        maxLines = 1)
}

/**
 * Joins the two parts of an info text with a dot between them.
 * An empty part is left out.
 */
fun video_info_text(first: String, second: String): String
{
    if (first.isEmpty())
    {
        return second
    }
    if (second.isEmpty())
    {
        return first
    }
    return first + VIDEO_INFO_TEXT_SEPARATOR + second
}

// ---------------------------------------------------------------------
// call options
// ---------------------------------------------------------------------

// the small option icons between the two video boxes
val CALL_OPTION_ICON_SIZE = 18.dp
val CALL_OPTION_ICON_SIDE_PADDING = 5.dp
// HINT: not wider than a column of option icons (18 + 2 x 5), or the
//       call card would get wider when a call starts
val CALL_STOP_ICON_SIZE = 28.dp
// the video quality has four steps: 0 (low) to 3 (super high)
const val VIDEO_BITRATE_MODE_COUNT = 4
fun video_bitrate_mode_colors(): List<Color>
{
    val c = AppTheme.colors.call
    return listOf(c.bitrate_mode_off, c.bitrate_mode_1, c.bitrate_mode_2, c.bitrate_mode_3)
}

/**
 * Options are saved as the numbers 0 (off) and 1 (on). This returns the other one.
 */
fun toggled_zero_one(value: Int): Int
{
    if (value == 0)
    {
        return 1
    }
    return 0
}

/**
 * The color of an option icon: one color for "on", another one for "off".
 */
fun call_option_color(is_on: Boolean): Color
{
    if (is_on)
    {
        return AppTheme.colors.call.option_on
    }
    return AppTheme.colors.call.option_off
}

/**
 * The things the user can click in the call options.
 */
enum class CallOption
{
    LARGE_INCOMING_VIDEO,
    LARGE_OWN_VIDEO,
    NOISE_SUPPRESSION,
    FORCE_MJPEG,
    AV_SYNC_OFF,
    VIDEO_QUALITY,
    H265_ENCODER,
    END_CALL
}

/**
 * How the call options are set right now.
 */
class CallOptionsState(
    val noise_suppression_on: Boolean,
    val force_mjpeg_on: Boolean,
    val av_sync_off: Boolean,
    // HINT: 0 (low) to VIDEO_BITRATE_MODE_COUNT - 1 (super high)
    val video_bitrate_mode: Int,
    val h265_encoder_on: Boolean,
    // HINT: true while a call is running, then the red "end call" button is shown
    val call_is_running: Boolean
)

/**
 * The option icons between the incoming video and our own video,
 * and the red button that ends a running call.
 */
@Composable
private fun CallOptionIcons()
{
    // HINT: the options live in MainActivity (PREF__...). These copies only make the icons redraw.
    var audio_filter_current_value by remember { mutableStateOf(PREF__audio_input_filter) }
    var video_force_mjpeg_value by remember { mutableStateOf(PREF__v4l2_capture_force_mjpeg) }
    var do_not_sync_av_value by remember { mutableStateOf(PREF__do_not_sync_av) }
    var video_bitrate_mode_value by remember { mutableStateOf(PREF__video_bitrate_mode) }
    var h265_encoder by remember { mutableStateOf(false) }
    val current_callstate3 by avstatestorecallstate.stateFlow.collectAsState()

    CallOptionIconsLayout(
        state = CallOptionsState(
            noise_suppression_on = (audio_filter_current_value == 1),
            force_mjpeg_on = (video_force_mjpeg_value == 1),
            av_sync_off = (do_not_sync_av_value == 1),
            video_bitrate_mode = video_bitrate_mode_value,
            h265_encoder_on = h265_encoder,
            call_is_running = (current_callstate3.call_state == AVState.CALL_STATUS.CALL_STATUS_CALLING)
        ),
        onOption = { option ->
            if (option == CallOption.LARGE_INCOMING_VIDEO)
            {
                avstatestorecallstate.video_in_popout_update(!avstatestorecallstate.state.video_in_popout)
            }
            else if (option == CallOption.LARGE_OWN_VIDEO)
            {
                avstatestorecallstate.video_out_popout_update(!avstatestorecallstate.state.video_out_popout)
            }
            else if (option == CallOption.NOISE_SUPPRESSION)
            {
                PREF__audio_input_filter = toggled_zero_one(PREF__audio_input_filter)
                audio_filter_current_value = PREF__audio_input_filter
                AVActivity.ffmpegav_apply_audio_filter(PREF__audio_input_filter)
            }
            else if (option == CallOption.FORCE_MJPEG)
            {
                PREF__v4l2_capture_force_mjpeg = toggled_zero_one(PREF__v4l2_capture_force_mjpeg)
                video_force_mjpeg_value = PREF__v4l2_capture_force_mjpeg
            }
            else if (option == CallOption.AV_SYNC_OFF)
            {
                PREF__do_not_sync_av = toggled_zero_one(PREF__do_not_sync_av)
                do_not_sync_av_value = PREF__do_not_sync_av
                CallActions.set_do_not_sync_av(PREF__do_not_sync_av)
                println("tox_set_do_not_sync_av:2: " + PREF__do_not_sync_av)
            }
            else if (option == CallOption.VIDEO_QUALITY)
            {
                video_bitrate_mode_value = switch_to_next_video_quality()
            }
            else if (option == CallOption.H265_ENCODER)
            {
                h265_encoder = h265_encoder.not()
                CallActions.set_video_encoder_h265(h265_encoder)
            }
            else if (option == CallOption.END_CALL)
            {
                CallActions.end_current_call()
            }
        }
    )
}

/**
 * Goes to the next video quality step, after the last step it starts
 * again with the first. Returns the new step. Never throws.
 */
private fun switch_to_next_video_quality(): Int
{
    var next_mode = PREF__video_bitrate_mode + 1
    if ((next_mode >= VIDEO_BITRATE_MODE_COUNT) || (next_mode < 0))
    {
        next_mode = 0
    }
    PREF__video_bitrate_mode = next_mode
    try
    {
        if (!savepathstore.isEnabled())
        {
            set_toxav_video_sending_quality(PREF__video_bitrate_mode)
        }
    }
    catch (e: java.lang.Exception)
    {
        IgnoredErrors.log("CallPanel.kt:switch_to_next_video_quality", e)
    }
    return PREF__video_bitrate_mode
}

/**
 * Draws the option icons. A click calls [onOption] with the option that
 * was clicked. It only uses its parameters.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CallOptionIconsLayout(state: CallOptionsState, onOption: (CallOption) -> Unit)
{
    // HINT: the option icons stand in two columns between the video
    //       boxes. They use the full height inside the call card
    Row(modifier = Modifier.fillMaxHeight()) {
        // HINT: both columns start at the top with the same gaps, so the
        //       icons of the two columns stand in the same lines
        Column(modifier = Modifier.fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(CALL_OPTION_ICON_GAP)) {
            CallOptionIcon(tooltip = i18n("ui.call.option_large_video"), icon = Icons.Default.Fullscreen,
                onClick = { onOption(CallOption.LARGE_INCOMING_VIDEO) })
            CallOptionIcon(tooltip = i18n("ui.call.option_noise"), icon = Icons.Default.NoiseAware,
                tint = call_option_color(state.noise_suppression_on),
                onClick = { onOption(CallOption.NOISE_SUPPRESSION) })
            CallOptionIcon(tooltip = i18n("ui.call.option_mjpeg"), icon = Icons.Default.RawOff,
                tint = call_option_color(state.force_mjpeg_on),
                onClick = { onOption(CallOption.FORCE_MJPEG) })
            CallOptionIcon(tooltip = i18n("ui.call.option_av_sync"), icon = Icons.Default.LinkOff,
                tint = call_option_color(state.av_sync_off),
                onClick = { onOption(CallOption.AV_SYNC_OFF) })
            CallOptionIcon(tooltip = i18n("ui.call.option_quality"), icon = Icons.Default.HighQuality,
                tint = video_bitrate_mode_colors()[state.video_bitrate_mode.coerceIn(0, VIDEO_BITRATE_MODE_COUNT - 1)],
                onClick = { onOption(CallOption.VIDEO_QUALITY) })
        }
        Column(modifier = Modifier.fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(CALL_OPTION_ICON_GAP)) {
            // HINT: next to the icon for the incoming video, with a similar icon
            // HINT: this icon fills more of its square than the icon for the
            //       incoming video, so it is drawn a little smaller
            CallOptionIcon(tooltip = i18n("ui.call.option_large_own_video"), icon = Icons.Default.OpenInFull,
                inner_padding = CALL_OPTION_OWN_VIDEO_ICON_INNER_PADDING,
                onClick = { onOption(CallOption.LARGE_OWN_VIDEO) })
            CallOptionIcon(tooltip = i18n("ui.call.option_h265"), icon = Icons.Default.VideoLabel,
                tint = call_option_color(state.h265_encoder_on),
                onClick = { onOption(CallOption.H265_ENCODER) })
            // HINT: the button to end a call is in the second column,
            //       there is room for it below the two icons
            if (state.call_is_running)
            {
                Icon(modifier = Modifier.size(CALL_STOP_ICON_SIZE)
                    .align(Alignment.CenterHorizontally)
                    .combinedClickable(onClick = { onOption(CallOption.END_CALL) }),
                    imageVector = Icons.Filled.Cancel,
                    tint = AppTheme.colors.call.recording_indicator,
                    contentDescription = "stop Call")
            }
        }
    }
}

/**
 * One small clickable option icon with a tooltip.
 * Without [tint] the icon has the normal icon color.
 * [inner_padding] makes the drawn icon smaller. The square that reacts
 * to the mouse keeps its size.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CallOptionIcon(tooltip: String, icon: ImageVector, tint: Color = LocalContentColor.current,
                           inner_padding: Dp = 0.dp, onClick: () -> Unit)
{
    Tooltip(text = tooltip) {
        Icon(
            modifier = Modifier
                .padding(horizontal = CALL_OPTION_ICON_SIDE_PADDING)
                .size(CALL_OPTION_ICON_SIZE)
                .combinedClickable(onClick = onClick)
                .padding(inner_padding),
            imageVector = icon,
            contentDescription = tooltip,
            tint = tint
        )
    }
}

// ---------------------------------------------------------------------
// own video
// ---------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OwnVideoBox(call_state: AVState.CALL_STATUS, in_popout_window: Boolean)
{
    // !! IMPORTANT !!
    // because for some reason the whole UI and all chat messages will repaint when this
    // element changes. i do not know why :-(
    val current_vicfps_state by avstatestorevcapfpsstate.stateFlow.collectAsState()
    OwnVideoBoxLayout(
        show_placeholder = (call_state == AVState.CALL_STATUS.CALL_STATUS_NONE),
        in_popout_window = in_popout_window,
        resolution_text = "" + current_vicfps_state.sourceResolution,
        format_text = "" + current_vicfps_state.sourceFormat,
        video = { video_modifier ->
            VideoManager.outgoingProcessor?.let {
                VideoBox(
                    processor = it,
                    backgroundColor = AppTheme.colors.base.inactive_background,
                    modifier = video_modifier.clip(AppTheme.shapes.medium_plus)
                )
            }
        }
    )
}

/**
 * Draws the box of our own video with the resolution and the format
 * below it. [video] draws the running video, it gets the size of the box
 * as a Modifier. With [in_popout_window] the video is shown in its own
 * window, and the box only has a check mark.
 */
@Composable
fun OwnVideoBoxLayout(show_placeholder: Boolean,
                      in_popout_window: Boolean,
                      resolution_text: String,
                      format_text: String,
                      video: @Composable (Modifier) -> Unit)
{
    val box_width = AppTheme.sizes.video_out_box_width_small
    val box_height = AppTheme.sizes.video_out_box_height_small
    Column {
        if (show_placeholder)
        {
            Tooltip(text = i18n("ui.call.own_video")) {
                VideoPlaceholderTile(
                    modifier = Modifier.size(box_width, box_height)
                        .clip(AppTheme.shapes.medium_plus)
                        .border(VIDEO_BOX_BORDER_WIDTH, color = AppTheme.colors.call.video_box_border, AppTheme.shapes.medium_plus),
                    description = i18n("ui.call.own_video")
                )
            }
        }
        else if (in_popout_window)
        {
            AppIconButton(
                modifier = Modifier.size(box_width, box_height)
                    .clip(AppTheme.shapes.medium_plus)
                    .border(VIDEO_BOX_BORDER_WIDTH, color = AppTheme.colors.call.video_box_border, AppTheme.shapes.medium_plus),
                icon = Icons.Filled.Check,
                iconTint = AppTheme.colors.chat.delivery_checkmark,
                enabled = false,
                iconSize = VIDEO_POPOUT_ICON_SIZE,
                contentDescription = "Video in popout Window",
                onClick = {}
            )
        }
        else
        {
            video(Modifier.size(box_width, box_height))
        }
        var info_text = video_info_text(resolution_text, format_text)
        if (show_placeholder)
        {
            // HINT: no call, so there is nothing to tell
            info_text = ""
        }
        VideoInfoText(text = info_text, width = box_width)
    }
}

// a group video counts as "running" until no video frame came in for this long
const val NGC_VIDEO_IDLE_AFTER_MS = 2000L

/**
 * True if there is no call and no group video right now. Then the video
 * boxes show the test picture and the audio level bars are hidden.
 */
fun no_call_and_no_group_video(call_state: AVState.CALL_STATUS): Boolean
{
    val no_call = (call_state == AVState.CALL_STATUS.CALL_STATUS_NONE)
    val group_video_idle = ((ngc_video_frame_last_incoming_ts + NGC_VIDEO_IDLE_AFTER_MS) < System.currentTimeMillis())
    return (no_call && group_video_idle)
}
