@file:Suppress("FunctionName")

package com.zoffcc.applications.trifa.design.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.zoffcc.applications.trifa.design.AppTheme

private val APP_DIALOG_OUTER_PADDING = 24.dp
private val APP_DIALOG_ELEVATION = 6.dp
val APP_DIALOG_DEFAULT_MAX_WIDTH = 500.dp

/**
 * The frame of every dialog that has its own content: a rounded panel in
 * the middle of the window, at most [max_width] wide. [content] decides
 * what is inside (it normally starts with a Column with some padding).
 *
 * [onDismiss] is called when the user clicks outside of the dialog.
 * (For a simple "are you sure?" question use ConfirmDialog.)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDialog(onDismiss: () -> Unit,
              max_width: Dp = APP_DIALOG_DEFAULT_MAX_WIDTH,
              content: @Composable () -> Unit)
{
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(APP_DIALOG_OUTER_PADDING)
            .wrapContentHeight()
            .widthIn(max = max_width)
    ) {
        Surface(
            shape = AppTheme.shapes.dialog,
            shadowElevation = APP_DIALOG_ELEVATION,
            color = MaterialTheme.colorScheme.surface,
            content = content
        )
    }
}
