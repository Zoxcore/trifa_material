@file:Suppress("FunctionName")

package com.zoffcc.applications.trifa.design.components

import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import com.zoffcc.applications.trifa.design.AppTheme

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
