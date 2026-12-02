@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection", "PackageDirectoryMismatch")

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoffcc.applications.trifa.HelperFiletransfer.byteCountToDisplaySize
import com.zoffcc.applications.trifa.HelperOSFile.show_containing_dir_in_explorer
import com.zoffcc.applications.trifa.HelperOSFile.show_file_in_explorer_or_open
import java.io.File

// ---------------------------------------------------------------------------
// Inline player for audio files that arrived as a file transfer.
//
// The bubble keeps the normal chat colours. Only the *contents* of the file
// transfer bubble are different: a play button, a waveform strip, a time row
// and the file name.
//
// This file only draws. It never decodes audio and it never opens a file
// handle, so a long list of audio messages stays cheap to scroll.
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
 * icon did, so nothing is lost for formats we cannot play yet.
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
    val time_text = if (waveform == null)
    {
        AUDIO_TIME_UNKNOWN
    }
    else
    {
        format_audio_time(0L) + " / " + format_audio_time(waveform!!.duration_ms)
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
                is_playing = false,
                is_enabled = false,
                ui_scale = ui_scale,
                on_click = {
                    // Playback is added in a later step.
                }
            )
            Spacer(Modifier.width(AUDIO_PLAY_BUTTON_GAP * ui_scale))
            AudioWaveformStrip(
                peaks = peaks,
                played_fraction = 0f,
                show_handle = false,
                modifier = Modifier
                    .weight(1f)
                    .height(AUDIO_WAVEFORM_HEIGHT * ui_scale)
            )
        }

        Spacer(Modifier.height(6.dp * ui_scale))

        // ---- row 2: time on the left, status chip on the right ----
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = time_text,
                fontSize = 10.sp * ui_scale,
                color = ChatColorsConfig.TIME_TEXT
            )
            Spacer(Modifier.weight(1f))
            if (peaks == null)
            {
                AudioChip(text = "no preview", ui_scale = ui_scale)
            }
        }

        Spacer(Modifier.height(2.dp * ui_scale))

        // ---- row 3: file name and size ----
        Text(
            text = audio_file_label(fullpath),
            fontSize = 9.sp * ui_scale,
            color = ChatColorsConfig.TIME_TEXT,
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
    catch(_: Exception)
    {
    }

    var size_text = ""
    try
    {
        size_text = byteCountToDisplaySize(File(fullpath).length())
    }
    catch(_: Exception)
    {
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
 * decode yet.
 */
@Composable
fun AudioPlayButton(is_playing: Boolean,
                    is_enabled: Boolean,
                    ui_scale: Float,
                    on_click: () -> Unit)
{
    val background = if (is_enabled)
    {
        MaterialTheme.colors.primary
    }
    else
    {
        Color.Black.copy(alpha = 0.18f)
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
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = "play",
            tint = Color.White,
            modifier = Modifier.padding(6.dp * ui_scale)
        )
    }
}

/**
 * A small rounded label, used for the playback speed and for the
 * "no preview" hint.
 */
@Composable
fun AudioChip(text: String, ui_scale: Float)
{
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.06f)
    ) {
        Text(
            text = text,
            fontSize = 9.sp * ui_scale,
            color = ChatColorsConfig.TIME_TEXT,
            modifier = Modifier.padding(start = 8.dp * ui_scale,
                end = 8.dp * ui_scale,
                top = 2.dp * ui_scale,
                bottom = 2.dp * ui_scale)
        )
    }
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
 * This composable does no I/O. It only draws the array it is given.
 */
@Composable
fun AudioWaveformStrip(peaks: FloatArray?,
                       played_fraction: Float,
                       show_handle: Boolean,
                       modifier: Modifier = Modifier)
{
    val played_color = MaterialTheme.colors.primary
    val unplayed_color = Color.Black.copy(alpha = 0.13f)
    val has_peaks = (peaks != null) && (peaks.size > 0)

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        if ((width <= 0f) || (height <= 0f))
        {
            return@Canvas
        }

        val bar_count = AUDIO_WAVEFORM_BAR_COUNT
        var bar_width = AUDIO_WAVEFORM_BAR_WIDTH.toPx()
        var bar_gap = AUDIO_WAVEFORM_BAR_GAP.toPx()
        var total = (bar_count * bar_width) + ((bar_count - 1) * bar_gap)

        if (total > width)
        {
            // Scale the strip down so every bar always fits.
            val scale = width / total
            bar_width = bar_width * scale
            bar_gap = bar_gap * scale
            total = width
        }

        var x = (width - total) / 2f
        val start_x = x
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
        val max_bar_height = height - (6.dp.toPx())
        val min_bar_height = AUDIO_WAVEFORM_MIN_BAR_HEIGHT.toPx()

        for (i in 0 until bar_count)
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

            var radius = 1.5.dp.toPx()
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
                radius = 5.dp.toPx(),
                center = Offset(played_x, middle)
            )
        }
    }
}
