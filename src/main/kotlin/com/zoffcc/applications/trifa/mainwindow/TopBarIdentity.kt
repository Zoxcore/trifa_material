@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.zoffcc.applications.trifa.ui.Tooltip
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.alexzhirkevich.qrose.options.QrBrush
import io.github.alexzhirkevich.qrose.options.solid
import io.github.alexzhirkevich.qrose.rememberQrCodePainter

/*
 * Parts of the top bar that show who we are: the data folder, our Tox ID,
 * the QR code of the Tox ID, and the frame around the text scale slider.
 *
 * Each part is split in two: the function with the short name reads the
 * store, the ...Layout function only draws.
 */

// HINT: sizes that only this file uses
private val IDENTITY_LINE_HEIGHT = 37.dp
private val IDENTITY_LINE_START_PADDING = 12.dp
private val IDENTITY_LINE_END_PADDING = 5.dp
private val QRCODE_BUTTON_SIZE = 28.dp
private val QRCODE_BUTTON_ICON_SIZE = 20.dp
private val QRCODE_BUTTON_CORNER = 8.dp
private val QRCODE_POPUP_GAP = 8.dp
private val QRCODE_POPUP_PADDING = 12.dp
private val QRCODE_POPUP_CODE_SIZE = 176.dp
private val QRCODE_POPUP_SHADOW = 8.dp

@Composable
fun ToxIDQRCode()
{
    val toxdata by toxdatastore.stateFlow.collectAsState()
    var show_large by remember { mutableStateOf(false) }
    ToxIDQRCodeLayout(
        tox_id = toxdata.mytoxid,
        show_large = show_large,
        onClick = { show_large = !show_large },
        onDismiss = { show_large = false }
    )
}

/**
 * Draws the small QR code button. With [show_large] the QR code of
 * [tox_id] is shown in a card that floats below the button, nothing else
 * in the window moves. A click on the button calls [onClick], a click
 * anywhere else calls [onDismiss]. It only uses its parameters.
 */
@Composable
fun ToxIDQRCodeLayout(tox_id: String, show_large: Boolean, onClick: () -> Unit, onDismiss: () -> Unit)
{
    // HINT: without a Tox ID there is nothing to show
    val has_tox_id = tox_id.isNotEmpty()
    var icon_tint = AppTheme.colors.base.text
    var border_color = AppTheme.colors.base.field_border
    var border_width = AppTheme.sizes.border_thin
    if (!has_tox_id)
    {
        icon_tint = AppTheme.colors.base.text_soft
    }
    if (show_large)
    {
        border_color = MaterialTheme.colorScheme.primary
        border_width = AppTheme.sizes.border_thin * 2
    }
    val button_shape = RoundedCornerShape(QRCODE_BUTTON_CORNER)
    Box {
        Tooltip(text = i18n("ui.topbar.my_toxid")) {
            Box(modifier = Modifier.size(QRCODE_BUTTON_SIZE)
                .clip(button_shape)
                .background(AppTheme.colors.base.panel_background)
                .border(border_width, border_color, button_shape)
                .clickable(enabled = has_tox_id, onClick = onClick),
                contentAlignment = Alignment.Center) {
                Icon(
                    modifier = Modifier.size(QRCODE_BUTTON_ICON_SIZE),
                    imageVector = Icons.Filled.QrCode2,
                    tint = icon_tint,
                    contentDescription = "my ToxID QR-Code")
            }
        }
        if (show_large && has_tox_id)
        {
            val popup_offset_y = with(LocalDensity.current) { (QRCODE_BUTTON_SIZE + QRCODE_POPUP_GAP).roundToPx() }
            // HINT: a Popup floats above the window content. "focusable"
            //       makes a click outside of it call onDismissRequest
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, popup_offset_y),
                onDismissRequest = onDismiss,
                properties = PopupProperties(focusable = true)
            ) {
                ToxIDQRCodePopupCard(tox_id = tox_id, onClick = onDismiss)
            }
        }
    }
}

/**
 * The floating card with the large QR code of [tox_id].
 * A click on it calls [onClick].
 */
