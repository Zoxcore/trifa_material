@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.avatar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.zoffcc.applications.trifa.HelperGeneric.friend_get_avatar
import com.zoffcc.applications.trifa.design.components.AppLazyImage
import com.zoffcc.applications.trifa.design.components.ImageMemoryCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/*
 * The avatar of a friend: the picture that the friend has set, or the
 * placeholder avatar (PlaceholderAvatar.kt) if there is none.
 *
 * Nothing here blocks the UI: the avatar is read from the database and
 * decoded on background threads. Until it is there, the placeholder is
 * shown. Decoded avatars are kept in the small ImageMemoryCache.
 */

// HINT: avatars are shown small, they are stored with at most this many pixels per side
private const val AVATAR_MAX_SIDE = 128

/**
 * A friend's avatar picture as it comes out of the database.
 * [cache_key] names the decoded picture in ImageMemoryCache.
 */
private class StoredAvatar(val cache_key: String, val encoded_picture: ByteArray)

// HINT: the avatar that was last read for a friend. With it a friend list
//       row that scrolls back into view shows its avatar at once.
private val last_avatar_of_friend = ConcurrentHashMap<String, StoredAvatar>()

/**
 * Reads the avatar of a friend from the database. Returns null if the
 * friend has not set one. Call this on a background thread.
 */
private fun read_stored_avatar(friend_pubkey: String): StoredAvatar?
{
    val encoded_picture = friend_get_avatar(friend_pubkey)
    if (encoded_picture == null)
    {
        last_avatar_of_friend.remove(friend_pubkey)
        return null
    }
    // HINT: the hash is part of the key, so a new avatar picture gets a new key
    val cache_key = "avatar:" + friend_pubkey + ":" + encoded_picture.contentHashCode()
    val avatar = StoredAvatar(cache_key, encoded_picture)
    last_avatar_of_friend[friend_pubkey] = avatar
    return avatar
}

/**
 * Shows the avatar of the friend with [friend_pubkey]. [modifier] must
 * give it its size and shape.
 *
 * The avatar is read again whenever [refresh_key] changes. Pass something
 * that changes when the friend changes (for example the ContactItem).
 */
@Composable
fun FriendAvatarPicture(friend_pubkey: String, refresh_key: Any?, modifier: Modifier)
{
    val avatar: StoredAvatar? by produceState(initialValue = last_avatar_of_friend[friend_pubkey], friend_pubkey, refresh_key) {
        value = withContext(Dispatchers.IO) {
            read_stored_avatar(friend_pubkey)
        }
    }

    val stored_avatar = avatar
    if (stored_avatar == null)
    {
        PlaceholderAvatarPicture(friend_pubkey, modifier)
    }
    else
    {
        AppLazyImage(
            cache_key = stored_avatar.cache_key,
            max_side = AVATAR_MAX_SIDE,
            load_encoded = { stored_avatar.encoded_picture },
            contentDescription = "Avatar",
            modifier = modifier,
            contentScale = ContentScale.Crop,
            placeholder = {
                PlaceholderAvatarPicture(friend_pubkey, modifier)
            }
        )
    }
}
