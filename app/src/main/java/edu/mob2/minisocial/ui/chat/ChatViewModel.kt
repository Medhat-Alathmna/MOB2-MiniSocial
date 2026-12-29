package edu.mob2.minisocial.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import edu.mob2.minisocial.data.*
import edu.mob2.minisocial.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ChatViewModel : ViewModel() {
    private val session = Session.current()
    private val names = MutableStateFlow<Map<String, NameResult>>(emptyMap())
    private val subscriptions = mutableMapOf<String, ListenerRegistration>()
    private val messages = MutableStateFlow<List<Message>?>(null)
    private var reading: Job? = null
    private var connection: Job? = null
    private var generation = 0
    val connected = MutableStateFlow(false)
    val failed = MutableStateFlow(false)
    val draft = Draft(TextField.MESSAGE)
    val rows = combine(messages, names, draft.state) { history, labels, editor ->
        history?.map { it.present(session.account.uid, editor.pending, labels[it.senderId]) }
    }.distinctUntilChanged()

    fun start() {
        stop()
        if (!session.active) return
        failed.value = false
        connection = viewModelScope.launch {
            ChatRepository.connection().catch { emit(false) }.collect { connected.value = it }
        }
        reading = viewModelScope.launch {
            ChatRepository.history().catch { failed.value = true }.collect { history ->
                if (!session.active) return@collect
                messages.value = history
                val senders = history.map { it.senderId }.toSet()
                (subscriptions.keys - senders).forEach { subscriptions.remove(it)?.remove() }
                (senders - subscriptions.keys).forEach(::retryName)
            }
        }
    }

    fun retryName(uid: String) {
        if (!session.active) return
        val token = generation
        subscriptions.remove(uid)?.remove()
        names.value -= uid
        subscriptions[uid] = ProfileRepository.observeName(uid) { name ->
            if (token == generation && session.active) {
                val label = if (name.isNullOrBlank()) NameResult.Unavailable else NameResult.Found(name)
                names.value += uid to label
            }
        }
    }

    fun send(online: Boolean) {
        if (!session.active) return
        val request = draft.start(online && connected.value, ChatRepository::key) ?: return
        viewModelScope.launch {
            val sent = try {
                ChatRepository.send(session, request)
                true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            if (session.active) draft.finish(request, sent)
        }
    }

    fun stop() {
        generation++
        connection?.cancel()
        reading?.cancel()
        reading = null
        connected.value = false
        subscriptions.values.forEach { it.remove() }
        subscriptions.clear()
        draft.dismiss()
    }

    override fun onCleared() = stop()
}
