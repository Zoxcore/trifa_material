@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.settings

import SnackBarToast
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.OwnChatBackground
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.components.AppChatBackground
import com.zoffcc.applications.trifa.design.components.AppSlider
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppTextButton
import com.zoffcc.applications.trifa.utils.FilePicker.pickFileUsingDialog
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

/*
 * The setting for the background of the chats:
 *
 *     Background of the chats
 *     [small preview] [Choose picture] [Use default]
 *     Darker / lighter  +20%  -----o-----
 *
 * What it does with the picture is in design/OwnChatBackground.kt
 */

private val SETTING_PADDING_HORIZONTAL = 16.dp
private val SETTING_PADDING_VERTICAL = 8.dp
private val PREVIEW_WIDTH = 96.dp
private val PREVIEW_HEIGHT = 64.dp
// HINT: wide enough for "+60%", so the slider does not move while the number changes
private val BRIGHTNESS_NUMBER_WIDTH = 52.dp
// HINT: the slider goes from -60% to +60% in steps of 5%, these are the 23 positions in between
private const val BRIGHTNESS_SLIDER_STEPS = 23

// HINT: GlobalScope is wanted here, this must go on when the user leaves the screen
@OptIn(ExperimentalLayoutApi::class, DelicateCoroutinesApi::class)
@Composable
fun ChatBackgroundSetting()
{
    // HINT: true while a picture is loaded or deleted, so that nobody can click twice
    var is_busy by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = SETTING_PADDING_HORIZONTAL, vertical = SETTING_PADDING_VERTICAL),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
    ) {
        AppText(i18n("ui.setting.chat_background"))

        // HINT: in a small window the buttons go into the next line
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.small),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            AppChatBackground(
                modifier = Modifier.size(PREVIEW_WIDTH, PREVIEW_HEIGHT)
                    .clip(AppTheme.shapes.button)
                    .border(AppTheme.sizes.border_thin, AppTheme.colors.base.field_border, AppTheme.shapes.button)
            )
            AppButton(enabled = !is_busy, onClick = {
                pickFileUsingDialog(onCloseRequest = { folder, file_name ->
                    if ((folder != null) && (file_name != null))
                    {
                        is_busy = true
                        GlobalScope.launch(Dispatchers.IO) {
                            val picture_is_ok = OwnChatBackground.choose(File(folder, file_name))
                            is_busy = false
                            if (!picture_is_ok)
                            {
                                SnackBarToast(i18n("ui.setting.chat_background_error"))
                            }
                        }
                    }
                })
            }) {
                AppText(i18n("ui.setting.chat_background_choose"))
            }
            if (OwnChatBackground.picture != null)
            {
                AppTextButton(enabled = !is_busy, onClick = {
                    is_busy = true
                    GlobalScope.launch(Dispatchers.IO) {
                        OwnChatBackground.remove()
                        is_busy = false
                    }
                }) {
                    AppText(i18n("ui.setting.chat_background_default"))
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            AppText(i18n("ui.setting.chat_background_brightness"),
                modifier = Modifier.padding(end = AppTheme.spacing.small))
            AppText(brightness_text(OwnChatBackground.brightness), modifier = Modifier.width(BRIGHTNESS_NUMBER_WIDTH))
            AppSlider(
                value = OwnChatBackground.brightness,
                onValueChange = { OwnChatBackground.change_brightness(it) },
                onValueChangeFinished = { OwnChatBackground.save_brightness() },
                valueRange = -OwnChatBackground.MAX_BRIGHTNESS..OwnChatBackground.MAX_BRIGHTNESS,
                steps = BRIGHTNESS_SLIDER_STEPS
            )
        }
    }
}

/** For example "+20%", "-35%" or "0%". */
private fun brightness_text(brightness: Float): String
{
    val percent = (brightness * 100f).roundToInt()
    if (percent > 0)
    {
        return "+$percent%"
    }
    return "$percent%"
}
