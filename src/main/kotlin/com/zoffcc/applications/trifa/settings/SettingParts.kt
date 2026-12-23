@file:Suppress("LocalVariableName", "FunctionName")

package com.zoffcc.applications.trifa.settings

import com.zoffcc.applications.trifa.design.components.AppText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.components.AppSwitch
import com.zoffcc.applications.trifa.design.components.AppTextField
import com.zoffcc.applications.trifa.ui.VerticallyScrollableArea

/*
 * The parts that the settings pages are built from. They only draw, they
 * do not read or save any setting. To change how the settings look,
 * change these:
 *
 *     SettingDetail         the page: a headline and a list that scrolls
 *     DetailItem            a white card with a label and a control
 *     InfoSettingRow        a DetailItem that only shows a text
 *     SettingsInfoBlock     some lines of text without a card
 *     SwitchSettingRow      a DetailItem with a switch
 *     SettingsButton        a wide button on a line of its own
 *     SettingsTextFieldRow  a text field with one or two buttons next to it
 *     SettingsRowButton     a button of a SettingsTextFieldRow
 *     SettingsErrorText     a red text below a SettingsTextFieldRow
 *
 * Used by SettingDetails.kt, GroupSettingDetails.kt and FriendSettingDetails.kt
 */

private val SETTINGS_PAGE_HEADER_PADDING = 16.dp
val SETTINGS_START_PADDING = 15.dp
private val SETTINGS_BUTTON_WIDTH = 400.dp
private val SETTINGS_ROW_BUTTON_WIDTH = 300.dp
private val SETTINGS_ROW_BUTTON_GAP = 20.dp
val SETTINGS_NOSPAM_BLOCK_HEIGHT = 90.dp
// HINT: free space between two groups of settings
val SETTINGS_SECTION_GAP = 60.dp
// HINT: free space between two settings that belong together
val SETTINGS_ITEM_GAP = 5.dp
private val SETTINGS_ERROR_TEXT_TOP_PADDING = 3.dp
private val SETTINGS_ERROR_TEXT_START_PADDING = 20.dp
private val SETTINGS_INFO_BLOCK_PADDING = 10.dp
private val DETAIL_ITEM_END_PADDING = 22.dp
private val DETAIL_ITEM_TOP_PADDING = 5.dp
private val DETAIL_ITEM_BOTTOM_PADDING = 2.dp
private val DETAIL_ITEM_SHADOW = 4.dp
private val DETAIL_ITEM_INNER_PADDING = 16.dp
private val DETAIL_ITEM_WRAPPED_LABEL_PADDING = 8.dp

/**
 * A settings page: [header] at the top, [content] below it in a list
 * that scrolls.
 */
@Composable
fun SettingDetail(header: String, content: @Composable (ColumnScope.() -> Unit))
{
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(AppTheme.sizes.settings_header_size).padding(horizontal = SETTINGS_PAGE_HEADER_PADDING),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween)
        {
            AppText(header, style = AppTheme.type.page_title, color = MaterialTheme.colorScheme.onSurface)
        }
        VerticallyScrollableArea { scrollState ->
            LazyColumn(state = scrollState) {
                item {
                    content()
                }
            }
        }
    }
}

/**
 * One setting: a card with [label] on the left and the control
 * [setting] on the right. [description] is read by screen readers.
 * With [selectable_label] the user can mark and copy the label text.
 * With [label_may_wrap] a long label goes on in the next line and the
 * card grows with it (use it only when [setting] is small or empty,
 * because the label then takes all the width that [setting] leaves).
 */
@Composable
fun DetailItem(
    label: String,
    description: String,
    selectable_label: Boolean = false,
    label_may_wrap: Boolean = false,
    setting: @Composable (RowScope.() -> Unit),
)
{
    Box(modifier = Modifier.padding(start = SETTINGS_START_PADDING, end = DETAIL_ITEM_END_PADDING,
        top = DETAIL_ITEM_TOP_PADDING, bottom = DETAIL_ITEM_BOTTOM_PADDING)) {
        Box(
            modifier = Modifier
                .shadow(elevation = DETAIL_ITEM_SHADOW, shape = AppTheme.shapes.medium)
                .background(AppTheme.colors.base.panel_background),
            contentAlignment = Alignment.Center
        ) {
            var row_modifier = Modifier.fillMaxWidth()
            if (label_may_wrap)
            {
                // HINT: at least as high as every other card, higher when the label needs more lines
                row_modifier = row_modifier.heightIn(min = AppTheme.sizes.settings_header_size)
                    .padding(vertical = DETAIL_ITEM_WRAPPED_LABEL_PADDING)
            }
            else
            {
                row_modifier = row_modifier.height(AppTheme.sizes.settings_header_size)
            }
            Row(row_modifier
                .padding(horizontal = DETAIL_ITEM_INNER_PADDING)
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                // HINT: a label that may wrap takes all the width that the control leaves
                var label_modifier: Modifier = Modifier
                if (label_may_wrap)
                {
                    label_modifier = Modifier.weight(1f)
                }
                if (selectable_label)
                {
                    SelectionContainer(modifier = label_modifier) {
                        AppText(label)
                    }
                }
                else
                {
                    AppText(label, modifier = label_modifier)
                }
                setting()
            }
        }
    }
}

