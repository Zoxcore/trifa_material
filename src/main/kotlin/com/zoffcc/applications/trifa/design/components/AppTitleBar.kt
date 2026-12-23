@file:Suppress("FunctionName")

package com.zoffcc.applications.trifa.design.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.design.AppTheme

private val TITLE_BAR_HEIGHT = 40.dp
private val TITLE_BAR_SHADOW = 4.dp
private val TITLE_BAR_PADDING_START = 16.dp
private val TITLE_BAR_PADDING_END = 4.dp

/**
 * The bar above a chat: a title on the left and some buttons ([actions]) on the right.
 */
@Composable
fun AppTitleBar(title: String, actions: @Composable RowScope.() -> Unit)
{
    Surface(
        color = AppTheme.colors.base.window_background,
        shadowElevation = TITLE_BAR_SHADOW,
        modifier = Modifier.fillMaxWidth().height(TITLE_BAR_HEIGHT)
    ) {
        Row(
            modifier = Modifier.padding(start = TITLE_BAR_PADDING_START, end = TITLE_BAR_PADDING_END),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            actions()
        }
    }
}
