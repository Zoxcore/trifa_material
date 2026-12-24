@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection", "PackageDirectoryMismatch")

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.IgnoredErrors
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.HelperFiletransfer.byteCountToDisplaySize
import com.zoffcc.applications.trifa.HelperOSFile.show_containing_dir_in_explorer
import com.zoffcc.applications.trifa.HelperOSFile.show_file_in_explorer_or_open
import java.io.File

// HINT: sizes that only this file uses
private val WAVEFORM_BAR_CORNER_RADIUS = 1.5.dp
private val WAVEFORM_HANDLE_RADIUS = 5.dp
private val WAVEFORM_VERTICAL_MARGIN = 6.dp

// ---------------------------------------------------------------------------
// Inline player for audio files that arrived as a file transfer.
//
// The bubble keeps the normal chat colours. Only the *contents* of the file
// transfer bubble are different: a play button, a waveform strip, a time row
// and the file name.
//
// This file only draws and forwards clicks. Decoding lives in
// AudioWaveformExtractor and playback lives in AudioBubblePlayer, so a long
// list of audio messages stays cheap to scroll.
// ---------------------------------------------------------------------------

// Total width of the player block inside the bubble.
val AUDIO_BUBBLE_WIDTH = 300.dp

// Round play / pause button on the left.
val AUDIO_PLAY_BUTTON_SIZE = 36.dp

// Gap between the button and the waveform.
val AUDIO_PLAY_BUTTON_GAP = 10.dp

// Height of the waveform strip.
val AUDIO_WAVEFORM_HEIGHT = 34.dp

// The waveform is always drawn with this many bars. If the strip is too
// narrow the bars are scaled down, they are never clipped.
const val AUDIO_WAVEFORM_BAR_COUNT = 40
val AUDIO_WAVEFORM_BAR_WIDTH = 3.dp
val AUDIO_WAVEFORM_BAR_GAP = 2.dp

// Even silence gets a small bar so the strip never looks broken.
val AUDIO_WAVEFORM_MIN_BAR_HEIGHT = 3.dp

// Amplitude used for every bar when we have no real waveform yet.
const val AUDIO_WAVEFORM_PLACEHOLDER_AMPLITUDE = 0.16f

// Smallest amplitude we allow for a real peak, so quiet parts stay visible.
const val AUDIO_WAVEFORM_MIN_AMPLITUDE = 0.12f

// Shown when the duration is not known yet.
const val AUDIO_TIME_UNKNOWN = "--:--"

