package com.zoffcc.applications.trifa.ui

import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import com.zoffcc.applications.trifa.design.components.AppText
import com.zoffcc.applications.trifa.design.AppTheme
import com.zoffcc.applications.trifa.design.AppThemeRoot
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.lists.ContactItem
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

@Composable
fun ExplainerChat() {
    AppThemeRoot {
        Explainer(headline = i18n("ui.no_contacts_selected"), text = i18n("ui.select_contact_to_start_chatting"))
    }
}

@Composable
fun ExplainerInfoIsRelay(selectedContact: ContactItem?)
{
    AppThemeRoot {
        Explainer(headline = i18n("ui.tox_proxy_selected"), text = i18n("ui.explain_what_toxproxy_is"))
    }
}

val PARAGRAPH_WIDTH = 540.dp
private val EXPLAINER_TILE_SIZE = 64.dp
private val EXPLAINER_ICON_SIZE = 30.dp

@Composable
fun ExplainerToxNotRunning() =
Explainer(headline = i18n("ui.tox_is_not_running"), text = i18n("ui.press_the_start_button"))
{}

@Composable
fun Explainer(headline: String, text: String, content: @Composable () -> Unit = {}) =
    Column(
        modifier = Modifier.padding(AppTheme.spacing.large).fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // HINT: a soft tile with an icon, so that the empty page does not look broken
        Box(modifier = Modifier.size(EXPLAINER_TILE_SIZE)
            .clip(AppTheme.shapes.extra_large)
            .background(AppTheme.colors.base.tonal_background),
            contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Chat,
                contentDescription = null,
                tint = AppTheme.colors.base.tonal_text,
                modifier = Modifier.size(EXPLAINER_ICON_SIZE)
            )
        }
        AppText(
            text = headline,
            modifier = Modifier.padding(top = AppTheme.spacing.large, bottom = AppTheme.spacing.extra_small),
            style = AppTheme.type.page_title
        )
        AppText(
            text = text,
            modifier = Modifier.padding(top = AppTheme.spacing.extra_small, bottom = AppTheme.spacing.large).widthIn(max = PARAGRAPH_WIDTH),
            style = AppTheme.type.body.copy(textAlign = TextAlign.Center)
        )
        content()
    }
