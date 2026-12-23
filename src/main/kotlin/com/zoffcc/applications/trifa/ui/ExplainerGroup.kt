package com.zoffcc.applications.trifa.ui

import com.zoffcc.applications.trifa.design.AppThemeRoot
import androidx.compose.runtime.Composable
import com.zoffcc.applications.trifa.utils.InternationalizationUtils.i18n

@Composable
fun ExplainerGroup()
{
    AppThemeRoot {
        Explainer(headline = i18n("ui.no_groups_selected"), text = i18n("ui.select_group_to_start_chatting"))
    }
}
