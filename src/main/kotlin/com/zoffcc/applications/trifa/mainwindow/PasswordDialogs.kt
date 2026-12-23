@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.design.components.AppDialog
import com.zoffcc.applications.trifa.design.components.AppOutlinedTextField
import com.zoffcc.applications.trifa.design.components.AppTextButton
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.zoffcc.applications.trifa.ui.NewPasswordFields
import com.zoffcc.applications.trifa.ui.PASSWORD_DIALOG_PADDING
import com.zoffcc.applications.trifa.ui.PasswordDialogButtonRow
import com.zoffcc.applications.trifa.ui.PasswordDialogButtonText
import com.zoffcc.applications.trifa.ui.PasswordDialogErrorLine
import com.zoffcc.applications.trifa.ui.PasswordDialogHeader
import com.zoffcc.applications.trifa.ui.new_passwords_match
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.MainActivity.Companion.db_password_unencrypted_default
import com.zoffcc.applications.trifa.MainActivity.Companion.password_hash_unencrypted_default

/*
 * The three dialogs that can appear when the user clicks "start":
 *
 * SetPasswordDialog          first start, the user picks a password
 * SkipPasswordWarningDialog  the user wants to go on without a password
 * UnlockDatabaseDialog       the database is encrypted, the user types the password
 *
 * Each dialog calls start_tox() when it is done.
 *
 * SetPasswordDialog and UnlockDatabaseDialog are split in two: the
 * function with the short name reads and changes the start state, the
 * ...Layout function only draws.
 */

private val PASSWORD_DIALOG_SECTION_GAP = 24.dp
private val PASSWORD_DIALOG_FIELD_TOP_GAP = 8.dp
private val PASSWORD_DIALOG_UNLOCK_FIELD_TOP_GAP = 16.dp
private val PASSWORD_DIALOG_ERROR_GAP = 12.dp
private val PASSWORD_DIALOG_BUTTON_GAP = 8.dp
private val SKIP_WARNING_HEADER_BOTTOM_PADDING = 16.dp
private val SKIP_WARNING_ICON_SIZE = 32.dp
private val SKIP_WARNING_ICON_GAP = 12.dp
private val SKIP_WARNING_TEXT_GAP = 16.dp

@Composable
fun SetPasswordDialog(start_state: ToxStartState)
{
    UiTestTextTarget("set_password_new") { start_state.newPasswordInput = it }
    UiTestTextTarget("set_password_confirm") { start_state.confirmPasswordInput = it }
    SetPasswordDialogLayout(
        new_password = start_state.newPasswordInput,
        confirm_password = start_state.confirmPasswordInput,
        error_text = start_state.passwordError,
        onNewPasswordChange = {
            start_state.newPasswordInput = it
            start_state.passwordError = ""
        },
        onConfirmPasswordChange = {
            start_state.confirmPasswordInput = it
            start_state.passwordError = ""
        },
        onSkip = ui_test_clickable("set_password_skip") {
            // HINT: show the warning dialog first, do not skip at once
            start_state.showSkipWarningDialog = true
        },
        onSetPassword = ui_test_clickable("set_password_ok") {
            if (start_state.newPasswordInput.isEmpty())
            {
                start_state.passwordError = "Password cannot be empty"
            }
            else if (start_state.newPasswordInput != start_state.confirmPasswordInput)
            {
                start_state.passwordError = "Passwords do not match"
            }
            else
            {
                start_state.showSetPasswordDialog = false
                start_tox(start_state, start_state.newPasswordInput, start_state.newPasswordInput)
            }
        }
    )
}

/**
 * Draws the "Set Password" dialog. It only uses its parameters.
 */
@Composable
fun SetPasswordDialogLayout(new_password: String,
                            confirm_password: String,
                            error_text: String,
                            onNewPasswordChange: (String) -> Unit,
                            onConfirmPasswordChange: (String) -> Unit,
                            onSkip: () -> Unit,
                            onSetPassword: () -> Unit)
{
    AppDialog(onDismiss = { /* Block UI; prevent clicking outside */ }) {
        Column(modifier = Modifier.padding(PASSWORD_DIALOG_PADDING)) {
            PasswordDialogHeader(
                title = "Set Password",
                explanation = "This is a fresh start. Please set a password to encrypt your data on disk.",
                large_explanation = true
            )

            Spacer(modifier = Modifier.height(PASSWORD_DIALOG_FIELD_TOP_GAP))

            NewPasswordFields(
                new_password = new_password,
                confirm_password = confirm_password,
                onNewPasswordChange = onNewPasswordChange,
                onConfirmPasswordChange = onConfirmPasswordChange
            )

            if (error_text.isNotEmpty())
            {
                Spacer(modifier = Modifier.height(PASSWORD_DIALOG_ERROR_GAP))
                PasswordDialogErrorLine(error_text)
            }

            Spacer(modifier = Modifier.height(PASSWORD_DIALOG_SECTION_GAP))

            PasswordDialogButtonRow {
                AppTextButton(onClick = onSkip) {
                    PasswordDialogButtonText("Skip Password")
                }

                Spacer(modifier = Modifier.width(PASSWORD_DIALOG_BUTTON_GAP))

                AppButton(
                    enabled = new_passwords_match(new_password, confirm_password),
                    onClick = onSetPassword
                ) {
                    PasswordDialogButtonText("Set Password")
                }
            }
        }
    }
}

