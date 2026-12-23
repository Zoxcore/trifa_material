@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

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
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.material.TextFieldDefaults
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
 */

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ToxIDQRCode()
{
    val toxdata by toxdatastore.stateFlow.collectAsState()
    val qrcodePainter = rememberQrCodePainter(toxdata.mytoxid, toxdata.mytoxid) {
        colors {
            dark = QrBrush.solid(AppTheme.colors.base.qr_code_dark)
            light = QrBrush.solid(AppTheme.colors.base.qr_code_light)
            frame = QrBrush.solid(AppTheme.colors.base.qr_code_frame)
        }
    }

    val QRCODE_BOX_WIDTH_SMALL = AppTheme.sizes.mytoxid_height
    val QRCODE_BOX_HEIGHT_SMALL = AppTheme.sizes.mytoxid_height
    val QRCODE_BOX_WIDTH_LARGE = 150.dp
    val QRCODE_BOX_HEIGHT_LARGE = 150.dp
    var qrcode_box_width by remember { mutableStateOf(QRCODE_BOX_WIDTH_SMALL) }
    var qrcode_box_height by remember { mutableStateOf(QRCODE_BOX_HEIGHT_SMALL) }
    var qrcode_box_small by remember { mutableStateOf(true)}
    val image_qrcode_icon = rememberVectorPainter(Icons.Filled.QrCode2)
    Image(if (qrcode_box_small) image_qrcode_icon else qrcodePainter,
        modifier = Modifier.width(qrcode_box_width).
        height(qrcode_box_height).
        padding(start = 5.dp).
        combinedClickable(onClick = {
                if (qrcode_box_small)
                {
                    qrcode_box_width = QRCODE_BOX_WIDTH_LARGE
                    qrcode_box_height = QRCODE_BOX_HEIGHT_LARGE
                    qrcode_box_small = false
                }
                else
                {
                    qrcode_box_width = QRCODE_BOX_WIDTH_SMALL
                    qrcode_box_height = QRCODE_BOX_HEIGHT_SMALL
                    qrcode_box_small = true
                }
            })
        ,
        contentDescription = "my ToxID QR-Code",
        contentScale = ContentScale.Fit)
}

@Composable
fun ToxIDTextField()
{
    val toxdata by toxdatastore.stateFlow.collectAsState()
    TextField(enabled = true, readOnly = true, singleLine = true,
        textStyle = TextStyle(fontSize = AppTheme.text.body_small),
        modifier = Modifier.width(AppTheme.sizes.mytoxid_width).height(AppTheme.sizes.mytoxid_height).padding(0.dp),
        colors = TextFieldDefaults.textFieldColors(backgroundColor = AppTheme.colors.base.text_field_background),
        keyboardOptions = KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrect = false,
    ), value = toxdata.mytoxid, placeholder = {
        Text("my ToxID ...", fontSize = AppTheme.text.body_small)
    }, onValueChange = {})
}

@Composable
fun SaveDataPath()
{
    val savepathdata by savepathstore.stateFlow.collectAsState()
    TextField(enabled = savepathdata.savePathEnabled, singleLine = true,
        textStyle = TextStyle(fontSize = AppTheme.text.body_small),
        modifier = Modifier.width(AppTheme.sizes.savedata_path_width).height(AppTheme.sizes.savedata_path_height).padding(0.dp),
        colors = TextFieldDefaults.textFieldColors(backgroundColor = AppTheme.colors.base.text_field_background),
        keyboardOptions = KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrect = false,
    ), value = savepathdata.savePath, placeholder = {
        Text("save file path ...", fontSize = AppTheme.text.body_small)
    }, onValueChange = {
        savepathstore.updatePath(it)
    })
}

@Composable
fun UIScaleItem(
    label: String,
    description: String,
    setting: @Composable (RowScope.() -> Unit),
) = Row(Modifier.randomDebugBorder().fillMaxWidth().height(AppTheme.sizes.uiscale_item_height)
    .padding(horizontal = 16.dp).
    semantics(mergeDescendants = true) { // it would be nicer to derive the contentDescriptions from the descendants automatically
    // which is currently not supported in Compose for Desktop
    // see https://github.com/JetBrains/compose-jb/issues/2111
    contentDescription = description
}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
    Text(label)
    setting()
}