/**
 * The audio player block shown inside a finished file transfer bubble.
 *
 * [fullpath] is the file on disk. [ui_scale] is the normal chat UI scale.
 *
 * Clicking the block still opens the file, exactly like the old paperclip
 * icon did, so nothing is lost for formats we cannot play.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AudioBubble(fullpath: String, ui_scale: Float)
{
    val player_width = AUDIO_BUBBLE_WIDTH * ui_scale

    // Load the waveform in the background. Until it arrives, and for formats
    // we cannot read, the strip stays a flat placeholder.
    var waveform by remember(fullpath) { mutableStateOf<AudioWaveformData?>(null) }
    LaunchedEffect(fullpath) {
        waveform = AudioWaveformExtractor.load(fullpath)
    }

    val peaks = waveform?.peaks
    val can_play = AudioWaveformExtractor.is_supported(fullpath)

    // Reading these here makes the bubble recompose while the clip plays.
    val is_active = AudioBubblePlayer.is_active(fullpath)
    val is_playing = is_active && AudioBubblePlayer.is_playing
    val is_loading = is_active && AudioBubblePlayer.is_loading
    val has_error = is_active && AudioBubblePlayer.has_error

    // While the user drags on the strip we show the drag position instead of
    // the playback position. -1 means "not dragging".
    var scrub_fraction by remember(fullpath) { mutableStateOf(-1f) }

    var shown_duration = 0L
    if (waveform != null)
    {
        shown_duration = waveform!!.duration_ms
    }
    if (is_active && (AudioBubblePlayer.duration_ms > 0L))
    {
        shown_duration = AudioBubblePlayer.duration_ms
    }

    var shown_position = 0L
    if (is_active)
    {
        shown_position = AudioBubblePlayer.position_ms
    }

    var played_fraction = 0f
    if (shown_duration > 0L)
    {
        played_fraction = shown_position.toFloat() / shown_duration.toFloat()
    }
    if (scrub_fraction >= 0f)
    {
        played_fraction = scrub_fraction
    }

    val time_text = if ((waveform == null) && !is_active)
    {
        AUDIO_TIME_UNKNOWN
    }
    else
    {
        format_audio_time(shown_position) + " / " + format_audio_time(shown_duration)
    }

    Column(
        modifier = Modifier
            .width(player_width)
            .combinedClickable(
                onClick = {
                    show_file_in_explorer_or_open(fullpath)
                },
                onLongClick = {
                    show_containing_dir_in_explorer(fullpath)
                }
            )
    ) {
        // ---- row 1: play button + waveform ----
        Row(verticalAlignment = Alignment.CenterVertically) {
            AudioPlayButton(
                is_playing = is_playing,
                is_enabled = can_play && !is_loading,
                ui_scale = ui_scale,
                on_click = {
                    // Hand over the length we already show. Compressed files
                    // do not report it, and the player needs it for seeking.
                    AudioBubblePlayer.toggle(fullpath, shown_duration)
                }
            )
            Spacer(Modifier.width(AUDIO_PLAY_BUTTON_GAP * ui_scale))
            AudioWaveformStrip(
                peaks = peaks,
                played_fraction = played_fraction,
                show_handle = scrub_fraction >= 0f,
                on_scrub = if (is_active && !is_loading && !has_error)
                {
                    { fraction, commit ->
                        if (commit)
                        {
                            scrub_fraction = -1f
                            AudioBubblePlayer.seek(fraction)
                        }
                        else
                        {
                            scrub_fraction = fraction
                        }
                    }
                }
                else
                {
                    null
                },
                modifier = Modifier
                    .weight(1f)
                    .height(AUDIO_WAVEFORM_HEIGHT * ui_scale)
            )
        }

        Spacer(Modifier.height(AppTheme.spacing.small_minus * ui_scale))

        // ---- row 2: time on the left, status or speed on the right ----
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppText(
                text = time_text,
                fontSize = AppTheme.text.very_small * ui_scale,
                color = AppTheme.colors.chat.time_text
            )
            Spacer(Modifier.weight(1f))
            if (has_error)
            {
                AudioChip(text = i18n("ui.audio.cannot_play"), ui_scale = ui_scale)
            }
            else if (is_active)
            {
                AudioChip(
                    text = AudioBubblePlayer.speed_label(),
                    ui_scale = ui_scale,
                    on_click = {
                        AudioBubblePlayer.cycle_speed()
                    }
                )
            }
            else if (peaks == null)
            {
                AudioChip(text = i18n("ui.audio.no_preview"), ui_scale = ui_scale)
            }
        }

        Spacer(Modifier.height(AppTheme.spacing.tiny * ui_scale))

        // ---- row 3: file name and size ----
        AppText(
            text = audio_file_label(fullpath),
            fontSize = AppTheme.text.tiny * ui_scale,
            color = AppTheme.colors.chat.time_text,
            maxLines = 1
        )
    }
}

/**
 * Builds the small "name (size)" line shown under the player.
 * Any problem reading the file falls back to just the name.
 */
fun audio_file_label(fullpath: String): String
{
    var name = fullpath
    try
    {
        name = File(fullpath).name
    }
    catch(e: Exception)
    {
        IgnoredErrors.log("AudioBubble.kt:audio_file_label", e)
    }

    var size_text = ""
    try
    {
        size_text = byteCountToDisplaySize(File(fullpath).length())
    }
    catch(e: Exception)
    {
        IgnoredErrors.log("AudioBubble.kt:audio_file_label#2", e)
    }

    if (size_text.isEmpty())
    {
        return name
    }
    return name + " (" + size_text + ")"
}

/**
 * The round play / pause button. When [is_enabled] is false it is drawn in a
 * muted colour and does nothing, which is the state for formats we cannot
 * decode.
 */
