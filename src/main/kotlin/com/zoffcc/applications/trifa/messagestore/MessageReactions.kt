@file:Suppress("PropertyName")

/** The emoji reactions to one message of a friend chat. An empty emoji means: no reaction. */
data class MessageReactions(
    val own_emoji: String = "",
    val own_time_ms: Long = 0L,
    val own_is_delivered: Boolean = false,
    val friend_emoji: String = "",
    val friend_time_ms: Long = 0L
)

val NO_REACTIONS = MessageReactions()
