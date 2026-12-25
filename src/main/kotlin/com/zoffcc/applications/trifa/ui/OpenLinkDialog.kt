@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

package com.zoffcc.applications.trifa.ui

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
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

// HINT: sizes that only this file uses
private val OPEN_LINK_DIALOG_MAX_WIDTH = 420.dp

/*
 * The i18n("ui.link.title") dialog. It is shown before the app opens a link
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
                .padding(AppTheme.spacing.extra_large)
                .widthIn(max = OPEN_LINK_DIALOG_MAX_WIDTH),
            shape = AppTheme.shapes.dialog,
            containerColor = AppTheme.colors.base.dialog_background,
            // HINT: no tint from the main color, the dialog is a plain card
            tonalElevation = 0.dp,

            title = {
                AppText(
                    text = i18n("ui.link.title"),
                    style = AppTheme.type.dialog_title,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },

            text = {
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.large)) {

                    // Highly Visual Warning Banner
                    Surface(
                        shape = AppTheme.shapes.large,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(AppTheme.spacing.medium),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "Warning",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            AppText(
                                text = i18n("ui.link.warning"),
                                style = AppTheme.type.subtitle,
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
                            modifier = Modifier.padding(AppTheme.spacing.large),
                            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.extra_small)
                        ) {
                            SelectionContainer {
                                AppText(
                                    text = link_str1,
                                    style = AppTheme.type.body,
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
                    AppText(i18n("ui.yes"), fontWeight = FontWeight.SemiBold)
                }
            },

            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.extra_small)) {
                    AppTextButton(
                        onClick = closeDialog
                    ) {
                        AppText(i18n("ui.no"), fontWeight = FontWeight.SemiBold)
                    }
                    AppTextButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(link_str1))
                            closeDialog()
                        }
                    ) {
                        AppText(i18n("ui.link.copy"), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        )
    }
}
