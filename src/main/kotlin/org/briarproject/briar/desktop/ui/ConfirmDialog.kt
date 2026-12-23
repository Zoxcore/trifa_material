@file:Suppress("LocalVariableName", "FunctionName")

package org.briarproject.briar.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The "are you sure?" dialog of the app: a title, a question, some
 * content (for example a card that shows what will be deleted), a Cancel
 * button and a confirm button.
 */

private val CONFIRM_DIALOG_MAX_WIDTH = 420.dp
private val CONFIRM_DIALOG_OUTER_PADDING = 24.dp
private val CONFIRM_DIALOG_CORNER_RADIUS = 28.dp
private val CONFIRM_DIALOG_BUTTON_CORNER_RADIUS = 12.dp
private val CONFIRM_DIALOG_ELEVATION = 6.dp
val CONFIRM_DIALOG_CONTENT_SPACING = 16.dp

/**
 * [destructive] makes the confirm button red. [content] is shown below
 * the question, with [content_spacing] between the two.
 * Clicking outside the dialog or pressing Cancel calls [onDismiss].
 */
@Composable
fun ConfirmDialog(title: String,
                  question: String,
                  confirm_label: String,
                  destructive: Boolean,
                  onConfirm: () -> Unit,
                  onDismiss: () -> Unit,
                  content_spacing: Dp = CONFIRM_DIALOG_CONTENT_SPACING,
                  content: @Composable () -> Unit)
{
    var confirm_button_colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary
    )
    if (destructive)
    {
        confirm_button_colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .padding(CONFIRM_DIALOG_OUTER_PADDING)
            .widthIn(max = CONFIRM_DIALOG_MAX_WIDTH),
        shape = RoundedCornerShape(CONFIRM_DIALOG_CORNER_RADIUS),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = CONFIRM_DIALOG_ELEVATION,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(content_spacing)) {
                Text(
                    text = question,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                content()
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = confirm_button_colors,
                shape = RoundedCornerShape(CONFIRM_DIALOG_BUTTON_CORNER_RADIUS)
            ) {
                Text(confirm_label, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(CONFIRM_DIALOG_BUTTON_CORNER_RADIUS)
            ) {
                Text("Cancel", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
