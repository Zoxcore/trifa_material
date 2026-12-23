@file:Suppress("FunctionName")

package com.zoffcc.applications.trifa.design.components

import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * The slider of the app. Every screen uses this one, so the look of all
 * sliders can be changed here.
 *
 * [steps] is the number of fixed positions between the two ends
 * (0 = the slider moves freely). The small marks for the steps are not
 * drawn: with many steps they would look like a dotted line.
 */
@Composable
fun AppSlider(value: Float,
              onValueChange: (Float) -> Unit,
              modifier: Modifier = Modifier,
              valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
              steps: Int = 0,
              onValueChangeFinished: (() -> Unit)? = null)
{
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        colors = SliderDefaults.colors(
            activeTickColor = Color.Transparent,
            inactiveTickColor = Color.Transparent
        )
    )
}
