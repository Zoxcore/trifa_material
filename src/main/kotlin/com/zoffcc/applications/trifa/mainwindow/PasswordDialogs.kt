@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.design.components.AppTextButton
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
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
 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetPasswordDialog(start_state: ToxStartState)
{
    UiTestTextTarget("set_password_new") { start_state.newPasswordInput = it }
    UiTestTextTarget("set_password_confirm") { start_state.confirmPasswordInput = it }
    AlertDialog(
        onDismissRequest = { /* Block UI; prevent clicking outside */ },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(24.dp)
            .wrapContentHeight()
            .widthIn(max = 500.dp)
    ) {
        Surface(
            shape = AppTheme.shapes.dialog,
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                // Modern Two-Tier Header Layout
                Column(modifier = Modifier.padding(bottom = 16.dp)) {
                    Text(
                        text = "Set Password",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "This is a fresh start. Please set a password to encrypt your data on disk.",
                        style = MaterialTheme.typography.bodyLarge,
                        fontSize = AppTheme.text.subtitle, // Explicitly larger text
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // New Password Field
                OutlinedTextField(
                    value = start_state.newPasswordInput,
                    onValueChange = { start_state.newPasswordInput = it; start_state.passwordError = "" },
                    label = { Text("New Password") },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    shape = AppTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Confirm Password Field
                val passwordsMatch = start_state.newPasswordInput.isNotEmpty() && start_state.newPasswordInput == start_state.confirmPasswordInput
                val confirmBorderColor = if (start_state.confirmPasswordInput.isEmpty()) {
                    MaterialTheme.colorScheme.outlineVariant
                } else if (passwordsMatch) {
                    AppTheme.colors.base.ok
                } else {
                    MaterialTheme.colorScheme.error // Red
                }

                OutlinedTextField(
                    value = start_state.confirmPasswordInput,
                    onValueChange = { start_state.confirmPasswordInput = it; start_state.passwordError = "" },
                    label = { Text("Confirm Password") },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    shape = AppTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                    isError = start_state.confirmPasswordInput.isNotEmpty() && !passwordsMatch,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = confirmBorderColor,
                        unfocusedBorderColor = confirmBorderColor,
                        focusedTextColor = if (start_state.confirmPasswordInput.isNotEmpty() && !passwordsMatch) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = if (start_state.confirmPasswordInput.isNotEmpty() && !passwordsMatch) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                )

                // Mismatch Indicator
                if (start_state.confirmPasswordInput.isNotEmpty() && !passwordsMatch) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Error,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Passwords do not match",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // General Error Message
                if (start_state.passwordError.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Error,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            start_state.passwordError,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Modern Action Buttons Layer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppTextButton(
                        onClick = ui_test_clickable("set_password_skip") {
                            // Trigger the warning dialog instead of skipping immediately
                            start_state.showSkipWarningDialog = true
                        }
                    ) {
                        Text(
                            text = "Skip Password",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    AppButton(
                        enabled = start_state.newPasswordInput.isNotEmpty() && start_state.newPasswordInput == start_state.confirmPasswordInput,
                        onClick = ui_test_clickable("set_password_ok") {
                            if (start_state.newPasswordInput.isEmpty()) {
                                start_state.passwordError = "Password cannot be empty"
                            } else if (start_state.newPasswordInput != start_state.confirmPasswordInput) {
                                start_state.passwordError = "Passwords do not match"
                            } else {
                                start_state.showSetPasswordDialog = false
                                start_tox(start_state, start_state.newPasswordInput, start_state.newPasswordInput)
                            }
                        }
                    ) {
                        Text(
                            text = "Set Password",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkipPasswordWarningDialog(start_state: ToxStartState)
{
    AlertDialog(
        onDismissRequest = { start_state.showSkipWarningDialog = false },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(24.dp)
            .wrapContentHeight()
            .widthIn(max = 500.dp)
    ) {
        Surface(
            shape = AppTheme.shapes.dialog,
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                // Warning Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Warning",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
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

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Anyone with physical or remote access to your files will be able to read your messages, contacts, and profile data in plain text. Are you sure you want to continue without encryption?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = AppTheme.text.body_large
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppTextButton(
                        onClick = { start_state.showSkipWarningDialog = false }
                    ) {
                        Text(
                            text = "Go Back",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    AppButton(
                        onClick = ui_test_clickable("skip_warning_continue") {
                            start_state.showSkipWarningDialog = false
                            start_state.showSetPasswordDialog = false
                            start_tox(start_state, password_hash_unencrypted_default, db_password_unencrypted_default)
                        }
                    ,
                        danger = true
                    ) {
                        Text(
                            text = "Continue Unencrypted",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnlockDatabaseDialog(start_state: ToxStartState)
{
    UiTestTextTarget("unlock_password") { start_state.passwordInput = it }
    AlertDialog(
        onDismissRequest = { /* Block UI; prevent clicking outside */ },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(24.dp)
            .wrapContentHeight()
            .widthIn(max = 500.dp)
    ) {
        Surface(
            shape = AppTheme.shapes.dialog,
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                // Modern Two-Tier Header Layout
                Column(modifier = Modifier.padding(bottom = 16.dp)) {
                    Text(
                        text = "Unlock Database",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Your database is encrypted. Please enter your password to continue.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Password Field
                OutlinedTextField(
                    value = start_state.passwordInput,
                    onValueChange = { start_state.passwordInput = it; start_state.passwordError = "" },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    shape = AppTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                    isError = start_state.passwordError.isNotEmpty(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        errorBorderColor = MaterialTheme.colorScheme.error,
                        errorCursorColor = MaterialTheme.colorScheme.error,
                        focusedLabelColor = if (start_state.passwordError.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = if (start_state.passwordError.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )

                // Error Message
                if (start_state.passwordError.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Error,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            start_state.passwordError,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Modern Action Buttons Layer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppButton(
                        enabled = start_state.passwordInput.isNotEmpty(),
                        onClick = ui_test_clickable("unlock_ok") {
                            if (start_state.passwordInput.isEmpty()) {
                                start_state.passwordError = "Password cannot be empty"
                            } else {
                                val isPasswordCorrect = testDatabasePassword(start_state.passwordInput)
                                if (isPasswordCorrect) {
                                    start_state.showUnlockDialog = false
                                    start_state.passwordError = ""
                                    start_tox(start_state, start_state.passwordInput, start_state.passwordInput)
                                } else {
                                    start_state.passwordError = "Wrong password or database could not be opened. Please try again."
                                    start_state.passwordInput = ""
                                }
                            }
                        }
                    ) {
                        Text(
                            text = "Unlock",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
