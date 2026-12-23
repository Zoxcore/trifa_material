@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

package com.zoffcc.applications.trifa.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.HelperOSFile.open_webpage
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.components.AppTextButton

/*
 * The "Open this URL ?" dialog. It is shown before the app opens a link
 * from a chat message or from the about page in the web browser, because
 * a link in a message can be dangerous.
 */

@Composable
fun show_open_link_dialog(
    show_link_click: Boolean,
    link_str: String,
    setLinkVars: (Boolean, String) -> Unit
) {
    var show_link_click1 = show_link_click
    var link_str1 = link_str

    val clipboardManager = LocalClipboardManager.current

    if (show_link_click1) {
        val closeDialog: () -> Unit = {
            link_str1 = ""
            show_link_click1 = false
            setLinkVars(show_link_click1, link_str1)
        }

        AlertDialog(
            onDismissRequest = closeDialog,
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 420.dp),
            shape = AppTheme.shapes.dialog,
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,

            title = {
                Text(
                    text = "Open this URL ?",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },

            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {

                    // Highly Visual Warning Banner
                    Surface(
                        shape = AppTheme.shapes.large,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "Warning",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "This could be potentially dangerous!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    // Stylish Link Item Box
                    Surface(
                        shape = AppTheme.shapes.extra_large,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SelectionContainer {
                                Text(
                                    text = link_str1,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            },

            confirmButton = {
                AppButton(
                    onClick = {
                        open_webpage(link_str1)
                        closeDialog()
                    },
                    danger = true
                ) {
                    Text("Yes", fontWeight = FontWeight.SemiBold)
                }
            },

            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AppTextButton(
                        onClick = closeDialog
                    ) {
                        Text("No", fontWeight = FontWeight.SemiBold)
                    }
                    AppTextButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(link_str1))
                            closeDialog()
                        }
                    ) {
                        Text("copy URL", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        )
    }
}
