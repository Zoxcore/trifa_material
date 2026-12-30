package com.zoffcc.applications.trifa.lists

import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.AppTheme
import GroupActions
import com.zoffcc.applications.trifa.HelperGeneric.GroupIdShort
import androidx.compose.foundation.ContextMenuArea
import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.StateGroups
import globalstore
import groupsettingsstore
import groupstore
import globalgrpstoreunreadmsgs
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import com.zoffcc.applications.trifa.ui.ConfirmDialog
import com.zoffcc.applications.trifa.ui.ListItemView
import com.zoffcc.applications.trifa.ui.ListPosition
import com.zoffcc.applications.trifa.ui.VerticallyScrollableArea
import com.zoffcc.applications.trifa.ui.rememberListStateWithPosition
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

/*
 * The group list on the left, its right click menu and the delete group dialog.
 */

@OptIn(DelicateCoroutinesApi::class)
@Composable
fun GroupList(
    groupList: StateGroups,
    position: ListPosition,
    peercollapsed: Boolean,
) = Column(
    modifier = Modifier.fillMaxHeight().width(if(peercollapsed) AppTheme.sizes.groups_collapsed_column_width else AppTheme.sizes.groups_column_width).background(Color.Transparent),
) {
    // HINT: null while the delete dialog is closed
    var itemToDelete by remember { mutableStateOf<GroupItem?>(null) }

    val delete_item = itemToDelete
    if (delete_item != null)
    {
        ConfirmDialog(
            title = i18n("ui.group.delete_title"),
            question = i18n("ui.group.delete_question"),
            confirm_label = i18n("ui.delete"),
            destructive = true,
            onConfirm = {
                itemToDelete = null
                GroupActions.delete_group(delete_item.groupId)
            },
            onDismiss = {
                itemToDelete = null
            }
        ) {
        // Stylish Group Item
        Surface(
            shape = AppTheme.shapes.extra_large,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(AppTheme.spacing.large),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.extra_small)
            ) {
                AppText(
                    // First 8 of groupid, then name
                    text = "${GroupIdShort(delete_item.groupId)} / ${delete_item.name}",
                    style = AppTheme.type.subtitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        }
    }

    val list_state = rememberListStateWithPosition(
        position = position,
        keys = groupList.groups.map { it.groupId },
        selected_key = groupList.selectedGroupId
    )
    VerticallyScrollableArea(modifier = Modifier.fillMaxSize(), scrollState = list_state) { scrollState ->
        LazyColumn(
            state = scrollState,
            modifier = Modifier
                .semantics {
                    contentDescription = i18n("ui.access_group_list")
                }
                .selectableGroup()
        ) {
            items(
                items = groupList.groups,
                key = { item -> item.groupId },
                contentType = { item -> item::class }
            ) { item ->
                val ListItemViewScope = rememberCoroutineScope()
                ListItemView(
                    onSelect = {
                        groupsettingsstore.visible(false)
                        ListItemViewScope.launch {
                            globalstore.try_clear_unread_group_message_count()
                        }
                        globalgrpstoreunreadmsgs.hard_clear(item.groupId)
                        groupstore.select(item.groupId)
                        groupstore.fullHistoryActive(false)
                               },
                    selected = (groupList.selectedGroupId == item.groupId)
                ) {
                    val modifier = Modifier
                        .heightIn(min = AppTheme.sizes.groupitem_height)
                        .fillMaxWidth()
                        .padding(vertical = AppTheme.spacing.small)
                        .padding(start = if(peercollapsed) AppTheme.spacing.tiny else AppTheme.spacing.tiny_plus, end = if(peercollapsed) 0.dp else AppTheme.spacing.tiny_plus)
                    ContextMenuArea(items = {
                        listOf(
                            ContextMenuItem(i18n("ui.group.menu_reconnect")) {
                                GlobalScope.launch {
                                    GroupActions.reconnect(item.groupId)
                                }
                            },
                            ContextMenuItem(i18n("ui.contact.menu_delete")) {
                                itemToDelete = item
                            },
                        )
                    }) {
                        GroupItemView(
                            groupItem = item,
                            modifier = modifier,
                            peercollapsed = peercollapsed
                        )
                    }
                }
            }
        }
    }
}