@Composable
private fun ToxIDQRCodePopupCard(tox_id: String, onClick: () -> Unit)
{
    val qrcode_painter = rememberQrCodePainter(tox_id, tox_id) {
        colors {
            dark = QrBrush.solid(AppTheme.colors.base.qr_code_dark)
            light = QrBrush.solid(AppTheme.colors.base.qr_code_light)
            frame = QrBrush.solid(AppTheme.colors.base.qr_code_frame)
        }
    }
    Box(modifier = Modifier
        .shadow(QRCODE_POPUP_SHADOW, AppTheme.shapes.card)
        .clip(AppTheme.shapes.card)
        .background(AppTheme.colors.base.text_field_background)
        .border(AppTheme.sizes.border_thin, AppTheme.colors.base.field_border, AppTheme.shapes.card)
        .clickable(onClick = onClick)
        .padding(QRCODE_POPUP_PADDING)) {
        Image(qrcode_painter,
            modifier = Modifier.size(QRCODE_POPUP_CODE_SIZE),
            contentDescription = "my ToxID QR-Code",
            contentScale = ContentScale.Fit)
    }
}

/**
 * The line of the top bar card that shows our Tox ID. The text can be
 * selected and copied, but not changed. The QR code button is at its end.
 */
@Composable
fun ToxIDTextField()
{
    val toxdata by toxdatastore.stateFlow.collectAsState()
    TopBarIdentityLineLayout(
        icon = Icons.Filled.Badge,
        value = toxdata.mytoxid,
        placeholder = i18n("ui.topbar.my_toxid"),
        enabled = true,
        read_only = true,
        monospace = true,
        onValueChange = {},
        trailing = { ToxIDQRCode() }
    )
}

/**
 * The line of the top bar card that shows the data folder. The folder
 * can be changed as long as Tox is not started.
 */
@Composable
fun SaveDataPath()
{
    val savepathdata by savepathstore.stateFlow.collectAsState()
    TopBarIdentityLineLayout(
        icon = Icons.Filled.Folder,
        value = savepathdata.savePath,
        placeholder = i18n("ui.topbar.save_path"),
        enabled = savepathdata.savePathEnabled,
        read_only = false,
        monospace = false,
        onValueChange = { savepathstore.updatePath(it) },
        trailing = {}
    )
}

/**
 * Draws one line of the top bar card (data folder, Tox ID): a small
 * icon, the text in one line, and [trailing] at the end. The text has
 * no box of its own, the card around it is the box.
 * It only uses its parameters.
 */
// HINT: Compose wants another kind of text field here. It works in a different way,
//       so everything that uses this would have to be changed. The old one still works
@Suppress("DEPRECATION")
@Composable
fun TopBarIdentityLineLayout(icon: ImageVector,
                             value: String,
                             placeholder: String,
                             enabled: Boolean,
                             read_only: Boolean,
                             monospace: Boolean,
                             onValueChange: (String) -> Unit,
                             trailing: @Composable () -> Unit)
{
    var text_color = AppTheme.colors.base.text
    if (!enabled)
    {
        text_color = AppTheme.colors.base.text_soft
    }
    var font_family: FontFamily = FontFamily.Default
    if (monospace)
    {
        font_family = FontFamily.Monospace
    }
    Row(modifier = Modifier.fillMaxWidth().height(IDENTITY_LINE_HEIGHT)
        .padding(start = IDENTITY_LINE_START_PADDING, end = IDENTITY_LINE_END_PADDING),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(
            modifier = Modifier.size(AppTheme.sizes.icon_medium),
            imageVector = icon,
            tint = AppTheme.colors.base.text_soft,
            contentDescription = placeholder)
        BasicTextField(
            modifier = Modifier.weight(1f),
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            readOnly = read_only,
            singleLine = true,
            textStyle = TextStyle(fontSize = AppTheme.text.body_small, color = text_color, fontFamily = font_family),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
            ),
            decorationBox = { inner_text_field ->
                // HINT: an empty line shows what it is for
                if (value.isEmpty())
                {
                    AppText(placeholder, fontSize = AppTheme.text.body_small,
                        color = AppTheme.colors.base.text_soft, maxLines = 1)
                }
                inner_text_field()
            })
        trailing()
    }
}

@Composable
fun UIScaleItem(
    label: String,
    description: String,
    setting: @Composable (RowScope.() -> Unit),
) = Row(Modifier.randomDebugBorder().fillMaxWidth().height(AppTheme.sizes.uiscale_item_height)
    .padding(horizontal = AppTheme.spacing.large).
    semantics(mergeDescendants = true) { // it would be nicer to derive the contentDescriptions from the descendants automatically
    // which is currently not supported in Compose for Desktop
    // see https://github.com/JetBrains/compose-jb/issues/2111
    contentDescription = description
}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
    AppText(label)
    setting()
}
