@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection", "PackageDirectoryMismatch", "SimplifyBooleanWithConstants")

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterEnd
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.MainActivity.Companion.DEBUG_MESSAGE_SCROLLING
import com.zoffcc.applications.trifa2.rememberChatScrollManager
import kotlinx.coroutines.launch

/*
 * The scrolling list of messages in a group. One message is drawn by GroupChatMessage().
 */

// ============================================================================
// UI COMPOSABLES
// ============================================================================

@Composable
internal fun GroupMessages(
    ui_scale: Float,
    selectedGroupId: String?,
    onReplySelected: (UIGroupMessage) -> Unit,
    onDeleteSelected: (UIGroupMessage) -> Unit,
    onEmojiSelected: (UIGroupMessage, String) -> Unit
) {
    val listState = rememberLazyListState()
    val grpmsgs by groupmessagestore.stateFlow.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    if (DEBUG_MESSAGE_SCROLLING) {
        println("[STATE] GroupMessages recomposed. DB Messages: ${grpmsgs.groupmessages.size}, SelectedGroupId: $selectedGroupId")
    }

    val lastSerial = grpmsgs.groupmessages.lastOrNull()?.msgDatabaseId
    val messagesSize = grpmsgs.groupmessages.size
    val currentMessagesSize by remember {
        derivedStateOf { grpmsgs.groupmessages.size }
    }

    // All complex scrolling logic is neatly handled by the manager here
    val scrollManager = rememberChatScrollManager(
        listState = listState,
        messagesSize = messagesSize,
        lastSerial = lastSerial,
        selectedRoomId = selectedGroupId,
        expectedItemCount = { dbCount ->
            val loadMoreCount = if (!groupstore.state.fullHistoryActive) 1 else 0
            dbCount + loadMoreCount + 2
        },
        snapToBottomNewItemCount = SNAP_TO_BOTTOM_NEW_ITEM_COUNT,
        scrollToBottomOffset = LAST_MSG_SCROLL_TO_SCROLL_OFFSET
    )

    // --- FAB VISIBILITY FIX ---
    // Calculate exactly if the user is visually at the bottom directly from the LazyListState layout.
    // This guarantees the FAB shows 100% of the time when scrolled away from the bottom,
    // avoiding any delays or missed state updates from the complex scroll manager.
    val isAtBottom by remember {
        derivedStateOf {
            // HINT: ask Compose directly whether there is still content below the
            // viewport. This is the very same signal the ChatScrollManager uses,
            // so the FAB and stick-to-bottom can never disagree.
            //
            // The old index/offset arithmetic reported "at bottom" in cases where
            // another message was already below the fold, so the FAB stayed hidden
            // even though the list was not at the bottom.
            !listState.canScrollForward
        }
    }

    // -------------------------------------------------------------------
    // NEW: SCROLLBAR USER-DRAG DETECTION
    //
    // The desktop VerticalScrollbar does not reliably set
    // LazyListState.isScrollInProgress while the thumb is dragged.
    //
    // Therefore we observe the scrollbar's own interaction source and tell
    // the scroll manager when a real user scrollbar drag is active.
    // -------------------------------------------------------------------
    val scrollbarInteractionSource = remember { MutableInteractionSource() }

    LaunchedEffect(scrollbarInteractionSource) {
        scrollbarInteractionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    // User started pulling the scrollbar thumb.
                    if (DEBUG_MESSAGE_SCROLLING) {
                        println("[SCROLLBAR UI] GroupMessages scrollbar drag started")
                    }

                    scrollManager.onScrollbarDragChanged(true)
                }

                is DragInteraction.Stop -> {
                    // User stopped pulling the scrollbar thumb.
                    if (DEBUG_MESSAGE_SCROLLING) {
                        println("[SCROLLBAR UI] GroupMessages scrollbar drag stopped")
                    }

                    scrollManager.onScrollbarDragChanged(false)
                }

                is DragInteraction.Cancel -> {
                    // Scrollbar drag was cancelled.
                    if (DEBUG_MESSAGE_SCROLLING) {
                        println("[SCROLLBAR UI] GroupMessages scrollbar drag cancelled")
                    }

                    scrollManager.onScrollbarDragChanged(false)
                }
            }
        }
    }

    // HINT: the box above the input (for example the private chat banner) can appear and
    // make this list shorter. If the list was at the bottom before that, keep it at the bottom.
    LaunchedEffect(listState)
    {
        var last_height = -1
        var last_was_at_bottom = true
        snapshotFlow {
            Pair(listState.layoutInfo.viewportEndOffset - listState.layoutInfo.viewportStartOffset, listState.canScrollForward)
        }.collect { (height, can_scroll_forward) ->
            val got_shorter = (last_height > 0) && (height > 0) && (height < last_height)
            if (got_shorter && last_was_at_bottom && can_scroll_forward)
            {
                try
                {
                    val last_index = listState.layoutInfo.totalItemsCount - 1
                    if (last_index >= 0)
                    {
                        listState.scrollToItem(last_index, LAST_MSG_SCROLL_TO_SCROLL_OFFSET)
                    }
                } catch (_: Exception)
                {
                }
            }
            last_height = height
            last_was_at_bottom = !can_scroll_forward
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 4.dp, end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            state = listState
        ) {
            item(key = "FIRST_ITEM") {
                Spacer(Modifier.size(SPACE_BEFORE_FIRST_MESSAGE))
            }

            if (!groupstore.state.fullHistoryActive) {
                item(key = "load_more_button_key") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = {
                                if (DEBUG_MESSAGE_SCROLLING) {
                                    println("[USER ACTION] Load Older Messages button clicked.")
                                }

                                // Tell the scroll manager that this is an explicit "load older history" action.
                                // This disables stick-to-bottom and prevents an initial/safety snap to bottom.
                                scrollManager.userLoadedOlderMessages()

                                groupstore.fullHistoryActive(true)
                            }
                        ) {
                            Text("Load Older Messages")
                        }
                    }
                }
            }

            itemsIndexed(grpmsgs.groupmessages, key = { _, item -> item.msgDatabaseId }) { index, item ->
                // HINT: messages of the same sender in a row form a cluster
                val previous_message = grpmsgs.groupmessages.getOrNull(index - 1)
                val next_message = grpmsgs.groupmessages.getOrNull(index + 1)
                val is_first = (previous_message == null) || (previous_message.user != item.user)
                val is_last = (next_message == null) || (next_message.user != item.user)
                GroupChatMessage(
                    isMyMessage = item.user == myUser,
                    groupmessage = item,
                    ui_scale = ui_scale,
                    isFirstInCluster = is_first,
                    isLastInCluster = is_last,
                    onReplySelected = onReplySelected,
                    onDeleteSelected = onDeleteSelected,
                    onEmojiSelected = onEmojiSelected
                )
            }

            item(key = "LAST_ITEM") {
                Box(Modifier.height(SPACE_AFTER_LAST_MESSAGE))
            }
        }

        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(listState),
            modifier = Modifier
                .fillMaxHeight()
                .align(CenterEnd)
                .width(10.dp),
            // NEW: allow detection of real user scrollbar dragging
            interactionSource = scrollbarInteractionSource
        )

        JumpToBottomFab(
            visible = !isAtBottom, // Show FAB 100% reliably when the list is scrolled away from the bottom
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 8.dp, end = 0.dp),
            onClick = {
                coroutineScope.launch {
                    scrollManager.jumpToBottom(currentMessagesSize)
                }
            }
        )
    }
}

