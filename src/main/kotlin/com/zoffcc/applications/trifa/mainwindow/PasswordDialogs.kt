@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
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
import androidx.compose.ui.focus.focusRequester
import com.zoffcc.applications.trifa.ui.on_enter_key
import com.zoffcc.applications.trifa.ui.remember_first_field_focus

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
                start_state.passwordError = i18n("ui.password.empty")
            }
            else if (start_state.newPasswordInput != start_state.confirmPasswordInput)
            {
                start_state.passwordError = i18n("ui.password.mismatch")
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
 * Draws the i18n("ui.password.set_title") dialog. It only uses its parameters.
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
                title = i18n("ui.password.set_title"),
                explanation = i18n("ui.password.set_explanation"),
                large_explanation = true
            )

            Spacer(modifier = Modifier.height(PASSWORD_DIALOG_FIELD_TOP_GAP))

            NewPasswordFields(
                new_password = new_password,
                confirm_password = confirm_password,
                onNewPasswordChange = onNewPasswordChange,
                onConfirmPasswordChange = onConfirmPasswordChange,
                onEnter = {
                    if (new_passwords_match(new_password, confirm_password))
                    {
                        onSetPassword()
                    }
                }
            )

            if (error_text.isNotEmpty())
            {
                Spacer(modifier = Modifier.height(PASSWORD_DIALOG_ERROR_GAP))
                PasswordDialogErrorLine(error_text)
            }

            Spacer(modifier = Modifier.height(PASSWORD_DIALOG_SECTION_GAP))

            PasswordDialogButtonRow {
                AppTextButton(onClick = onSkip) {
                    PasswordDialogButtonText(i18n("ui.password.skip"))
                }

                Spacer(modifier = Modifier.width(PASSWORD_DIALOG_BUTTON_GAP))

                AppButton(
                    enabled = new_passwords_match(new_password, confirm_password),
                    onClick = onSetPassword
                ) {
                    PasswordDialogButtonText(i18n("ui.password.set_title"))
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
 * Draws the i18n("ui.password.warning_title") dialog. It only uses its parameters.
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
                AppText(
                    text = i18n("ui.password.warning_title"),
                    style = AppTheme.type.dialog_title,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error
                )
            }

            AppText(
                text = i18n("ui.password.warning_text1"),
                style = AppTheme.type.body_large,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(SKIP_WARNING_TEXT_GAP))

            AppText(
                text = i18n("ui.password.warning_text2"),
                style = AppTheme.type.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = AppTheme.text.body_large
            )

            Spacer(modifier = Modifier.height(PASSWORD_DIALOG_SECTION_GAP))

            PasswordDialogButtonRow {
                AppTextButton(onClick = onGoBack) {
                    PasswordDialogButtonText(i18n("ui.password.go_back"))
                }

                Spacer(modifier = Modifier.width(PASSWORD_DIALOG_BUTTON_GAP))

                AppButton(
                    onClick = onContinueUnencrypted,
                    danger = true
                ) {
                    PasswordDialogButtonText(i18n("ui.password.continue_unencrypted"))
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
                start_state.passwordError = i18n("ui.password.empty")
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
                    start_state.passwordError = i18n("ui.password.wrong")
                    start_state.passwordInput = ""
                }
            }
        }
    )
}

/**
 * Draws the i18n("ui.password.unlock_title") dialog. It only uses its parameters.
 */
// HINT: Compose wants another kind of text field for passwords. It works in a different
//       way, so all password dialogs would have to be changed. The old one still works
@Suppress("DEPRECATION")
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
        val password_focus = remember_first_field_focus()
        Column(modifier = Modifier.padding(PASSWORD_DIALOG_PADDING)) {
            PasswordDialogHeader(
                title = i18n("ui.password.unlock_title"),
                explanation = i18n("ui.password.unlock_explanation"),
                large_explanation = false
            )

            Spacer(modifier = Modifier.height(PASSWORD_DIALOG_UNLOCK_FIELD_TOP_GAP))

            AppOutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                label = { AppText(i18n("ui.password.password")) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
                    .focusRequester(password_focus)
                    .on_enter_key(onUnlock),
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
                    PasswordDialogButtonText(i18n("ui.password.unlock"))
                }
            }
        }
    }
}
