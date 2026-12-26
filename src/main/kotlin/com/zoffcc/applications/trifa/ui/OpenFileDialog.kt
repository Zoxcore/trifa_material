@file:Suppress("LocalVariableName", "FunctionName")

package com.zoffcc.applications.trifa.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.zoffcc.applications.trifa.HelperOSFile
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

/*
 * The "Open this file?" dialog. It is shown before the app opens a file
 * that could be dangerous, for example a script from a stranger.
 * Which files are opened without a question: see FilesToOpenDirectly.java
 */

// HINT: control characters and invisible characters. With some of them a
//       file name can look like it has another ending than it really has
private val INVISIBLE_LETTERS = "\\p{C}".toRegex()

/**
 * Remembers the file that the user is asked about.
 */
object OpenFileQuestion
{
    // the file with its path, or null if there is nothing to ask
    val file_with_path = MutableStateFlow<String?>(null)

    @JvmStatic
    fun ask(filename_with_path: String)
    {
        file_with_path.value = filename_with_path
    }

    fun close()
    {
        file_with_path.value = null
    }
}

/**
 * Shows the dialog while there is a file to ask about. It is used once, in
 * the main window.
 */
@Composable
fun OpenFileDialog()
{
    val asked_file by OpenFileQuestion.file_with_path.collectAsState()
    val filename_with_path = asked_file
    if (filename_with_path == null)
    {
        return
    }

    ConfirmDialog(
        title = i18n("ui.open_file.title"),
        question = i18n("ui.open_file.warning"),
        confirm_label = i18n("ui.yes"),
        dismiss_label = i18n("ui.no"),
        destructive = true,
        onConfirm = {
            OpenFileQuestion.close()
            HelperOSFile.open_file(filename_with_path)
        },
        onDismiss = {
            OpenFileQuestion.close()
        }
    ) {
        Surface(
            shape = AppTheme.shapes.extra_large,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            AppText(
                text = File(filename_with_path).name.replace(INVISIBLE_LETTERS, ""),
                style = AppTheme.type.body,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(AppTheme.spacing.large)
            )
        }
    }
}
