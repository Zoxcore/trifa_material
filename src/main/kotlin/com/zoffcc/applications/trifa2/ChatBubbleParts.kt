@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection", "PackageDirectoryMismatch")

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoffcc.applications.trifa.ToxVars
import org.briarproject.briar.desktop.ui.Tooltip

// ---------------------------------------------------------------------------
// Small pieces that are drawn inside a chat bubble.
// ---------------------------------------------------------------------------

/**
 * A small label that tells the role of a group member: "Founder" or
 * "Moderator". For every other role nothing is drawn.
 */
@Composable
fun RoleBadge(peer_role: Int, ui_scale: Float)
{
    var label = ""
    var icon = Icons.Filled.Star
    var back_color = Color.Transparent
    var text_color = Color.Black

    if (peer_role == ToxVars.Tox_Group_Role.TOX_GROUP_ROLE_FOUNDER.value)
    {
        label = "Founder"
        icon = Icons.Filled.Star
        back_color = ChatColorsConfig.NGC_FOUNDER_BADGE_BACKGROUND
        text_color = ChatColorsConfig.NGC_FOUNDER_BADGE_TEXT
    }
    else if (peer_role == ToxVars.Tox_Group_Role.TOX_GROUP_ROLE_MODERATOR.value)
    {
        label = "Moderator"
        icon = Icons.Filled.Security
        back_color = ChatColorsConfig.NGC_MODERATOR_BADGE_BACKGROUND
        text_color = ChatColorsConfig.NGC_MODERATOR_BADGE_TEXT
    }
    else
    {
        return
    }

    Row(
        modifier = Modifier
            .background(back_color, CircleShape)
            .padding(horizontal = 8.dp * ui_scale, vertical = 1.dp * ui_scale),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = text_color,
            modifier = Modifier.size(12.dp * ui_scale)
        )
        Spacer(modifier = Modifier.width(4.dp * ui_scale))
        Text(
            text = label,
            color = text_color,
            fontFamily = DefaultFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = (11f * ui_scale).sp
        )
    }
}

/**
 * The orange dot with the word "Private". It marks a group message that was
 * sent to one peer only.
 */
@Composable
fun PrivateMarker(ui_scale: Float)
{
    Tooltip(text = "private Message") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(12.dp * ui_scale)
                    .border(1.dp, Color.Black, CircleShape)
                    .background(Color(NGC_PRIVATE_MSG_INDICATOR_COLOR), CircleShape)
            )
            Spacer(modifier = Modifier.width(5.dp * ui_scale))
            Text(
                text = "Private",
                color = ChatColorsConfig.NGC_PRIVATE_MARKER_TEXT,
                fontFamily = DefaultFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = (11f * ui_scale).sp
            )
        }
    }
}
