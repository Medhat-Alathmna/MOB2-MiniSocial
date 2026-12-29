package edu.mob2.minisocial.model

sealed interface NameResult {
    data class Found(val label: String) : NameResult
    data object Unavailable : NameResult
}

data class Message(val id: String, val senderId: String, val text: String, val sentAt: Long) {
    fun present(uid: String, request: Submission?, name: NameResult?) = Bubble(
        id, senderId, text, (name as? NameResult.Found)?.label,
        senderId == uid, senderId == uid && request?.key == id, name == NameResult.Unavailable
    )
}

data class Bubble(
    val id: String,
    val senderId: String,
    val text: String,
    val label: String?,
    val outgoing: Boolean,
    val pending: Boolean,
    val retry: Boolean
)
