@file:Suppress("LocalVariableName", "FunctionName")

package com.zoffcc.applications.trifa.settings

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import SnackBarToast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.DatabasePassword
import com.zoffcc.applications.trifa.MainActivity.Companion.db_password
import com.zoffcc.applications.trifa.MainActivity.Companion.db_password_unencrypted_default
import com.zoffcc.applications.trifa.MainActivity.Companion.password_hash
import com.zoffcc.applications.trifa.MainActivity.Companion.password_hash_unencrypted_default
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.components.AppDialog
import com.zoffcc.applications.trifa.design.components.AppTextButton
import com.zoffcc.applications.trifa.ui.NewPasswordFields
import com.zoffcc.applications.trifa.ui.PASSWORD_DIALOG_PADDING
import com.zoffcc.applications.trifa.ui.PasswordDialogButtonRow
import com.zoffcc.applications.trifa.ui.PasswordDialogButtonText
import com.zoffcc.applications.trifa.ui.PasswordDialogErrorLine
import com.zoffcc.applications.trifa.ui.PasswordDialogHeader
import com.zoffcc.applications.trifa.ui.new_passwords_match
import com.zoffcc.applications.trifa.ui.CurrentPasswordField

/*
 * The dialog behind "change password" in the settings. It sets a password
 * when the data is not encrypted yet, otherwise it changes the password.
 *
 * ChangePasswordDialog        keeps what the user typed and does the change
 * ChangePasswordDialogLayout  only draws
 */

private val CHANGE_PASSWORD_FIELD_TOP_GAP = 8.dp
private val CHANGE_PASSWORD_ERROR_GAP = 12.dp
private val CHANGE_PASSWORD_SECTION_GAP = 24.dp
private val CHANGE_PASSWORD_BUTTON_GAP = 8.dp
private val CHANGE_PASSWORD_PROGRESS_SIZE = 20.dp
private val CHANGE_PASSWORD_PROGRESS_STROKE = 2.dp

@Composable
fun ChangePasswordDialog(onDismiss: () -> Unit)
{
    var current_password by remember { mutableStateOf("") }
    var new_password by remember { mutableStateOf("") }
    var confirm_password by remember { mutableStateOf("") }
    var error_text by remember { mutableStateOf("") }
    var is_working by remember { mutableStateOf(false) }

    val is_currently_unencrypted = (
            password_hash == password_hash_unencrypted_default && db_password == db_password_unencrypted_default)

    ChangePasswordDialogLayout(
        is_currently_unencrypted = is_currently_unencrypted,
        current_password = current_password,
        new_password = new_password,
        confirm_password = confirm_password,
        error_text = error_text,
        is_working = is_working,
        onCurrentPasswordChange = {
            current_password = it
            error_text = ""
        },
        onNewPasswordChange = {
            new_password = it
            error_text = ""
        },
        onConfirmPasswordChange = {
            confirm_password = it
            error_text = ""
        },
        onCancel = onDismiss,
        onChangePassword = {
            // HINT: somebody else at an open app must not be able to change the password
            if ((!is_currently_unencrypted) && (current_password != db_password))
            {
                error_text = i18n("ui.password.current_wrong")
            }
            else
            {
                is_working = true
                error_text = set_or_change_password(new_password, is_currently_unencrypted)
                if (error_text.isEmpty())
                {
                    onDismiss()
                }
                is_working = false
            }
        }
    )
}

/**
 * Draws the dialog. It only uses its parameters. While [is_working] is
 * true the buttons are switched off and the dialog can not be closed.
 */