@Composable
fun SkipPasswordWarningDialog(start_state: ToxStartState)
{
    SkipPasswordWarningDialogLayout(
        onGoBack = { start_state.showSkipWarningDialog = false },
        onContinueUnencrypted = ui_test_clickable("skip_warning_continue") {
            start_state.showSkipWarningDialog = false
            start_state.showSetPasswordDialog = false
            start_tox(start_state, password_hash_unencrypted_default, db_password_unencrypted_default)
        }
    )
}

/**
 * Draws the "Security Warning" dialog. It only uses its parameters.
 */
@Composable
fun SkipPasswordWarningDialogLayout(onGoBack: () -> Unit,
                                    onContinueUnencrypted: () -> Unit)
{
    AppDialog(onDismiss = onGoBack) {
        Column(modifier = Modifier.padding(PASSWORD_DIALOG_PADDING)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = SKIP_WARNING_HEADER_BOTTOM_PADDING)
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = "Warning",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(SKIP_WARNING_ICON_SIZE)
                )
                Spacer(modifier = Modifier.width(SKIP_WARNING_ICON_GAP))
                Text(
                    text = "Security Warning",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Text(
                text = "You are about to skip setting a password. This means your Tox save file and database will NOT be encrypted on disk.",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(SKIP_WARNING_TEXT_GAP))

            Text(
                text = "Anyone with physical or remote access to your files will be able to read your messages, contacts, and profile data in plain text. Are you sure you want to continue without encryption?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = AppTheme.text.body_large
            )

            Spacer(modifier = Modifier.height(PASSWORD_DIALOG_SECTION_GAP))

            PasswordDialogButtonRow {
                AppTextButton(onClick = onGoBack) {
                    PasswordDialogButtonText("Go Back")
                }

                Spacer(modifier = Modifier.width(PASSWORD_DIALOG_BUTTON_GAP))

                AppButton(
                    onClick = onContinueUnencrypted,
                    danger = true
                ) {
                    PasswordDialogButtonText("Continue Unencrypted")
                }
            }
        }
    }
}

@Composable
fun UnlockDatabaseDialog(start_state: ToxStartState)
{
    UiTestTextTarget("unlock_password") { start_state.passwordInput = it }
    UnlockDatabaseDialogLayout(
        password = start_state.passwordInput,
        error_text = start_state.passwordError,
        onPasswordChange = {
            start_state.passwordInput = it
            start_state.passwordError = ""
        },
        onUnlock = ui_test_clickable("unlock_ok") {
            if (start_state.passwordInput.isEmpty())
            {
                start_state.passwordError = "Password cannot be empty"
            }
            else
            {
                val isPasswordCorrect = testDatabasePassword(start_state.passwordInput)
                if (isPasswordCorrect)
                {
                    start_state.showUnlockDialog = false
                    start_state.passwordError = ""
                    start_tox(start_state, start_state.passwordInput, start_state.passwordInput)
                }
                else
                {
                    start_state.passwordError = "Wrong password or database could not be opened. Please try again."
                    start_state.passwordInput = ""
                }
            }
        }
    )
}

/**
 * Draws the "Unlock Database" dialog. It only uses its parameters.
 */
@Composable
fun UnlockDatabaseDialogLayout(password: String,
                               error_text: String,
                               onPasswordChange: (String) -> Unit,
                               onUnlock: () -> Unit)
{
    val has_error = error_text.isNotEmpty()
    var label_color = MaterialTheme.colorScheme.primary
    var label_color_unfocused = MaterialTheme.colorScheme.onSurfaceVariant
    if (has_error)
    {
        label_color = MaterialTheme.colorScheme.error
        label_color_unfocused = MaterialTheme.colorScheme.error
    }

    AppDialog(onDismiss = { /* Block UI; prevent clicking outside */ }) {
        Column(modifier = Modifier.padding(PASSWORD_DIALOG_PADDING)) {
            PasswordDialogHeader(
                title = "Unlock Database",
                explanation = "Your database is encrypted. Please enter your password to continue.",
                large_explanation = false
            )

            Spacer(modifier = Modifier.height(PASSWORD_DIALOG_UNLOCK_FIELD_TOP_GAP))

            AppOutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                isError = has_error,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    errorBorderColor = MaterialTheme.colorScheme.error,
                    errorCursorColor = MaterialTheme.colorScheme.error,
                    focusedLabelColor = label_color,
                    unfocusedLabelColor = label_color_unfocused
                )
            )

            if (has_error)
            {
                Spacer(modifier = Modifier.height(PASSWORD_DIALOG_ERROR_GAP))
                PasswordDialogErrorLine(error_text)
            }

            Spacer(modifier = Modifier.height(PASSWORD_DIALOG_SECTION_GAP))

            PasswordDialogButtonRow {
                AppButton(
                    enabled = password.isNotEmpty(),
                    onClick = onUnlock
                ) {
                    PasswordDialogButtonText("Unlock")
                }
            }
        }
    }
}
