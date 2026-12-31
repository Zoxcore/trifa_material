@file:Suppress("LocalVariableName", "FunctionName")

package com.zoffcc.applications.trifa.settings

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
 *     SettingsGroup         a card with a small title that holds settings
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
private val SETTINGS_ROW_BUTTON_WIDTH = 280.dp
private val SETTINGS_ROW_BUTTON_GAP = 8.dp
// HINT: a row with a text field and buttons needs this width to stand in
//       one line. In a smaller window the buttons go below the field
private val SETTINGS_FIELD_ROW_MIN_WIDTH = 760.dp
private val SETTINGS_FIELD_ROW_PADDING_VERTICAL = 6.dp
private val SETTINGS_FIELD_LABEL_PADDING = 4.dp
private val SETTINGS_TAGS_BOX_PADDING = 12.dp
private val SETTINGS_TAG_GAP = 8.dp
private val SETTINGS_TAG_PADDING_HORIZONTAL = 10.dp
private val SETTINGS_TAG_PADDING_VERTICAL = 4.dp
// HINT: free space below a group of settings
private val SETTINGS_GROUP_GAP = 20.dp
private val SETTINGS_GROUP_END_PADDING = 22.dp
private val SETTINGS_GROUP_TITLE_PADDING_START = 4.dp
private val SETTINGS_GROUP_TITLE_PADDING_BOTTOM = 6.dp
private val SETTINGS_GROUP_INNER_PADDING = 4.dp
// HINT: free space between two settings that belong together
val SETTINGS_ITEM_GAP = 5.dp
private val SETTINGS_ERROR_TEXT_TOP_PADDING = 3.dp
private val SETTINGS_ERROR_TEXT_START_PADDING = 20.dp
private val SETTINGS_INFO_BLOCK_PADDING = 10.dp
private val DETAIL_ITEM_INNER_PADDING = 16.dp
private val DETAIL_ITEM_WRAPPED_LABEL_PADDING = 8.dp
private val DETAIL_ITEM_LABEL_END_PADDING = 12.dp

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
 * A group of settings that belong together: a small [title] and below
 * it a card with a thin border that holds the rows of [content]. With
 * an empty [title] only the card is drawn.
 */
