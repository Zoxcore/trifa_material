@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.AudioBar
import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.trifa.design.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/*
 * A slim upright level bar for the audio of a call, like the level
 * meter of a mixer. It fills from the bottom: green, then yellow, and
 * red when it is very loud.
 *
 * The audio threads write the levels with AudioBar.set_cur_value(), the
 * bar reads them a few times per second while it is shown.
 */

// HINT: sizes and numbers that only this file uses
val AUDIO_LEVEL_BAR_UPRIGHT_WIDTH = 6.dp
private val AUDIO_LEVEL_BAR_CORNER = 3.dp
// how often a shown bar reads its level
private const val AUDIO_LEVEL_POLL_INTERVAL_MS = 50L
// levels go from 0 to this value
private const val AUDIO_LEVEL_MAX = 100
// above these levels the bar turns yellow, and then red
private const val AUDIO_LEVEL_YELLOW_FROM = 75
private const val AUDIO_LEVEL_RED_FROM = 85

/**
 * Which audio a level bar shows.
 */
enum class AudioLevelKind
{
    // what we hear from the other side
    HEARD,
    // what our microphone sends
    SENT
}

/**
 * Returns the current level (0 to AUDIO_LEVEL_MAX) of [kind]. Never throws.
 */
fun read_audio_level(kind: AudioLevelKind): Int
{
    try
    {
        var level = 0
        if (kind == AudioLevelKind.HEARD)
        {
            level = AudioBar.get_cur_value(AudioBar.audio_out_bar)
        }
        else
        {
            level = AudioBar.get_cur_value(AudioBar.audio_in_bar)
        }
        return level.coerceIn(0, AUDIO_LEVEL_MAX)
    }
    catch (e: Exception)
    {
        IgnoredErrors.log("AudioLevelBarUpright.kt:read_audio_level", e)
    }
    return 0
}

/**
 * The level bar of [kind] with the given [height]. With [active] false
 * (no call) only an empty space of the same size is there, so nothing
 * moves when a call starts.
 */
@Composable
fun AudioLevelBarUpright(kind: AudioLevelKind, height: Dp, active: Boolean)
{
    if (active)
    {
        var level by remember { mutableStateOf(0) }
        // HINT: this loop only runs while the bar is shown
        LaunchedEffect(kind) {
            while (isActive)
            {
                level = read_audio_level(kind)
                delay(AUDIO_LEVEL_POLL_INTERVAL_MS)
            }
        }
        AudioLevelBarUprightLayout(level = level, height = height)
    }
    else
    {
        Spacer(modifier = Modifier.size(AUDIO_LEVEL_BAR_UPRIGHT_WIDTH, height))
    }
}

/**
 * Draws the bar for [level] (0 to AUDIO_LEVEL_MAX).
 * It only uses its parameters.
 */
@Composable
fun AudioLevelBarUprightLayout(level: Int, height: Dp)
{
    val safe_level = level.coerceIn(0, AUDIO_LEVEL_MAX)
    val green = AppTheme.colors.status.self_online_udp
    val yellow = AppTheme.colors.status.self_online_tcp
    val red = AppTheme.colors.base.danger_dark
    Box(modifier = Modifier.size(AUDIO_LEVEL_BAR_UPRIGHT_WIDTH, height)
        .clip(RoundedCornerShape(AUDIO_LEVEL_BAR_CORNER))
        .background(AppTheme.colors.status.state_button_background)
        .drawBehind {
            draw_level_part(from_level = 0, to_level = minOf(safe_level, AUDIO_LEVEL_YELLOW_FROM), color = green)
            draw_level_part(from_level = AUDIO_LEVEL_YELLOW_FROM, to_level = minOf(safe_level, AUDIO_LEVEL_RED_FROM), color = yellow)
            draw_level_part(from_level = AUDIO_LEVEL_RED_FROM, to_level = safe_level, color = red)
        })
}

/**
 * Fills the bar between two levels with [color]. Level 0 is the bottom
 * of the bar. Draws nothing if [to_level] is not above [from_level].
 */
private fun DrawScope.draw_level_part(from_level: Int, to_level: Int, color: Color)
{
    if (to_level <= from_level)
    {
        return
    }
    val part_top = size.height * (AUDIO_LEVEL_MAX - to_level) / AUDIO_LEVEL_MAX
    val part_height = size.height * (to_level - from_level) / AUDIO_LEVEL_MAX
    drawRect(color = color, topLeft = Offset(0f, part_top), size = Size(size.width, part_height))
}
