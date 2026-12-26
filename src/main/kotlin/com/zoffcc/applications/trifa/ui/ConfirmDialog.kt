@file:Suppress("LocalVariableName", "FunctionName")

package com.zoffcc.applications.trifa.ui

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppTextButton
import com.zoffcc.applications.trifa.design.components.AppButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
private val CONFIRM_DIALOG_BUTTON_CORNER_RADIUS = 12.dp
val CONFIRM_DIALOG_CONTENT_SPACING = 16.dp

/**
 * [destructive] makes the confirm button red. [content] is shown below
 * the question, with [content_spacing] between the two.
 * Clicking outside the dialog or pressing the other button, which has the
 * text [dismiss_label], calls [onDismiss].
 */
@Composable
fun ConfirmDialog(title: String,
                  question: String,
                  confirm_label: String,
                  destructive: Boolean,
                  onConfirm: () -> Unit,
                  onDismiss: () -> Unit,
                  dismiss_label: String = i18n("ui.cancel"),
                  content_spacing: Dp = CONFIRM_DIALOG_CONTENT_SPACING,
                  content: @Composable () -> Unit)
{
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .padding(CONFIRM_DIALOG_OUTER_PADDING)
            .widthIn(max = CONFIRM_DIALOG_MAX_WIDTH),
        shape = AppTheme.shapes.dialog,
        containerColor = AppTheme.colors.base.dialog_background,
        // HINT: no tint from the main color, the dialog is a plain card
        tonalElevation = 0.dp,
        title = {
            AppText(
                text = title,
                style = AppTheme.type.dialog_title,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(content_spacing)) {
                AppText(
                    text = question,
                    style = AppTheme.type.body,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                content()
            }
        },
        confirmButton = {
            AppButton(
                onClick = onConfirm,
                danger = destructive
            ) {
                AppText(confirm_label, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss
            ) {
                AppText(dismiss_label, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
