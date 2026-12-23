@file:Suppress("LocalVariableName", "FunctionName")

package org.briarproject.briar.desktop.contact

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
import androidx.compose.material.AlertDialog
import androidx.compose.material.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import groupstore

/*
 * The dialogs of the friend list (ContactList.kt).
 *
 * ConfirmContactDialog asks "are you sure?" and shows the friend it is
 * about. It is used for: delete friend, delete all messages, invite to group.
 * InviteToGroupDialog lets the user pick the group for an invite.
 */

private val DIALOG_MAX_WIDTH = 420.dp
private val DIALOG_CORNER_RADIUS = 28.dp
private val DIALOG_BUTTON_CORNER_RADIUS = 12.dp

/**
 * A question with a Cancel button and a confirm button, and a card that
 * shows [contact]. [destructive] makes the confirm button red.
 * [extra_content] is shown below the contact card.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    var confirm_button_colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary
    )
    if (destructive)
    {
        confirm_button_colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .padding(24.dp)
            .widthIn(max = DIALOG_MAX_WIDTH),
        shape = RoundedCornerShape(DIALOG_CORNER_RADIUS),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = question,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Modern Contact Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Avatar Circle
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileCircle(40.dp, contact)
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                // First 6 of pubkey, then username
                                text = "${FriendPubkeyShort(contact.pubkey)} / ${contact.name.take(20).ifEmpty { "Unknown" }}",
                                style = MaterialTheme.typography.titleMedium,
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
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = confirm_button_colors,
                shape = RoundedCornerShape(DIALOG_BUTTON_CORNER_RADIUS)
            ) {
                Text(confirm_label, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(DIALOG_BUTTON_CORNER_RADIUS)
            ) {
                Text("Cancel", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

/**
 * The card "To the group <id> / <name>" inside the confirm invitation dialog.
 */
@Composable
fun InviteTargetGroupCard(group_id: String, group_name: String)
{
    // Stylish Group Item
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "To the group",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${GroupIdShort(group_id)} / $group_name",
                style = MaterialTheme.typography.titleMedium,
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
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(24.dp)
            .wrapContentHeight()
            .widthIn(max = 360.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                // Header Title
                Text(
                    text = "Invite to Group",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Text(
                    text = "Select a group to invite ${FriendPubkeyShort(contact.pubkey)} / ${contact.name.take(20)} to:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
                )

                val scrollState = rememberScrollState()

                // Scrollable Group Selection
                Box(
                    modifier = Modifier
                        .weight(weight = 1f, fill = false)
                        .heightIn(max = 300.dp)
                ) {
                    if (groupstore.state.groups.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No groups available",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(scrollState),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Top padding equivalent to LazyColumn's contentPadding
                                Spacer(modifier = Modifier.height(4.dp))

                                groupstore.state.groups.forEach { group ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                onGroupChosen(group.groupId, group.name)
                                            }
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = group.name,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = FontWeight.SemiBold
                                            )

                                            Spacer(modifier = Modifier.height(4.dp))

                                            Text(
                                                text = "ID: ${GroupIdShort(group.groupId)}...",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // Bottom padding equivalent to LazyColumn's contentPadding
                                Spacer(modifier = Modifier.height(4.dp))
                            }

                            // The custom scrollbar placed next to the scrollable column
                            CustomVerticalScrollbar(
                                scrollState = scrollState,
                                modifier = Modifier.fillMaxHeight()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Bottom Action Layout
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
