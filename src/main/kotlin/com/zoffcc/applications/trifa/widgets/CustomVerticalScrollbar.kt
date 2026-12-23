@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

// HINT: sizes that only this file uses
private val CUSTOM_SCROLLBAR_CORNER_RADIUS = 3.dp
private val CUSTOM_SCROLLBAR_WIDTH = 6.dp

/*
 * A thin scrollbar for a Column that uses verticalScroll(scrollState).
 */

@Composable
fun CustomVerticalScrollbar(
    scrollState: androidx.compose.foundation.ScrollState,
    modifier: Modifier = Modifier
)
{
    if (scrollState.maxValue > 0)
    {
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = modifier
                .fillMaxHeight()
                .width(CUSTOM_SCROLLBAR_WIDTH)
                .padding(vertical = AppTheme.spacing.extra_small)
        ) {
            val totalContent = scrollState.maxValue + scrollState.viewportSize
            if (totalContent > 0 && scrollState.viewportSize > 0)
            {
                val density = androidx.compose.ui.platform.LocalDensity.current
                val trackHeightPx = with(density) { maxHeight.toPx() }
                val thumbHeightPx = (scrollState.viewportSize.toFloat() / totalContent) * trackHeightPx
                val thumbOffsetPx = (scrollState.value.toFloat() / totalContent) * trackHeightPx
                val thumbHeight = thumbHeightPx / density.density
                val thumbOffset = thumbOffsetPx / density.density
                val draggableDistance = trackHeightPx - thumbHeightPx
                val scrollRatio = if (draggableDistance > 0) scrollState.maxValue.toFloat() / draggableDistance else 0f

                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .offset(y = thumbOffset.dp)
                        .height(thumbHeight.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(CUSTOM_SCROLLBAR_CORNER_RADIUS))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        .pointerInput(scrollState.maxValue, trackHeightPx, scrollRatio) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                if (scrollRatio > 0f)
                                {
                                    val scrollDelta = dragAmount.y * scrollRatio
                                    scrollState.dispatchRawDelta(scrollDelta)
                                }
                            }
                        }
                )
            }
        }
    }
}
