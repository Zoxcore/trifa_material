@file:Suppress("FunctionName")

package com.zoffcc.applications.trifa.design.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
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
 *   AppTextField          a filled field with a line below it (most fields)
 *   AppOutlinedTextField  a field with a border and a label (dialogs)
 */

/**
 * The colors of every filled text field of the app.
 */
@Composable
fun app_text_field_colors(): TextFieldColors
{
    val background = AppTheme.colors.base.text_field_background
    return TextFieldDefaults.colors(
        focusedContainerColor = background,
        unfocusedContainerColor = background,
        disabledContainerColor = background,
        errorContainerColor = background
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
        colors = colors
    )
}

/**
 * The same field for code that needs the cursor position (the message input).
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
                 colors: TextFieldColors = app_text_field_colors())
{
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
