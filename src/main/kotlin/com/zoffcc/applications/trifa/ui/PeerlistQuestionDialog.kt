@file:Suppress("LocalVariableName", "FunctionName")

package com.zoffcc.applications.trifa.ui

import PeerlistQuestion
import ToxStartState
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.components.AppButton
import com.zoffcc.applications.trifa.design.components.AppSwitch
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.settings.PeerlistWarningScenarios
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n
import start_tox_now

/*
 * The dialog that tells every user once about the persistent peer list,
 * before Tox starts. OK starts Tox. The privacy warning is the same text as
 * in the settings.
 *
 *     PeerlistQuestionDialog    what the switch and OK do
 *     PeerlistQuestionLayout    how the dialog looks
 */

// HINT: sizes that only this file uses
private val PEERLIST_DIALOG_MAX_WIDTH = 520.dp

@Composable
fun PeerlistQuestionDialog(start_state: ToxStartState)
{
    // HINT: always on at first, also when the setting was off. The user must switch it off by hand
    var use_peerlist by remember { mutableStateOf(true) }
    var show_details by remember { mutableStateOf(false) }

    PeerlistQuestionLayout(
        use_peerlist = use_peerlist,
        show_details = show_details,
        onUsePeerlistChange = { use_peerlist = it },
        onDetailsClick = { show_details = !show_details },
        onOk = {
            start_state.showPeerlistQuestionDialog = false
            PeerlistQuestion.answer(use_peerlist)
            start_tox_now(start_state)
        }
    )
}

@Composable
private fun PeerlistQuestionLayout(use_peerlist: Boolean,
                                   show_details: Boolean,
                                   onUsePeerlistChange: (Boolean) -> Unit,
                                   onDetailsClick: () -> Unit,
                                   onOk: () -> Unit)
{
    AlertDialog(
        // HINT: a click next to the dialog must not close it, only OK does
        onDismissRequest = { },
        modifier = Modifier.padding(AppTheme.spacing.extra_large).widthIn(max = PEERLIST_DIALOG_MAX_WIDTH),
        shape = AppTheme.shapes.dialog,
        containerColor = AppTheme.colors.base.dialog_background,
        tonalElevation = 0.dp,
        title = {
            AppText(
                text = i18n("ui.setting.peerlist_title"),
                style = AppTheme.type.dialog_title,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.large)) {
                val scroll_state = rememberScrollState()
                // HINT: only the texts scroll, the switch below is always visible
                Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                    Column(
                        modifier = Modifier.verticalScroll(scroll_state),
                        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
                    ) {
                        PeerlistQuestionTexts(show_details, onDetailsClick)
                    }
                    // HINT: as high as the texts, the scrollbar alone would make the dialog too high.
                    //       It is moved into the empty edge of the dialog, so it covers no text
                    Box(
                        modifier = Modifier.matchParentSize().offset(x = AppTheme.spacing.medium),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        VerticalScrollbar(adapter = rememberScrollbarAdapter(scroll_state))
                    }
                }
                PeerlistSwitchCard(use_peerlist, onUsePeerlistChange)
            }
        },
        confirmButton = {
            AppButton(onClick = onOk) {
                AppText(i18n("ui.ok"), fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun PeerlistQuestionTexts(show_details: Boolean, onDetailsClick: () -> Unit)
{
    PeerlistAdviceCard()
    TextWithIcon(icon = Icons.Filled.Warning, icon_color = AppTheme.colors.base.danger_dark) {
        AppText(
            text = i18n("ui.setting.peerlist_privacy_warning"),
            style = AppTheme.type.body,
            fontWeight = FontWeight.Bold,
            color = AppTheme.colors.base.danger_dark
        )
        AppText(text = i18n("ui.setting.peerlist_intro"), style = AppTheme.type.body)
    }

    var arrow = Icons.Filled.ExpandMore
    if (show_details)
    {
        arrow = Icons.Filled.ExpandLess
    }
    Box(modifier = Modifier.clickable(onClick = onDetailsClick)) {
        TextWithIcon(icon = arrow, icon_color = MaterialTheme.colorScheme.primary) {
            AppText(
                text = i18n("ui.peerlist_question.details"),
                style = AppTheme.type.body,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
    if (show_details)
    {
        Column {
            PeerlistWarningScenarios()
        }
    }
}

/**
 * The green card that says that the persistent peer list is the better choice.
 */
@Composable
private fun PeerlistAdviceCard()
{
    Surface(
        shape = AppTheme.shapes.large,
        color = AppTheme.colors.base.advice_background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.padding(AppTheme.spacing.medium)) {
            TextWithIcon(icon = Icons.Filled.CheckCircle, icon_color = AppTheme.colors.base.advice_text) {
                AppText(
                    text = i18n("ui.peerlist_question.recommended"),
                    style = AppTheme.type.body,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.base.advice_text
                )
                AppText(
                    text = i18n("ui.peerlist_question.recommended_reason"),
                    style = AppTheme.type.body,
                    color = AppTheme.colors.base.advice_text
                )
            }
        }
    }
}

/**
 * An icon on the left side and [texts] below each other on the right side.
 */
@Composable
private fun TextWithIcon(icon: ImageVector, icon_color: Color, texts: @Composable () -> Unit)
{
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)) {
        // HINT: the text next to the icon says the same
        Icon(imageVector = icon, contentDescription = null, tint = icon_color)
        Column(modifier = Modifier.weight(1f)) {
            texts()
        }
    }
}

@Composable
private fun PeerlistSwitchCard(use_peerlist: Boolean, onUsePeerlistChange: (Boolean) -> Unit)
{
    Surface(
        shape = AppTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(AppTheme.spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = i18n("ui.peerlist_question.use"),
                    style = AppTheme.type.body,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                AppText(
                    text = i18n("ui.peerlist_question.later"),
                    style = AppTheme.type.body_small,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AppSwitch(checked = use_peerlist, onCheckedChange = onUsePeerlistChange)
        }
    }
}
