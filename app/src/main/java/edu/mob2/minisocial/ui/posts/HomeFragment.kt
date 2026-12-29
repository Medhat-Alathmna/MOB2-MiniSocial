package edu.mob2.minisocial.ui.posts

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import edu.mob2.minisocial.R
import edu.mob2.minisocial.model.FeedAnchor
import edu.mob2.minisocial.databinding.FragmentHomeBinding
import kotlinx.coroutines.launch

class HomeFragment : Fragment(R.layout.fragment_home) {
    private val model by viewModels<HomeViewModel>()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentHomeBinding.bind(view)
        val adapter = PostsAdapter()
        val layout = LinearLayoutManager(requireContext())
        b.feed.layoutManager = layout
        b.feed.adapter = adapter
        b.retry.setOnClickListener { model.retry() }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                model.state.collect { state ->
                    b.retry.isVisible = state.failed || state.rows == null
                    b.status.isVisible = state.failed || state.rows.isNullOrEmpty()
                    b.status.setText(when {
                        state.failed -> R.string.load_error
                        state.empty -> R.string.empty_feed
                        else -> R.string.reading
                    })
                    val rows = state.rows ?: return@collect
                    val index = layout.findFirstVisibleItemPosition()
                    val offset = layout.findViewByPosition(index)?.let(layout::getDecoratedTop) ?: 0
                    val anchor = FeedAnchor.capture(adapter.currentList.map { it.id }, index,
                        offset, !b.feed.canScrollVertically(-1))
                    adapter.submitList(rows) {
                        anchor.resolve(rows.map { it.id })?.let { (position, top) ->
                            layout.scrollToPositionWithOffset(position, top)
                        }
                    }
                }
            }
        }
    }
}
