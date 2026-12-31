@file:Suppress("LocalVariableName", "FunctionName")

package com.zoffcc.applications.trifa.ui

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppOutlinedTextField
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager

/*
 * The parts that the password dialogs share:
 *
 *     PasswordDialogHeader      title and explanation
 *     CurrentPasswordField      the password that is used now
 *     NewPasswordFields         i18n("ui.password.new") + i18n("ui.password.confirm")
 *     PasswordDialogErrorLine   a red line with an error icon
 *     PasswordDialogButtonRow   the buttons at the bottom, on the right
 *
 * Used by SetPasswordDialog, UnlockDatabaseDialog (mainwindow/PasswordDialogs.kt)
 * and ChangePasswordDialog (settings/ChangePasswordDialog.kt).
 */

val PASSWORD_DIALOG_PADDING = 24.dp
private val PASSWORD_DIALOG_HEADER_BOTTOM_PADDING = 16.dp
private val PASSWORD_DIALOG_TITLE_GAP = 4.dp
private val PASSWORD_FIELDS_GAP = 16.dp
private val PASSWORD_MISMATCH_LINE_GAP = 8.dp
private val PASSWORD_ERROR_ICON_SIZE = 20.dp
private val PASSWORD_ERROR_ICON_GAP = 8.dp

/**
 * True when a new password was typed and the second field has the same text.
 */
fun new_passwords_match(new_password: String, confirm_password: String): Boolean
{
    return new_password.isNotEmpty() && (new_password == confirm_password)
}

/**
 * [large_explanation] draws the explanation in the bigger text size.
 */
@Composable
fun PasswordDialogHeader(title: String, explanation: String, large_explanation: Boolean)
{
    Column(modifier = Modifier.padding(bottom = PASSWORD_DIALOG_HEADER_BOTTOM_PADDING)) {
        AppText(
            text = title,
            style = AppTheme.type.dialog_title,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(PASSWORD_DIALOG_TITLE_GAP))
        if (large_explanation)
        {
            AppText(
                text = explanation,
                style = AppTheme.type.body_large,
                fontSize = AppTheme.text.subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        else
        {
            AppText(
                text = explanation,
                style = AppTheme.type.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * The field for the password that is used now. It has the focus when the
 * dialog opens. Enter goes to the next field.
 */
// HINT: Compose wants another kind of text field for passwords. It works in a different
//       way, so all password dialogs would have to be changed. The old one still works
@Suppress("DEPRECATION")
@Composable
fun CurrentPasswordField(password: String, onPasswordChange: (String) -> Unit)
{
    val password_focus = remember_first_field_focus()
    val focus_manager = LocalFocusManager.current
    AppOutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { AppText(i18n("ui.password.current")) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth()
            .focusRequester(password_focus)
            .on_enter_key { focus_manager.moveFocus(FocusDirection.Next) }
    )
}

/**
 * The two fields for a new password. The border of the second field is
 * green when both texts are the same and red when they are not, and a
 * red line below says so.
 *
 * With [focus_when_opened] the first field has the focus when the dialog
 * opens. Enter goes to the second field, and there Enter calls [onEnter].
 */
// HINT: Compose wants another kind of text field for passwords. It works in a different
//       way, so all password dialogs would have to be changed. The old one still works
@Suppress("DEPRECATION")
@Composable
fun NewPasswordFields(focus_when_opened: Boolean = true,
                      new_password: String,
                      confirm_password: String,
                      onNewPasswordChange: (String) -> Unit,
                      onConfirmPasswordChange: (String) -> Unit,
                      onEnter: () -> Unit)
{
    val new_password_focus = remember_first_field_focus(focus_when_opened)
    val confirm_password_focus = remember { FocusRequester() }
    val passwords_match = new_passwords_match(new_password, confirm_password)
    val show_mismatch = confirm_password.isNotEmpty() && !passwords_match

    var confirm_border_color: Color = MaterialTheme.colorScheme.outlineVariant
    var confirm_text_color: Color = MaterialTheme.colorScheme.onSurface
    if (show_mismatch)
    {
        confirm_border_color = MaterialTheme.colorScheme.error
        confirm_text_color = MaterialTheme.colorScheme.error
    }
    else if (passwords_match)
    {
        confirm_border_color = AppTheme.colors.base.ok
    }

    AppOutlinedTextField(
        value = new_password,
        onValueChange = onNewPasswordChange,
        label = { AppText(i18n("ui.password.new")) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth()
            .focusRequester(new_password_focus)
            .on_enter_key { confirm_password_focus.requestFocus() }
    )

    Spacer(modifier = Modifier.height(PASSWORD_FIELDS_GAP))

    AppOutlinedTextField(
        value = confirm_password,
        onValueChange = onConfirmPasswordChange,
        label = { AppText(i18n("ui.password.confirm")) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth()
            .focusRequester(confirm_password_focus)
            .on_enter_key(onEnter),
        isError = show_mismatch,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = confirm_border_color,
            unfocusedBorderColor = confirm_border_color,
            focusedTextColor = confirm_text_color,
            unfocusedTextColor = confirm_text_color
        )
    )

    if (show_mismatch)
    {
        Spacer(modifier = Modifier.height(PASSWORD_MISMATCH_LINE_GAP))
        PasswordDialogErrorLine(i18n("ui.password.mismatch"))
    }
}

/**
 * A red line with an error icon.
 */
@Composable
fun PasswordDialogErrorLine(text: String)
{
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Filled.Error,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(PASSWORD_ERROR_ICON_SIZE)
        )
        Spacer(Modifier.width(PASSWORD_ERROR_ICON_GAP))
        AppText(
            text,
            color = MaterialTheme.colorScheme.error,
            style = AppTheme.type.body,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * The text on a button of a password dialog.
 */
@Composable
fun PasswordDialogButtonText(text: String)
{
    AppText(
        text = text,
        style = AppTheme.type.button,
        fontWeight = FontWeight.SemiBold
    )
}

/**
 * The row of buttons at the bottom of a password dialog. The buttons
 * stand on the right side.
 */
@Composable
fun PasswordDialogButtonRow(content: @Composable () -> Unit)
{
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}
