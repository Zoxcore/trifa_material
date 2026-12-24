@file:OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.AppTheme
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragData
import androidx.compose.ui.draganddrop.dragData
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.net.URI
import java.nio.file.LinkOption
import kotlin.io.path.exists
import kotlin.io.path.toPath

/*
 * What the chat shows while the user drags a file over it.
 */

@Composable
fun DragAndDropDescription(modifier: Modifier, color: Color) {
    val modifier2 = modifier.padding(vertical = AppTheme.spacing.tiny)
    AppText(
        i18n("ui.chat.drop_files"),
        fontSize = AppTheme.text.title_small,
        modifier = modifier2,
        color = color
    )
}

/**
 * Receives files that are dragged from the desktop onto a chat.
 * [onDraggingChange] is told when a drag enters or leaves the area.
 */
private class FileDropTarget(val onDraggingChange: (Boolean) -> Unit,
                             val mayDrop: () -> Boolean,
                             val onFileDropped: (String, String) -> Unit) : DragAndDropTarget
{
    override fun onExited(event: DragAndDropEvent)
    {
        onDraggingChange(false)
    }

    override fun onEntered(event: DragAndDropEvent)
    {
        onDraggingChange(true)
    }

    override fun onEnded(event: DragAndDropEvent)
    {
        onDraggingChange(false)
    }

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onDrop(event: DragAndDropEvent): Boolean
    {
        onDraggingChange(false)
        if (!mayDrop())
        {
            return true
        }
        // HINT: only files are taken. Dropped pictures or text are ignored
        if (event.dragData() is DragData.FilesList)
        {
            val newFiles = (event.dragData() as DragData.FilesList).readFiles().mapNotNull { it1: String ->
                URI(it1).toPath().takeIf { it.exists(LinkOption.NOFOLLOW_LINKS) }
            }
            newFiles.forEach {
                if (it.toAbsolutePath().toString().isNotEmpty())
                {
                    onFileDropped(it.toAbsolutePath().parent.toString(), it.toAbsolutePath().fileName.toString())
                }
            }
        }
        return true
    }
}

private val DROP_AREA_PADDING = 10.dp
private val DROP_AREA_BORDER_WIDTH = 5.dp
private val DROP_AREA_BORDER_CORNER_RADIUS = 25.dp
private const val DROP_AREA_TEXT_SPACER_WEIGHT = 0.6f

/**
 * The upper part of a chat. Normally it shows [content] (the message
 * list). While files are dragged over it, it shows "drop here" instead.
 *
 * [mayDrop] is asked when something is dropped; false ignores the drop.
 * [onFileDropped] is called for each dropped file with its directory and
 * its file name. [key] is the open chat: a new chat gets a new drop target.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun ColumnScope.FileDropArea(key: String?,
                             mayDrop: () -> Boolean,
                             onFileDropped: (String, String) -> Unit,
                             content: @Composable () -> Unit)
{
    var isDragging by remember { mutableStateOf(false) }
    val dragAndDropTarget = remember(key) {
        FileDropTarget(
            onDraggingChange = {
                isDragging = it
            },
            mayDrop = mayDrop,
            onFileDropped = onFileDropped
        )
    }
    var area_background = Color.Transparent
    if (isDragging)
    {
        area_background = AppTheme.colors.base.drop_area_background
    }
    Box(Modifier.weight(1f)
        .background(color = area_background)
        .dragAndDropTarget(
            shouldStartDragAndDrop = { true },
            target = dragAndDropTarget
        )) {
        if (isDragging)
        {
            Column(modifier = Modifier.fillMaxSize()
                .padding(all = DROP_AREA_PADDING)
                .dashedBorder(color = AppTheme.colors.base.drop_area_active,
                    strokeWidth = DROP_AREA_BORDER_WIDTH,
                    cornerRadiusDp = DROP_AREA_BORDER_CORNER_RADIUS)) {
                Spacer(modifier = Modifier.weight(DROP_AREA_TEXT_SPACER_WEIGHT))
                DragAndDropDescription(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = AppTheme.colors.base.drop_area_active
                )
                Spacer(modifier = Modifier.weight(DROP_AREA_TEXT_SPACER_WEIGHT))
            }
        }
        else
        {
            content()
        }
    }
}
