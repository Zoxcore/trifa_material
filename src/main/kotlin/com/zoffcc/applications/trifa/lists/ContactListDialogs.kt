@file:Suppress("LocalVariableName", "FunctionName")

package com.zoffcc.applications.trifa.lists

import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18nF
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.components.AppDialog
import com.zoffcc.applications.trifa.design.components.AppTextButton
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.HelperGeneric.GroupIdShort
import com.zoffcc.applications.trifa.HelperGeneric.FriendPubkeyShort
import CustomVerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import groupstore
import com.zoffcc.applications.trifa.ui.ConfirmDialog

// HINT: sizes that only this file uses
private val CONTACT_CARD_AVATAR_SIZE = 40.dp
private val CONTACT_CARD_CORNER_RADIUS = 20.dp
private val INVITE_DIALOG_LIST_MAX_HEIGHT = 300.dp
private val INVITE_DIALOG_MAX_WIDTH = 360.dp

/*
 * The dialogs of the friend list (ContactList.kt).
 *
 * ConfirmContactDialog asks "are you sure?" and shows the friend it is
 * about. It is used for: delete friend, delete all messages, invite to group.
 * InviteToGroupDialog lets the user pick the group for an invite.
 */

/**
 * A question with a Cancel button and a confirm button, and a card that
 * shows [contact]. [destructive] makes the confirm button red.
 * [extra_content] is shown below the contact card.
 */
@Composable
fun ConfirmContactDialog(title: String,
                         question: String,
                         confirm_label: String,
                         destructive: Boolean,
                         contact: ContactItem,
                         onConfirm: () -> Unit,
                         onDismiss: () -> Unit,
                         extra_content: @Composable () -> Unit = {})
{
    ConfirmDialog(
        title = title,
        question = question,
        confirm_label = confirm_label,
        destructive = destructive,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    ) {
        // Modern Contact Card
        Surface(
            shape = RoundedCornerShape(CONTACT_CARD_CORNER_RADIUS),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(AppTheme.spacing.large),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
            ) {
                // Avatar Circle
                Box(
                    modifier = Modifier
                        .size(CONTACT_CARD_AVATAR_SIZE)
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    ProfileCircle(CONTACT_CARD_AVATAR_SIZE, contact)
                }

                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        // First 6 of pubkey, then username
                        text = "${FriendPubkeyShort(contact.pubkey)} / ${contact.name.take(20).ifEmpty { "Unknown" }}",
                        style = AppTheme.type.subtitle,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        extra_content()
    }
}

/**
 * The card "To the group <id> / <name>" inside the confirm invitation dialog.
 */
@Composable
fun InviteTargetGroupCard(group_id: String, group_name: String)
{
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
                text = i18n("ui.contact.to_the_group"),
                style = AppTheme.type.button,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            AppText(
                text = "${GroupIdShort(group_id)} / $group_name",
                style = AppTheme.type.subtitle,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Shows all groups. A click on a group calls [onGroupChosen] with the
 * group id and the group name. Nothing is sent here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InviteToGroupDialog(contact: ContactItem,
                        onGroupChosen: (String, String) -> Unit,
                        onDismiss: () -> Unit)
{
    AppDialog(onDismiss = onDismiss, max_width = INVITE_DIALOG_MAX_WIDTH) {
        Column(
            modifier = Modifier.padding(AppTheme.spacing.extra_large)
        ) {
            // Header Title
            AppText(
                text = i18n("ui.contact.invite_to_group"),
                style = AppTheme.type.dialog_title,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            AppText(
                text = i18nF("ui.contact.select_group_for", FriendPubkeyShort(contact.pubkey) + " / " + contact.name.take(20)),
                style = AppTheme.type.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = AppTheme.spacing.small, bottom = AppTheme.spacing.large)
            )

            val scrollState = rememberScrollState()

            // Scrollable Group Selection
            Box(
                modifier = Modifier
                    .weight(weight = 1f, fill = false)
                    .heightIn(max = INVITE_DIALOG_LIST_MAX_HEIGHT)
            ) {
                if (groupstore.state.groups.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(vertical = AppTheme.spacing.huge),
                        contentAlignment = Alignment.Center
                    ) {
                        AppText(
                            text = i18n("ui.contact.no_groups"),
                            style = AppTheme.type.body_large,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(scrollState),
                            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.extra_small)
                        ) {
                            // Top padding equivalent to LazyColumn's contentPadding
                            Spacer(modifier = Modifier.height(AppTheme.spacing.extra_small))

                            groupstore.state.groups.forEach { group ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(AppTheme.shapes.large)
                                        .clickable {
                                            onGroupChosen(group.groupId, group.name)
                                        }
                                        .padding(horizontal = AppTheme.spacing.large, vertical = AppTheme.spacing.medium_plus),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        AppText(
                                            text = group.name,
                                            style = AppTheme.type.body_large,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = FontWeight.SemiBold
                                        )

                                        Spacer(modifier = Modifier.height(AppTheme.spacing.extra_small))

                                        AppText(
                                            text = "ID: ${GroupIdShort(group.groupId)}...",
                                            style = AppTheme.type.body_small,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Bottom padding equivalent to LazyColumn's contentPadding
                            Spacer(modifier = Modifier.height(AppTheme.spacing.extra_small))
                        }

                        // The custom scrollbar placed next to the scrollable column
                        CustomVerticalScrollbar(
                            scrollState = scrollState,
                            modifier = Modifier.fillMaxHeight()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(AppTheme.spacing.large_plus))

            // Bottom Action Layout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                AppTextButton(
                    onClick = onDismiss
                ) {
                    AppText(
                        text = i18n("ui.cancel"),
                        style = AppTheme.type.button,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
