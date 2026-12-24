@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppTextField
import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.vector.rememberVectorPainter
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

private val QRCODE_BOX_SIZE_LARGE = 150.dp
private val QRCODE_BOX_START_PADDING = 5.dp

@Composable
fun ToxIDQRCode()
{
    val toxdata by toxdatastore.stateFlow.collectAsState()
    var show_large by remember { mutableStateOf(false) }
    ToxIDQRCodeLayout(
        tox_id = toxdata.mytoxid,
        show_large = show_large,
        onClick = { show_large = !show_large }
    )
}

/**
 * Draws a small QR code icon, or the large QR code of [tox_id] when
 * [show_large] is true. A click calls [onClick].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ToxIDQRCodeLayout(tox_id: String, show_large: Boolean, onClick: () -> Unit)
{
    val qrcode_painter = rememberQrCodePainter(tox_id, tox_id) {
        colors {
            dark = QrBrush.solid(AppTheme.colors.base.qr_code_dark)
            light = QrBrush.solid(AppTheme.colors.base.qr_code_light)
            frame = QrBrush.solid(AppTheme.colors.base.qr_code_frame)
        }
    }
    val qrcode_icon_painter = rememberVectorPainter(Icons.Filled.QrCode2)
    var painter: Painter = qrcode_icon_painter
    var box_size = AppTheme.sizes.mytoxid_height
    if (show_large)
    {
        painter = qrcode_painter
        box_size = QRCODE_BOX_SIZE_LARGE
    }
    Image(painter,
        modifier = Modifier.width(box_size).height(box_size)
            .padding(start = QRCODE_BOX_START_PADDING)
            .combinedClickable(onClick = onClick),
        contentDescription = "my ToxID QR-Code",
        contentScale = ContentScale.Fit)
}

@Composable
fun ToxIDTextField()
{
    val toxdata by toxdatastore.stateFlow.collectAsState()
    TopBarTextFieldLayout(
        value = toxdata.mytoxid,
        placeholder = i18n("ui.topbar.my_toxid"),
        enabled = true,
        read_only = true,
        width = AppTheme.sizes.mytoxid_width,
        height = AppTheme.sizes.mytoxid_height,
        onValueChange = {}
    )
}

@Composable
fun SaveDataPath()
{
    val savepathdata by savepathstore.stateFlow.collectAsState()
    TopBarTextFieldLayout(
        value = savepathdata.savePath,
        placeholder = i18n("ui.topbar.save_path"),
        enabled = savepathdata.savePathEnabled,
        read_only = false,
        width = AppTheme.sizes.savedata_path_width,
        height = AppTheme.sizes.savedata_path_height,
        onValueChange = { savepathstore.updatePath(it) }
    )
}

/**
 * Draws one of the two small text fields of the top bar (data folder,
 * Tox ID). It only uses its parameters.
 */
@Composable
fun TopBarTextFieldLayout(value: String,
                          placeholder: String,
                          enabled: Boolean,
                          read_only: Boolean,
                          width: Dp,
                          height: Dp,
                          onValueChange: (String) -> Unit)
{
    AppTextField(enabled = enabled, readOnly = read_only, singleLine = true,
        textStyle = TextStyle(fontSize = AppTheme.text.body_small),
        modifier = Modifier.width(width).height(height),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrect = false,
        ),
        value = value,
        placeholder = {
            AppText(placeholder, fontSize = AppTheme.text.body_small)
        },
        onValueChange = onValueChange)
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
