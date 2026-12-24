@file:Suppress("FunctionName")

package com.zoffcc.applications.trifa.design.components

import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material3.TextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import com.zoffcc.applications.trifa.design.AppTheme

/*
 * The text fields of the app. Every screen uses these, so the look of
 * all text fields can be changed here.
 *
 *   AppTextField          a box with a thin border (most fields)
 *   AppOutlinedTextField  the same box with a label inside it (dialogs)
 *
 * Both have the same shape (AppTheme.shapes.field) and the same border
 * colors, so a field looks the same on every screen.
 */

/**
 * The colors of every AppTextField: a filled box, the border gets the
 * main color while the user types in it.
 */
@Composable
fun app_text_field_colors(): TextFieldColors
{
    val background = AppTheme.colors.base.text_field_background
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = background,
        unfocusedContainerColor = background,
        disabledContainerColor = background,
        errorContainerColor = background,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        disabledBorderColor = MaterialTheme.colorScheme.outlineVariant
    )
}

/**
 * The colors of every text field with a border.
 */
@Composable
fun app_outlined_text_field_colors(): TextFieldColors
{
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
fun AppTextField(value: String,
                 onValueChange: (String) -> Unit,
                 modifier: Modifier = Modifier,
                 enabled: Boolean = true,
                 readOnly: Boolean = false,
                 textStyle: TextStyle = LocalTextStyle.current,
                 placeholder: @Composable (() -> Unit)? = null,
                 trailingIcon: @Composable (() -> Unit)? = null,
                 isError: Boolean = false,
                 keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
                 singleLine: Boolean = false,
                 colors: TextFieldColors = app_text_field_colors())
{
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        placeholder = placeholder,
        trailingIcon = trailingIcon,
        isError = isError,
        keyboardOptions = keyboardOptions,
        singleLine = singleLine,
        shape = AppTheme.shapes.field,
        colors = colors
    )
}

/**
 * The same field for code that needs the cursor position (the message
 * input). With [filled] it is a plain filled field with square corners
 * and no border; then give it TextFieldDefaults.colors as [colors].
 */
@Composable
fun AppTextField(value: TextFieldValue,
                 onValueChange: (TextFieldValue) -> Unit,
                 modifier: Modifier = Modifier,
                 enabled: Boolean = true,
                 readOnly: Boolean = false,
                 textStyle: TextStyle = LocalTextStyle.current,
                 placeholder: @Composable (() -> Unit)? = null,
                 trailingIcon: @Composable (() -> Unit)? = null,
                 isError: Boolean = false,
                 keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
                 singleLine: Boolean = false,
                 filled: Boolean = false,
                 colors: TextFieldColors = app_text_field_colors())
{
    if (filled)
    {
        // HINT: a plain filled field with square corners and no border,
        //       for the message input line of a chat
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            enabled = enabled,
            readOnly = readOnly,
            textStyle = textStyle,
            placeholder = placeholder,
            trailingIcon = trailingIcon,
            isError = isError,
            keyboardOptions = keyboardOptions,
            singleLine = singleLine,
            shape = RectangleShape,
            colors = colors
        )
        return
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        placeholder = placeholder,
        trailingIcon = trailingIcon,
        isError = isError,
        keyboardOptions = keyboardOptions,
        singleLine = singleLine,
        shape = AppTheme.shapes.field,
        colors = colors
    )
}

@Composable
fun AppOutlinedTextField(value: String,
                         onValueChange: (String) -> Unit,
                         modifier: Modifier = Modifier,
                         textStyle: TextStyle = LocalTextStyle.current,
                         label: @Composable (() -> Unit)? = null,
                         placeholder: @Composable (() -> Unit)? = null,
                         leadingIcon: @Composable (() -> Unit)? = null,
                         isError: Boolean = false,
                         visualTransformation: VisualTransformation = VisualTransformation.None,
                         singleLine: Boolean = false,
                         shape: Shape = AppTheme.shapes.field,
                         colors: TextFieldColors = app_outlined_text_field_colors())
{
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        textStyle = textStyle,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        isError = isError,
        visualTransformation = visualTransformation,
        singleLine = singleLine,
        shape = shape,
        colors = colors
    )
}
