package edu.mob2.minisocial.ui.posts

import androidx.lifecycle.ViewModel
import edu.mob2.minisocial.data.PostsRepository
import edu.mob2.minisocial.model.Post
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*

data class FeedState(val rows: List<Post>? = null, val failed: Boolean = false) {
    val empty get() = rows?.isEmpty() == true && !failed
}

class HomeViewModel : ViewModel() {
    private val refresh = MutableStateFlow(0)
    @OptIn(ExperimentalCoroutinesApi::class)
    val state = refresh.flatMapLatest {
        PostsRepository.observe().map { FeedState(it) }
            .onStart { emit(FeedState()) }
            .catch { emit(FeedState(failed = true)) }
    }
    fun retry() { refresh.value++ }
}
