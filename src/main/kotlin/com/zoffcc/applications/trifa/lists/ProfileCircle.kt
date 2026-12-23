/*
 * Briar Desktop
 * Copyright (C) 2021-2023 The Briar Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.zoffcc.applications.trifa.lists

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zoffcc.applications.trifa.HelperGeneric
import com.zoffcc.applications.trifa.avatar.PlaceholderAvatarPicture
import com.zoffcc.applications.trifa.HelperGeneric.friend_get_avatar
import java.io.ByteArrayInputStream

private val AVATAR_BORDER_WIDTH = 1.dp
private val AVATAR_PUSH_BORDER_WIDTH = 4.dp
private val AVATAR_PUSH_BORDER_COLOR = Color(0xFFFFC300)

/**
 * Display the avatar for a [ContactItem] within a circle. If the friend has
 * set an avatar picture, display that. Otherwise display the placeholder
 * avatar that is made from the public key (see PlaceholderAvatar.kt).
 *
 * A friend with a push URL gets a thick yellow ring.
 *
 * @param size the size of the circle.
 */
@Composable
fun ProfileCircle(size: Dp, contactItem: ContactItem)
{
    var circle_border_width = AVATAR_BORDER_WIDTH
    var circle_border_color = Color.Black

    if (!contactItem.push_url.isNullOrEmpty())
    {
        circle_border_width = AVATAR_PUSH_BORDER_WIDTH
        circle_border_color = AVATAR_PUSH_BORDER_COLOR
    }

    val circle_modifier = Modifier.size(size).clip(CircleShape)
        .border(circle_border_width, circle_border_color, CircleShape)

    // HINT: null means that the friend has no avatar picture
    val avatar_bytes = friend_get_avatar(contactItem.pubkey)
    if (avatar_bytes != null)
    {
        HelperGeneric.AsyncImage(load = {
            loadImageBitmap(ByteArrayInputStream(avatar_bytes))
        }, painterFor = { remember { BitmapPainter(it) } },
            contentDescription = "Image",
            modifier = circle_modifier)
    }
    else
    {
        PlaceholderAvatarPicture(contactItem.pubkey, circle_modifier)
    }
}
