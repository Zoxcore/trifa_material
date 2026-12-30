@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.chat

import SplitMessage
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18nF

/**
 * The line above the input field when the text does not fit into one message:
 * how many messages it will be, or that it is too long to be sent.
 * Shows nothing for a normal text.
 */
@Composable
fun MessagePartsInfo(message: SplitMessage, background: Color)
{
    val info_text: String
    var info_color = AppTheme.colors.base.text_soft
    if (message.letters_too_many > 0)
    {
        info_text = i18nF("ui.chat.message_too_long", message.letters_too_many)
        info_color = AppTheme.colors.base.error_text
    }
    else if (message.parts.size > 1)
    {
        info_text = i18nF("ui.chat.sent_as_messages", message.parts.size)
    }
    else
    {
        return
    }
    AppText(
        text = info_text,
        color = info_color,
        fontSize = AppTheme.text.caption,
        modifier = Modifier.fillMaxWidth()
            .background(background)
            .padding(horizontal = AppTheme.spacing.large, vertical = AppTheme.spacing.extra_small)
    )
}
