@file:Suppress("PropertyName", "LocalVariableName")

// HINT: use the constructor without [id] below. The id must always be the same as [msgDatabaseId]
data class UIGroupMessage(
    val user: User,
    val timeMs: Long,
    val sentTimeMs: Long,
    val rcvdTimeMs: Long,
    val syncdTimeMs: Long,
    val text: String,
    val id: Long,
    val msgDatabaseId: Long,
    val msg_id_hash: String?,
    val message_id_tox: String?,
    val toxpk: String?,
    val groupId: String,
    val was_synced: Boolean,
    val trifaMsgType: Int,
    val filename_fullpath: String?,
    val peer_role: Int,
    val is_private_msg: Int,
    val sent_privately_to_tox_group_peer_pubkey: String? = null
) {
    constructor(
        user: User,
        timeMs: Long,
        sentTimeMs: Long,
        rcvdTimeMs: Long,
        syncdTimeMs: Long,
        text: String,
        msgDatabaseId: Long,
        msg_id_hash: String?,
        message_id_tox: String?,
        toxpk: String?,
        groupId: String,
        was_synced: Boolean,
        trifaMsgType: Int,
        filename_fullpath: String?,
        peer_role: Int,
        is_private_msg: Int,
        sent_privately_to_tox_group_peer_pubkey: String? = null
    ) : this(
        user = user,
        timeMs = timeMs,
        sentTimeMs = sentTimeMs,
        rcvdTimeMs = rcvdTimeMs,
        syncdTimeMs = syncdTimeMs,
        text = text,
        id = msgDatabaseId,
        msgDatabaseId = msgDatabaseId,
        msg_id_hash = msg_id_hash,
        message_id_tox = message_id_tox,
        toxpk = toxpk,
        groupId = groupId,
        was_synced = was_synced,
        trifaMsgType = trifaMsgType,
        filename_fullpath = filename_fullpath,
        peer_role = peer_role,
        is_private_msg = is_private_msg,
        sent_privately_to_tox_group_peer_pubkey = sent_privately_to_tox_group_peer_pubkey
    )
}