@Composable
fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit)
{
    Column(Modifier.fillMaxWidth().padding(start = SETTINGS_START_PADDING, end = SETTINGS_GROUP_END_PADDING, bottom = SETTINGS_GROUP_GAP)) {
        if (title.isNotEmpty())
        {
            AppText(
                text = title,
                style = AppTheme.type.body_small,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.colors.base.text_soft,
                modifier = Modifier.padding(start = SETTINGS_GROUP_TITLE_PADDING_START, bottom = SETTINGS_GROUP_TITLE_PADDING_BOTTOM)
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth()
                .clip(AppTheme.shapes.card)
                .background(AppTheme.colors.base.panel_background)
                .border(AppTheme.sizes.border_thin, AppTheme.colors.base.field_border, AppTheme.shapes.card)
                .padding(vertical = SETTINGS_GROUP_INNER_PADDING),
            content = content
        )
    }
}

/**
 * One setting: a row with [label] on the left and the control
 * [setting] on the right. Put it into a SettingsGroup.
 * [description] is read by screen readers.
 * With [selectable_label] the user can mark and copy the label text.
 * With [label_may_wrap] a long label goes on in the next line and the
 * row grows with it (use it only when [setting] is small or empty,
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
    // HINT: the two Box are kept so that the code below did not have to move
    Box {
        Box(contentAlignment = Alignment.Center) {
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
                    label_modifier = Modifier.weight(1f).padding(end = DETAIL_ITEM_LABEL_END_PADDING)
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
 * A box with some short words, each on its own small background. It looks like a
 * text field, but the user can only mark and copy the words.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsTagsBox(label: String, tags: List<String>)
{
    Column(Modifier.fillMaxWidth()
        .padding(horizontal = DETAIL_ITEM_INNER_PADDING, vertical = SETTINGS_FIELD_ROW_PADDING_VERTICAL)) {
        SettingsFieldLabel(label)
        SelectionContainer {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SETTINGS_TAG_GAP),
                verticalArrangement = Arrangement.spacedBy(SETTINGS_TAG_GAP),
                modifier = Modifier.fillMaxWidth()
                    .clip(AppTheme.shapes.field)
                    .background(AppTheme.colors.base.text_field_background)
                    .border(AppTheme.sizes.border_thin, MaterialTheme.colorScheme.outlineVariant, AppTheme.shapes.field)
                    .padding(SETTINGS_TAGS_BOX_PADDING)
            ) {
                for (tag in tags)
                {
                    AppText(
                        text = tag,
                        style = AppTheme.type.body_small,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .clip(AppTheme.shapes.pill)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(horizontal = SETTINGS_TAG_PADDING_HORIZONTAL, vertical = SETTINGS_TAG_PADDING_VERTICAL)
                    )
                }
            }
        }
    }
}

/** The small text above a field. */
@Composable
private fun SettingsFieldLabel(label: String)
{
    AppText(
        text = label,
        style = AppTheme.type.body_small,
        color = AppTheme.colors.base.text_soft,
        modifier = Modifier.padding(bottom = SETTINGS_FIELD_LABEL_PADDING)
    )
}

/**
 * A setting that is switched on or off.
 */
@Composable
fun SwitchSettingRow(label: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit)
{
    // HINT: the label may wrap, so that it is not cut off in a small window
    DetailItem(label = label, description = description, label_may_wrap = true) {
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
    Row(Modifier.wrapContentHeight().fillMaxWidth()
        .padding(horizontal = DETAIL_ITEM_INNER_PADDING, vertical = SETTINGS_FIELD_ROW_PADDING_VERTICAL)) {
        // HINT: not wider than the window
        AppButton(modifier = Modifier.widthIn(max = SETTINGS_BUTTON_WIDTH).fillMaxWidth(),
            enabled = enabled,
            onClick = onClick)
        {
            AppText(text)
        }
    }
}

/**
 * A text field that takes all the free width, with [buttons] on its
 * right side (use SettingsRowButton for them). In a small window the
 * buttons go below the field. [label] is a small text above the field,
 * [placeholder] is shown while the field is empty.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsTextFieldRow(value: String,
                         onValueChange: (String) -> Unit,
                         is_error: Boolean = false,
                         label: String = "",
                         placeholder: String = "",
                         buttons: @Composable () -> Unit)
{
    // HINT: no placeholder at all when there is no text for it
    var placeholder_content: (@Composable () -> Unit)? = null
    if (placeholder.isNotEmpty())
    {
        placeholder_content = { AppText(placeholder) }
    }
    val text_field: @Composable (Modifier) -> Unit = { field_modifier ->
        AppTextField(enabled = true, singleLine = true,
            textStyle = TextStyle(fontSize = AppTheme.text.body_large),
            modifier = field_modifier,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
            ),
            value = value,
            isError = is_error,
            placeholder = placeholder_content,
            onValueChange = onValueChange)
    }
    Column(Modifier.fillMaxWidth()
        .padding(horizontal = DETAIL_ITEM_INNER_PADDING, vertical = SETTINGS_FIELD_ROW_PADDING_VERTICAL)) {
        if (label.isNotEmpty())
        {
            SettingsFieldLabel(label)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= SETTINGS_FIELD_ROW_MIN_WIDTH)
            {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SETTINGS_ROW_BUTTON_GAP)) {
                    text_field(Modifier.weight(1.0f))
                    buttons()
                }
            }
            else
            {
                // HINT: a small window: the field takes the whole width, the
                //       buttons stand below it and wrap when they must
                Column(verticalArrangement = Arrangement.spacedBy(SETTINGS_ROW_BUTTON_GAP)) {
                    text_field(Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(SETTINGS_ROW_BUTTON_GAP),
                        verticalArrangement = Arrangement.spacedBy(SETTINGS_ROW_BUTTON_GAP)) {
                        buttons()
                    }
                }
            }
        }
    }
}

/**
 * A button of a SettingsTextFieldRow.
 */
@Composable
fun SettingsRowButton(text: String, onClick: () -> Unit)
{
    // HINT: not wider than the window
    AppButton(modifier = Modifier.widthIn(max = SETTINGS_ROW_BUTTON_WIDTH), enabled = true, onClick = onClick) {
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
            modifier = Modifier.padding(top = SETTINGS_ERROR_TEXT_TOP_PADDING, start = SETTINGS_ERROR_TEXT_START_PADDING,
                bottom = SETTINGS_FIELD_ROW_PADDING_VERTICAL)
        )
    }
}