@Composable
fun AudioPlayButton(is_playing: Boolean,
                    is_enabled: Boolean,
                    ui_scale: Float,
                    on_click: () -> Unit)
{
    val background = if (is_enabled)
    {
        AppTheme.colors.audio.accent
    }
    else
    {
        AppTheme.colors.audio.play_button_disabled
    }

    val icon = if (is_playing)
    {
        Icons.Filled.Pause
    }
    else
    {
        Icons.Filled.PlayArrow
    }

    Surface(
        shape = CircleShape,
        color = background,
        modifier = Modifier
            .size(AUDIO_PLAY_BUTTON_SIZE * ui_scale)
            .clickable(enabled = is_enabled) {
                on_click()
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = if (is_playing)
            {
                "pause"
            }
            else
            {
                "play"
            },
            tint = AppTheme.colors.audio.play_icon,
            modifier = Modifier.padding(AppTheme.spacing.small_minus * ui_scale)
        )
    }
}

/**
 * A small rounded label, used for the playback speed and for status hints.
 * When [on_click] is given the label can be tapped.
 */
@Composable
fun AudioChip(text: String, ui_scale: Float, on_click: (() -> Unit)? = null)
{
    // The click handler goes on first so the whole chip is clickable,
    // including its padding.
    var modifier: Modifier = Modifier
    if (on_click != null)
    {
        modifier = modifier.clickable {
            on_click()
        }
    }
    modifier = modifier.padding(start = AppTheme.spacing.small * ui_scale,
        end = AppTheme.spacing.small * ui_scale,
        top = AppTheme.spacing.tiny * ui_scale,
        bottom = AppTheme.spacing.tiny * ui_scale)

    Surface(
        shape = CircleShape,
        color = AppTheme.colors.audio.card_tint
    ) {
        AppText(
            text = text,
            fontSize = AppTheme.text.tiny * ui_scale,
            color = AppTheme.colors.chat.time_text,
            modifier = modifier
        )
    }
}

/**
 * Works out where the bars start and how wide they are all together.
 *
 * The drawing code and the touch code both use this, so a tap or a drag maps
 * to exactly the position the bars are drawn at.
 *
 * Returns [start_x, total_width] in pixels.
 */
fun audio_waveform_bar_area(width: Float, bar_width: Float, bar_gap: Float): FloatArray
{
    var scaled_bar_width = bar_width
    var scaled_bar_gap = bar_gap
    var total = (AUDIO_WAVEFORM_BAR_COUNT * scaled_bar_width) +
            ((AUDIO_WAVEFORM_BAR_COUNT - 1) * scaled_bar_gap)
    if (total > width)
    {
        val scale = width / total
        scaled_bar_width = scaled_bar_width * scale
        scaled_bar_gap = scaled_bar_gap * scale
        total = width
    }
    val start_x = (width - total) / 2f
    return floatArrayOf(start_x, total, scaled_bar_width, scaled_bar_gap)
}

/**
 * Turns an x position inside the strip into a fraction of the clip, 0..1.
 */
fun audio_waveform_fraction_at(x: Float, width: Float, bar_width: Float, bar_gap: Float): Float
{
    val area = audio_waveform_bar_area(width, bar_width, bar_gap)
    val start_x = area[0]
    val total = area[1]
    if (total <= 0f)
    {
        return 0f
    }
    var fraction = (x - start_x) / total
    if (fraction < 0f)
    {
        fraction = 0f
    }
    if (fraction > 1f)
    {
        fraction = 1f
    }
    return fraction
}

/**
 * Draws the waveform as a row of rounded vertical bars.
 *
 * [peaks] holds one amplitude per bar, each in the range 0..1. When it is
 * null, or shorter than the bar count, a flat placeholder is drawn instead.
 *
 * [played_fraction] is how much of the clip has been played, 0..1. Bars left
 * of that position use the accent colour, the rest use a neutral track.
 *
 * [on_scrub] is called while the user taps or drags on the strip. The second
 * argument is true when the gesture finished and the player should seek.
 * When it is null the strip does not react to touch.
 *
 * This composable does no I/O. It only draws the array it is given.
 */