/**
 * A card that only shows a text, for example "Number of Messages: 12".
 * A long text (a push URL) is shown in as many lines as it needs.
 */
@Composable
fun InfoSettingRow(label: String, description: String, selectable_text: Boolean = false)
{
    DetailItem(label = label, description = description, selectable_label = selectable_text, label_may_wrap = true) {
    }
}

/**
 * Some lines of text without a card. The user can mark and copy the text.
 */
@Composable
fun SettingsInfoBlock(text: String)
{
    Row(Modifier.wrapContentHeight().fillMaxWidth().padding(start = SETTINGS_START_PADDING)) {
        SelectionContainer {
            AppText(
                text = text,
                style = AppTheme.type.subtitle.copy(fontSize = AppTheme.text.body_large, lineHeight = TextUnit.Unspecified),
                modifier = Modifier.padding(SETTINGS_INFO_BLOCK_PADDING).weight(1.0f)
            )
        }
    }
}

/**
 * A setting that is switched on or off.
 */
@Composable
fun SwitchSettingRow(label: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit)
{
    DetailItem(label = label, description = description) {
        AppSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

/**
 * A wide button on a line of its own.
 */
@Composable
fun SettingsButton(text: String, enabled: Boolean = true, onClick: () -> Unit)
{
    Row(Modifier.wrapContentHeight().fillMaxWidth().padding(start = SETTINGS_START_PADDING)) {
        AppButton(modifier = Modifier.width(SETTINGS_BUTTON_WIDTH),
            enabled = enabled,
            onClick = onClick)
        {
            AppText(text)
        }
    }
}

/**
 * A text field that takes all the free width, with [buttons] on its
 * right side (use SettingsRowButton for them). [placeholder] is shown
 * while the field is empty.
 */
@Composable
fun SettingsTextFieldRow(value: String,
                         onValueChange: (String) -> Unit,
                         is_error: Boolean = false,
                         placeholder: String = "",
                         buttons: @Composable RowScope.() -> Unit)
{
    // HINT: no placeholder at all when there is no text for it
    var placeholder_content: (@Composable () -> Unit)? = null
    if (placeholder.isNotEmpty())
    {
        placeholder_content = { AppText(placeholder) }
    }
    Row(Modifier.wrapContentHeight().fillMaxWidth().padding(start = SETTINGS_START_PADDING)) {
        AppTextField(enabled = true, singleLine = true,
            textStyle = TextStyle(fontSize = AppTheme.text.body_large),
            modifier = Modifier.weight(1.0f),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrect = false,
            ),
            value = value,
            isError = is_error,
            placeholder = placeholder_content,
            onValueChange = onValueChange)
        buttons()
    }
}

/**
 * A button on the right of a SettingsTextFieldRow. [is_first] is true
 * for the button next to the text field.
 */
@Composable
fun SettingsRowButton(text: String, is_first: Boolean, onClick: () -> Unit)
{
    var start_padding = 0.dp
    if (is_first)
    {
        start_padding = SETTINGS_ROW_BUTTON_GAP
    }
    AppButton(modifier = Modifier.width(SETTINGS_ROW_BUTTON_WIDTH).padding(start = start_padding, end = SETTINGS_ROW_BUTTON_GAP),
        enabled = true,
        onClick = onClick)
    {
        AppText(text)
    }
}

/**
 * A red text below a SettingsTextFieldRow. Draws nothing when [text] is empty.
 */
@Composable
fun SettingsErrorText(text: String)
{
    if (text.isNotEmpty())
    {
        AppText(
            text = text,
            color = AppTheme.colors.base.error_text,
            style = AppTheme.type.body_small,
            modifier = Modifier.padding(top = SETTINGS_ERROR_TEXT_TOP_PADDING, start = SETTINGS_ERROR_TEXT_START_PADDING)
        )
    }
}
