package edu.mob2.minisocial.ui.posts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.mob2.minisocial.data.PostsRepository
import edu.mob2.minisocial.data.Session
import edu.mob2.minisocial.model.Draft
import edu.mob2.minisocial.model.TextField
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class AddPostViewModel : ViewModel() {
    val draft = Draft(TextField.POST)
    val uncertain = MutableStateFlow(false)
    private val session = Session.current()

    fun publish(online: Boolean) {
        if (!online || !session.active) return
        val checking = uncertain.value
        val attempt = if (checking) draft.state.value.pending else draft.start(true, PostsRepository::key)
        if (attempt == null) return
        uncertain.value = false
        viewModelScope.launch {
            val result = try {
                if (checking) PostsRepository.verify(session, attempt.key, attempt.text)
                else PostsRepository.publish(session, attempt.key, attempt.text)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (session.active) {
                if (result == null) uncertain.value = true
                else draft.finish(attempt, result)
            }
        }
    }
}