@Composable
fun ChangePasswordDialogLayout(is_currently_unencrypted: Boolean,
                               current_password: String,
                               new_password: String,
                               confirm_password: String,
                               error_text: String,
                               is_working: Boolean,
                               onCurrentPasswordChange: (String) -> Unit,
                               onNewPasswordChange: (String) -> Unit,
                               onConfirmPasswordChange: (String) -> Unit,
                               onCancel: () -> Unit,
                               onChangePassword: () -> Unit)
{
    var title = i18n("ui.password.change_title")
    var explanation = i18n("ui.password.change_explanation")
    var button_text = i18n("ui.password.change_title")
    if (is_currently_unencrypted)
    {
        title = i18n("ui.password.set_new_title")
        explanation = i18n("ui.password.set_new_explanation")
        button_text = i18n("ui.password.set_title")
    }

    AppDialog(onDismiss = {
        if (!is_working)
        {
            onCancel()
        }
    }) {
        Column(modifier = Modifier.padding(PASSWORD_DIALOG_PADDING)) {
            PasswordDialogHeader(title = title, explanation = explanation, large_explanation = true)

            Spacer(modifier = Modifier.height(CHANGE_PASSWORD_FIELD_TOP_GAP))

            // HINT: without a password there is nothing to ask for
            if (!is_currently_unencrypted)
            {
                CurrentPasswordField(
                    password = current_password,
                    onPasswordChange = onCurrentPasswordChange
                )
                Spacer(modifier = Modifier.height(CHANGE_PASSWORD_SECTION_GAP))
            }

            NewPasswordFields(
                // HINT: only the first field of the dialog gets the focus
                focus_when_opened = is_currently_unencrypted,
                new_password = new_password,
                confirm_password = confirm_password,
                onNewPasswordChange = onNewPasswordChange,
                onConfirmPasswordChange = onConfirmPasswordChange,
                onEnter = {
                    if (new_passwords_match(new_password, confirm_password) && !is_working)
                    {
                        onChangePassword()
                    }
                }
            )

            if (error_text.isNotEmpty())
            {
                Spacer(modifier = Modifier.height(CHANGE_PASSWORD_ERROR_GAP))
                PasswordDialogErrorLine(error_text)
            }

            Spacer(modifier = Modifier.height(CHANGE_PASSWORD_SECTION_GAP))

            PasswordDialogButtonRow {
                AppTextButton(
                    onClick = onCancel,
                    enabled = !is_working
                ) {
                    PasswordDialogButtonText(i18n("ui.cancel"))
                }

                Spacer(modifier = Modifier.width(CHANGE_PASSWORD_BUTTON_GAP))

                AppButton(
                    enabled = new_passwords_match(new_password, confirm_password) && !is_working,
                    onClick = onChangePassword
                ) {
                    if (is_working)
                    {
                        CircularProgressIndicator(
                            modifier = Modifier.size(CHANGE_PASSWORD_PROGRESS_SIZE),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = CHANGE_PASSWORD_PROGRESS_STROKE
                        )
                    }
                    else
                    {
                        PasswordDialogButtonText(button_text)
                    }
                }
            }
        }
    }
}

/**
 * Encrypts an unencrypted database with [new_password], or changes the
 * password of an encrypted one. Shows a toast when it worked.
 *
 * Returns "" when it worked, otherwise the error text for the user.
 * Never throws.
 */
private fun set_or_change_password(new_password: String, is_currently_unencrypted: Boolean): String
{
    if (is_currently_unencrypted)
    {
        try
        {
            DatabasePassword.encrypt_unencrypted_database(new_password)
            SnackBarToast(i18n("ui.password.encrypted_ok"))
            return ""
        }
        catch (e: Exception)
        {
            e.printStackTrace()
            return i18n("ui.password.change_failed") + " " + e.message
        }
    }

    try
    {
        // HINT: this throws on any error, so we only go on when it worked
        DatabasePassword.change_password(new_password)
    }
    catch (e: Exception)
    {
        e.printStackTrace()
        return i18n("ui.password.change_failed") + " " + e.message
    }

    try
    {
        DatabasePassword.use_new_password(new_password)
        SnackBarToast(i18n("ui.password.changed_ok"))
        return ""
    }
    catch (e: Exception)
    {
        return i18n("ui.password.change_failed") + " " + e.message
    }
}
