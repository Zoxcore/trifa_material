@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppSlider
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

/*
 * The "Text Scale" slider below the top bar. It makes the text of the
 * chat messages smaller or larger.
 */

// the smallest and the largest text scale the slider allows
const val TEXT_SCALE_MIN = 0.6f
const val TEXT_SCALE_MAX = 3f
// how many stops the slider has between the smallest and the largest value
const val TEXT_SCALE_SLIDER_STEPS = 6
val TEXT_SCALE_ROW_WIDTH = 200.dp
val TEXT_SCALE_SLIDER_WIDTH = 150.dp
// the left icon is the same letter icon as the right one, only smaller
const val TEXT_SCALE_SMALL_ICON_SCALE = 0.7f

/**
 * Shows the slider. [onUiScaleChange] is called with the new value while the user drags it.
 */
@Composable
fun TextScaleSlider(ui_scale: Float, onUiScaleChange: (Float) -> Unit)
{
    UIScaleItem(
        label = i18n("ui.ui_textscale"),
        description = "${i18n("ui.current_value")}: "
                + " " + ui_scale + ", " + i18n("ui.drag_slider_to_change")) {
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.tiny),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.width(TEXT_SCALE_ROW_WIDTH)) {
            Icon(Icons.Default.FormatSize, null, Modifier.scale(TEXT_SCALE_SMALL_ICON_SCALE))
            AppSlider(value = ui_scale,
                onValueChange = onUiScaleChange,
                onValueChangeFinished = { },
                valueRange = TEXT_SCALE_MIN..TEXT_SCALE_MAX,
                steps = TEXT_SCALE_SLIDER_STEPS,
                // HINT: without setting the width explicitly, the slider takes up the whole remaining space
                modifier = Modifier.width(TEXT_SCALE_SLIDER_WIDTH))
            Icon(imageVector = Icons.Default.FormatSize, contentDescription = null)
        }
    }
}
