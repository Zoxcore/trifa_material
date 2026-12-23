@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.sp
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
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { /* Block UI; prevent clicking outside */ },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(24.dp)
            .wrapContentHeight()
            .widthIn(max = 500.dp)
    ) {
        androidx.compose.material3.Surface(
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp,
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                // Modern Two-Tier Header Layout
                Column(modifier = Modifier.padding(bottom = 16.dp)) {
                    androidx.compose.material3.Text(
                        text = "Set Password",
                        style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    androidx.compose.material3.Text(
                        text = "This is a fresh start. Please set a password to encrypt your data on disk.",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                        fontSize = 18.sp, // Explicitly larger text
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // New Password Field
                androidx.compose.material3.OutlinedTextField(
                    value = start_state.newPasswordInput,
                    onValueChange = { start_state.newPasswordInput = it; start_state.passwordError = "" },
                    label = { androidx.compose.material3.Text("New Password") },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Confirm Password Field
                val passwordsMatch = start_state.newPasswordInput.isNotEmpty() && start_state.newPasswordInput == start_state.confirmPasswordInput
                val confirmBorderColor = if (start_state.confirmPasswordInput.isEmpty()) {
                    androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant
                } else if (passwordsMatch) {
                    AppTheme.colors.base.ok
                } else {
                    androidx.compose.material3.MaterialTheme.colorScheme.error // Red
                }

                androidx.compose.material3.OutlinedTextField(
                    value = start_state.confirmPasswordInput,
                    onValueChange = { start_state.confirmPasswordInput = it; start_state.passwordError = "" },
                    label = { androidx.compose.material3.Text("Confirm Password") },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    isError = start_state.confirmPasswordInput.isNotEmpty() && !passwordsMatch,
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = confirmBorderColor,
                        unfocusedBorderColor = confirmBorderColor,
                        focusedTextColor = if (start_state.confirmPasswordInput.isNotEmpty() && !passwordsMatch) androidx.compose.material3.MaterialTheme.colorScheme.error else androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = if (start_state.confirmPasswordInput.isNotEmpty() && !passwordsMatch) androidx.compose.material3.MaterialTheme.colorScheme.error else androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                    )
                )

                // Mismatch Indicator
                if (start_state.confirmPasswordInput.isNotEmpty() && !passwordsMatch) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Icon(
                            Icons.Filled.Error,
                            contentDescription = null,
                            tint = androidx.compose.material3.MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        androidx.compose.material3.Text(
                            "Passwords do not match",
                            color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // General Error Message
                if (start_state.passwordError.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Icon(
                            Icons.Filled.Error,
                            contentDescription = null,
                            tint = androidx.compose.material3.MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        androidx.compose.material3.Text(
                            start_state.passwordError,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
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
                    androidx.compose.material3.TextButton(
                        onClick = ui_test_clickable("set_password_skip") {
                            // Trigger the warning dialog instead of skipping immediately
                            start_state.showSkipWarningDialog = true
                        }
                    ) {
                        androidx.compose.material3.Text(
                            text = "Skip Password",
                            style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    androidx.compose.material3.Button(
                        enabled = start_state.newPasswordInput.isNotEmpty() && start_state.newPasswordInput == start_state.confirmPasswordInput,
                        shape = RoundedCornerShape(100.dp),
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
                        androidx.compose.material3.Text(
                            text = "Set Password",
                            style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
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
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { start_state.showSkipWarningDialog = false },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(24.dp)
            .wrapContentHeight()
            .widthIn(max = 500.dp)
    ) {
        androidx.compose.material3.Surface(
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp,
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                // Warning Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Warning",
                        tint = androidx.compose.material3.MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    androidx.compose.material3.Text(
                        text = "Security Warning",
                        style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.error
                    )
                }

                androidx.compose.material3.Text(
                    text = "You are about to skip setting a password. This means your Tox save file and database will NOT be encrypted on disk.",
                    style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                androidx.compose.material3.Text(
                    text = "Anyone with physical or remote access to your files will be able to read your messages, contacts, and profile data in plain text. Are you sure you want to continue without encryption?",
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 16.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.TextButton(
                        onClick = { start_state.showSkipWarningDialog = false }
                    ) {
                        androidx.compose.material3.Text(
                            text = "Go Back",
                            style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    androidx.compose.material3.Button(
                        shape = RoundedCornerShape(100.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.error
                        ),
                        onClick = ui_test_clickable("skip_warning_continue") {
                            start_state.showSkipWarningDialog = false
                            start_state.showSetPasswordDialog = false
                            start_tox(start_state, password_hash_unencrypted_default, db_password_unencrypted_default)
                        }
                    ) {
                        androidx.compose.material3.Text(
                            text = "Continue Unencrypted",
                            style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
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
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp,
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                // Modern Two-Tier Header Layout
                Column(modifier = Modifier.padding(bottom = 16.dp)) {
                    Text(
                        text = "Unlock Database",
                        style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Your database is encrypted. Please enter your password to continue.",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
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
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    isError = start_state.passwordError.isNotEmpty(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant,
                        errorBorderColor = androidx.compose.material3.MaterialTheme.colorScheme.error,
                        errorCursorColor = androidx.compose.material3.MaterialTheme.colorScheme.error,
                        focusedLabelColor = if (start_state.passwordError.isNotEmpty()) androidx.compose.material3.MaterialTheme.colorScheme.error else androidx.compose.material3.MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = if (start_state.passwordError.isNotEmpty()) androidx.compose.material3.MaterialTheme.colorScheme.error else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )

                // Error Message
                if (start_state.passwordError.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Error,
                            contentDescription = null,
                            tint = androidx.compose.material3.MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            start_state.passwordError,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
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
                    Button(
                        enabled = start_state.passwordInput.isNotEmpty(),
                        shape = RoundedCornerShape(100.dp),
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
                            style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