@Composable
fun AudioWaveformStrip(peaks: FloatArray?,
                       played_fraction: Float,
                       show_handle: Boolean,
                       on_scrub: ((Float, Boolean) -> Unit)?,
                       modifier: Modifier = Modifier)
{
    val played_color = AppTheme.colors.audio.accent
    val unplayed_color = AppTheme.colors.audio.waveform_unplayed
    val has_peaks = (peaks != null) && (peaks.size > 0)

    var touch_modifier: Modifier = Modifier
    if (on_scrub != null)
    {
        touch_modifier = Modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = audio_waveform_fraction_at(
                        offset.x, size.width.toFloat(),
                        AUDIO_WAVEFORM_BAR_WIDTH.toPx(), AUDIO_WAVEFORM_BAR_GAP.toPx())
                    on_scrub(fraction, true)
                }
            }
            .pointerInput(Unit) {
                // Remember the last dragged position so releasing the drag
                // seeks to where the user actually let go.
                var last_fraction = 0f
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        last_fraction = audio_waveform_fraction_at(
                            offset.x, size.width.toFloat(),
                            AUDIO_WAVEFORM_BAR_WIDTH.toPx(), AUDIO_WAVEFORM_BAR_GAP.toPx())
                        on_scrub(last_fraction, false)
                    },
                    onDragEnd = {
                        on_scrub(last_fraction, true)
                    },
                    onDragCancel = {
                        on_scrub(last_fraction, true)
                    },
                    onHorizontalDrag = { change, _ ->
                        last_fraction = audio_waveform_fraction_at(
                            change.position.x, size.width.toFloat(),
                            AUDIO_WAVEFORM_BAR_WIDTH.toPx(), AUDIO_WAVEFORM_BAR_GAP.toPx())
                        on_scrub(last_fraction, false)
                    }
                )
            }
    }

    Canvas(modifier = modifier.then(touch_modifier)) {
        val width = size.width
        val height = size.height
        if ((width <= 0f) || (height <= 0f))
        {
            return@Canvas
        }

        val area = audio_waveform_bar_area(width,
            AUDIO_WAVEFORM_BAR_WIDTH.toPx(), AUDIO_WAVEFORM_BAR_GAP.toPx())
        val start_x = area[0]
        val total = area[1]
        val bar_width = area[2]
        val bar_gap = area[3]

        var x = start_x
        var fraction = played_fraction
        if (fraction < 0f)
        {
            fraction = 0f
        }
        if (fraction > 1f)
        {
            fraction = 1f
        }
        val played_x = start_x + (fraction * total)
        val middle = height / 2f
        val max_bar_height = height - (WAVEFORM_VERTICAL_MARGIN.toPx())
        val min_bar_height = AUDIO_WAVEFORM_MIN_BAR_HEIGHT.toPx()

        for (i in 0 until AUDIO_WAVEFORM_BAR_COUNT)
        {
            var amplitude = AUDIO_WAVEFORM_PLACEHOLDER_AMPLITUDE
            if (has_peaks && (i < peaks!!.size))
            {
                amplitude = peaks[i]
            }
            if (amplitude < AUDIO_WAVEFORM_MIN_AMPLITUDE)
            {
                amplitude = AUDIO_WAVEFORM_MIN_AMPLITUDE
            }
            if (amplitude > 1f)
            {
                amplitude = 1f
            }

            var bar_height = max_bar_height * amplitude
            if (bar_height < min_bar_height)
            {
                bar_height = min_bar_height
            }

            val is_played = has_peaks && ((x + (bar_width / 2f)) <= played_x)
            val color = if (is_played)
            {
                played_color
            }
            else
            {
                unplayed_color
            }

            var radius = WAVEFORM_BAR_CORNER_RADIUS.toPx()
            if (radius > (bar_width / 2f))
            {
                radius = bar_width / 2f
            }

            drawRoundRect(
                color = color,
                topLeft = Offset(x, middle - (bar_height / 2f)),
                size = Size(bar_width, bar_height),
                cornerRadius = CornerRadius(radius, radius)
            )

            x = x + bar_width + bar_gap
        }

        if (show_handle && has_peaks)
        {
            drawCircle(
                color = played_color,
                radius = WAVEFORM_HANDLE_RADIUS.toPx(),
                center = Offset(played_x, middle)
            )
        }
    }
}
