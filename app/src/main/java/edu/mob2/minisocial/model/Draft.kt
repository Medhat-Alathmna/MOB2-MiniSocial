package edu.mob2.minisocial.model

import kotlinx.coroutines.flow.MutableStateFlow

data class Submission(val key: String, val text: String, val version: Long)
data class Editor(
    val text: String = "",
    val version: Long = 0,
    val pending: Submission? = null,
    val result: Boolean? = null
)

// Main-thread operations. A late response must not clear edits made while sending.
class Draft(private val kind: TextField) {
    val state = MutableStateFlow(Editor())

    fun edit(value: String) {
        val old = state.value
        if (value != old.text) state.value = old.copy(text = value, version = old.version + 1, result = null)
    }

    fun start(online: Boolean, key: () -> String): Submission? {
        val old = state.value
        if (!online || old.pending != null || kind.error(old.text) != null) return null
        val next = Submission(key(), kind.clean(old.text), old.version)
        state.value = old.copy(pending = next, result = null)
        return next
    }

    fun finish(request: Submission, success: Boolean) {
        val old = state.value
        if (old.pending != request) return
        val next = if (success && old.version == request.version) "" else old.text
        state.value = old.copy(text = next, pending = null, result = success)
    }

    fun dismiss() { state.value = state.value.copy(result = null) }
}
