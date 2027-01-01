@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection", "PackageDirectoryMismatch", "SimplifyBooleanWithConstants")

import androidx.compose.ui.layout.onPlaced
import androidx.compose.runtime.CompositionLocalProvider
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18nF
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.components.ChatScrollbar
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.IgnoredErrors
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterEnd
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.MainActivity.Companion.DEBUG_MESSAGE_SCROLLING
import com.zoffcc.applications.trifa.chat.rememberChatScrollManager
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// HINT: sizes that only this file uses
private val JUMP_TO_BOTTOM_BUTTON_SIZE = 40.dp

/*
 * The scrolling list of messages of a chat. The friend chat (Messages) and
 * the group chat (GroupMessages) both use it.
 *
 * It has: the i18n("ui.chat.load_older") button, the messages, the scrollbar
 * and the "jump to bottom" button. The scrolling rules are in ChatScrollManager,
 * the Page Up and Page Down keys in PageKeyScroller.
 */

/**
 * [message_id] gives the database id of a message (the list key).
 * [sender] gives the sender of a message: messages of the same sender
 * in a row form a cluster. [messageContent] draws one message.
 * [older_messages_count] is the number of messages that are not loaded.
 * If it is not 0, a button at the top of the list loads them.
 * [keep_bottom_when_list_gets_shorter]: a box that appears above the
 * input makes the list shorter; stay at the bottom then.
 * [search_text] is marked in the messages, null if the user does not search.
 * While searching long messages are not folded, so that the found text can be seen.
 */
@Composable
internal fun <T> MessageList(selectedRoomId: String?,
                             messages: List<T>,
                             message_id: (T) -> Long,
                             sender: (T) -> Any?,
                             older_messages_count: () -> Int,
                             onLoadFullHistory: () -> Unit,
                             keep_bottom_when_list_gets_shorter: Boolean,
                             search_text: String?,
                             log_name: String,
                             messageContent: @Composable (item: T, is_first_in_cluster: Boolean, is_last_in_cluster: Boolean) -> Unit)
{
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    remember(selectedRoomId) { UnfoldedMessages.chat_is_shown(selectedRoomId) }
    var folding_list: LazyListState? = listState
    if (search_text != null)
    {
        folding_list = null
    }

    if (DEBUG_MESSAGE_SCROLLING) {
        println("[STATE] $log_name recomposed. DB Messages: ${messages.size}, Selected: $selectedRoomId")
    }

    val last_message = messages.lastOrNull()
    var lastSerial: Long? = null
    if (last_message != null)
    {
        lastSerial = message_id(last_message)
    }
    val messagesSize = messages.size
    // HINT: always the newest size, also inside the click handler further down
    val currentMessagesSize by rememberUpdatedState(messages.size)

    // All complex scrolling logic is neatly handled by the manager here
    val scrollManager = rememberChatScrollManager(
        listState = listState,
        messagesSize = messagesSize,
        lastSerial = lastSerial,
        selectedRoomId = selectedRoomId,
        expectedItemCount = { dbCount ->
            var loadMoreCount = 0
            if (older_messages_count() > 0)
            {
                loadMoreCount = 1
            }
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
                        println("[SCROLLBAR UI] $log_name scrollbar drag started")
                    }

                    scrollManager.onScrollbarDragChanged(true)
                }

                is DragInteraction.Stop -> {
                    // User stopped pulling the scrollbar thumb.
                    if (DEBUG_MESSAGE_SCROLLING) {
                        println("[SCROLLBAR UI] $log_name scrollbar drag stopped")
                    }

                    scrollManager.onScrollbarDragChanged(false)
                }

                is DragInteraction.Cancel -> {
                    // Scrollbar drag was cancelled.
                    if (DEBUG_MESSAGE_SCROLLING) {
                        println("[SCROLLBAR UI] $log_name scrollbar drag cancelled")
                    }

                    scrollManager.onScrollbarDragChanged(false)
                }
            }
        }
    }

    // HINT: the box above the input (for example the private chat banner) can appear and
    // make this list shorter. If the list was at the bottom before that, keep it at the bottom.
    if (keep_bottom_when_list_gets_shorter)
    {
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
                    } catch (e: Exception)
                    {
                        IgnoredErrors.log("MessageList.kt:MessageList", e)
                    }
                }
                last_height = height
                last_was_at_bottom = !can_scroll_forward
            }
        }
    }

    // HINT: the action bar of a message must stay inside of the visible list
    val list_place = remember { PlaceOnScreen() }
    val page_key_scroller = remember(listState) { PageKeyScroller(listState, coroutineScope) }

    Box(Modifier.fillMaxSize().onPreviewKeyEvent { page_key_scroller.handle_key(it) }) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = AppTheme.spacing.extra_small, end = AppTheme.spacing.small_plus)
                .onPlaced { list_place.coordinates = it },
            verticalArrangement = Arrangement.spacedBy(0.dp),
            state = listState
        ) {
            item(key = "FIRST_ITEM") {
                Spacer(Modifier.size(AppTheme.sizes.space_before_first_message))
            }

            if (older_messages_count() > 0) {
                item(key = "load_more_button_key") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = AppTheme.spacing.small),
                        contentAlignment = Alignment.Center
                    ) {
                        AppButton(
                            round = true,
                            onClick = {
                                if (DEBUG_MESSAGE_SCROLLING) {
                                    println("[USER ACTION] Load Older Messages button clicked.")
                                }

                                // Tell the scroll manager that this is an explicit "load older history" action.
                                // This disables stick-to-bottom and prevents an initial/safety snap to bottom.
                                scrollManager.userLoadedOlderMessages()

                                onLoadFullHistory()
                            }
                        ) {
                            AppText(i18nF("ui.chat.load_older", older_messages_count()))
                        }
                    }
                }
            }

            itemsIndexed(messages, key = { _, item -> message_id(item) }) { index, item ->
                // HINT: messages of the same sender in a row form a cluster
                val previous_message = messages.getOrNull(index - 1)
                val next_message = messages.getOrNull(index + 1)
                val is_first = (previous_message == null) || (sender(previous_message) != sender(item))
                val is_last = (next_message == null) || (sender(next_message) != sender(item))
                CompositionLocalProvider(
                    LocalMessageListPlace provides list_place,
                    LocalFoldingList provides folding_list,
                    LocalSearchText provides search_text
                ) {
                    messageContent(item, is_first, is_last)
                }
            }

            item(key = "LAST_ITEM") {
                Box(Modifier.height(AppTheme.sizes.space_after_last_message))
            }
        }

        ChatScrollbar(
            list_state = listState,
            modifier = Modifier
                .fillMaxHeight()
                .align(CenterEnd)
                .width(AppTheme.sizes.scrollbar_width),
            // NEW: allow detection of real user scrollbar dragging
            interaction_source = scrollbarInteractionSource
        )

        JumpToBottomFab(
            visible = !isAtBottom, // Show FAB 100% reliably when the list is scrolled away from the bottom
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = AppTheme.spacing.small, end = 0.dp),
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
                .padding(AppTheme.spacing.large)
                .size(JUMP_TO_BOTTOM_BUTTON_SIZE),
            onClick = onClick
        ) {
            Icon(
                imageVector = Icons.Filled.ArrowDownward,
                contentDescription = "Jump to bottom",
                modifier = Modifier.size(AppTheme.sizes.icon_large)
            )
        }
    }
}