@Composable
fun JumpToBottomFab(
    visible: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
        modifier = modifier
    ) {
        SmallFloatingActionButton(
            shape = CircleShape,
            modifier = Modifier
                // Added padding to increase the layout bounds of the composable.
                // This gives the shadow space to render so it doesn't get
                // chopped into a square by the AnimatedVisibility layer.
                .padding(16.dp)
                .size(40.dp),
            onClick = onClick
        ) {
            Icon(
                imageVector = Icons.Filled.ArrowDownward,
                contentDescription = "Jump to bottom",
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun PeerPic(user: User, ui_scale: Float) {
    val imageSize = calc_avatar_size(AVATAR_SIZE * ui_scale)

    val painter = user.picture?.let {
        painterResource(it)
    } ?: object : Painter() {
        override val intrinsicSize: Size = Size(imageSize, imageSize)

        override fun DrawScope.onDraw() {
            drawRect(user.color, size = Size(imageSize * 4, imageSize * 4))
        }
    }

    Image(
        modifier = Modifier
            .size(imageSize.dp)
            .clip(CircleShape),
        contentScale = ContentScale.Crop,
        painter = painter,
        contentDescription = "Peer picture",
        colorFilter = ColorFilter.tint(user.color, BlendMode.Modulate)
    )
}
