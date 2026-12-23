@file:Suppress("FunctionName")

package com.zoffcc.applications.trifa.design.components

import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit

/*
 * Every text of the app is drawn with AppText. Pick a named style:
 *
 *     AppText("Settings", style = AppTheme.type.page_title)
 *
 * Without a style the text has the style of the place it is in (for
 * example the text style of a button). The other parameters change one
 * thing of the style, they are the same as those of the Material 3 Text.
 *
 * Because all texts come through here, a redesign can change how every
 * text is drawn in this one place.
 */

@Composable
fun AppText(text: String,
            modifier: Modifier = Modifier,
            color: Color = Color.Unspecified,
            fontSize: TextUnit = TextUnit.Unspecified,
            fontStyle: FontStyle? = null,
            fontWeight: FontWeight? = null,
            fontFamily: FontFamily? = null,
            letterSpacing: TextUnit = TextUnit.Unspecified,
            textDecoration: TextDecoration? = null,
            textAlign: TextAlign? = null,
            lineHeight: TextUnit = TextUnit.Unspecified,
            overflow: TextOverflow = TextOverflow.Clip,
            softWrap: Boolean = true,
            maxLines: Int = Int.MAX_VALUE,
            minLines: Int = 1,
            onTextLayout: ((TextLayoutResult) -> Unit)? = null,
            style: TextStyle = LocalTextStyle.current)
{
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style
    )
}

/**
 * The same for a text with parts in different styles (AnnotatedString).
 */
@Composable
fun AppText(text: AnnotatedString,
            modifier: Modifier = Modifier,
            color: Color = Color.Unspecified,
            fontSize: TextUnit = TextUnit.Unspecified,
            fontStyle: FontStyle? = null,
            fontWeight: FontWeight? = null,
            fontFamily: FontFamily? = null,
            letterSpacing: TextUnit = TextUnit.Unspecified,
            textDecoration: TextDecoration? = null,
            textAlign: TextAlign? = null,
            lineHeight: TextUnit = TextUnit.Unspecified,
            overflow: TextOverflow = TextOverflow.Clip,
            softWrap: Boolean = true,
            maxLines: Int = Int.MAX_VALUE,
            minLines: Int = 1,
            inlineContent: Map<String, InlineTextContent> = mapOf(),
            onTextLayout: (TextLayoutResult) -> Unit = {},
            style: TextStyle = LocalTextStyle.current)
{
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        inlineContent = inlineContent,
        onTextLayout = onTextLayout,
        style = style
    )
}
